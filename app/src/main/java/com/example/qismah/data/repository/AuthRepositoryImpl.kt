package com.example.qismah.data.repository

import android.content.Context
import com.example.qismah.data.remote.FirestoreCollections
import com.example.qismah.data.remote.dto.toDto
import com.example.qismah.data.remote.dto.toUser
import com.example.qismah.data.remote.mapper.FirebaseErrorMapper
import com.example.qismah.di.IoDispatcher
import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.User
import com.example.qismah.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * تنفيذ المصادقة عبر Firebase Auth + مستند المستخدم في Collection ‏"users".
 * يعمل offline جزئياً: الجلسة محفوظة محلياً، والعمليات الكتابية الجديدة تحتاج إنترنت.
 */
@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
    @ApplicationContext private val appContext: Context,
    @IoDispatcher private val io: CoroutineDispatcher
) : AuthRepository {

    private val users get() = db.collection(FirestoreCollections.USERS)

    override fun observeAuthState(): Flow<User?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { fbAuth ->
            val fu = fbAuth.currentUser
            if (fu == null) {
                trySend(null)
            } else {
                // الجلب async حتى لا نحجب الـ callback؛ عند الفشل نرسل fallback من بيانات Auth.
                users.document(fu.uid).get()
                    .addOnSuccessListener { snap ->
                        val user = snap.toUser()?.let { healEmailCase(fu.uid, it) }
                        trySend(user ?: fu.toFallbackUser())
                    }
                    .addOnFailureListener {
                        trySend(fu.toFallbackUser())
                    }
            }
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun getCurrentUser(): User? = withContext(io) {
        val fu = auth.currentUser ?: return@withContext null
        runCatching {
            users.document(fu.uid).get().await().toUser()?.let { healEmailCase(fu.uid, it) }
        }.getOrNull() ?: fu.toFallbackUser()
    }

    override suspend fun currentUid(): String? = auth.currentUser?.uid

    override suspend fun login(email: String, password: String): AppResult<User> =
        withContext(io) {
            try {
                val result = auth.signInWithEmailAndPassword(email, password).await()
                val fu = result.user ?: return@withContext AppResult.Error("فشل تسجيل الدخول")
                val user = getOrCreateUserDoc(
                    fu.uid, fu.displayName, fu.email ?: email,
                    fu.photoUrl?.toString().orEmpty()
                )
                AppResult.Success(user)
            } catch (e: Exception) {
                AppResult.Error(FirebaseErrorMapper.authMessage(e), e)
            }
        }

    override suspend fun register(
        name: String,
        email: String,
        password: String,
        phone: String,
        region: String
    ): AppResult<User> =
        withContext(io) {
            try {
                val result = auth.createUserWithEmailAndPassword(email, password).await()
                val fu = result.user ?: return@withContext AppResult.Error("فشل إنشاء الحساب")
                // حفظ الاسم المعروض في Auth (للفallback) ثم إنشاء مستند المستخدم.
                runCatching {
                    val req = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                        .setDisplayName(name)
                        .build()
                    fu.updateProfile(req).await()
                }
                val user = User(
                    id = fu.uid,
                    name = name,
                    email = (fu.email ?: email).lowercase(),
                    phone = com.example.qismah.core.phone.PhoneUtils.toE164Smart(
                        phone, region.ifBlank { null }
                    ).orEmpty()
                )
                users.document(fu.uid).set(user.toDto()).await()
                AppResult.Success(user)
            } catch (e: Exception) {
                AppResult.Error(FirebaseErrorMapper.authMessage(e), e)
            }
        }

    override suspend fun signInWithGoogle(idToken: String): AppResult<User> =
        withContext(io) {
            try {
                val credential =
                    com.google.firebase.auth.GoogleAuthProvider.getCredential(idToken, null)
                val result = auth.signInWithCredential(credential).await()
                val fu = result.user ?: return@withContext AppResult.Error("فشل الدخول عبر Google")
                // getOrCreateUserDoc يلتقط اسم وصورة حساب Google تلقائياً (مجاناً، بلا Storage).
                val user = getOrCreateUserDoc(
                    fu.uid, fu.displayName, fu.email.orEmpty(),
                    fu.photoUrl?.toString().orEmpty()
                )
                AppResult.Success(user)
            } catch (e: Exception) {
                AppResult.Error(FirebaseErrorMapper.authMessage(e), e)
            }
        }

    override suspend fun deleteAccount(): AppResult<Unit> = withContext(io) {
        val fu = auth.currentUser
            ?: return@withContext AppResult.Error("يجب تسجيل الدخول أولاً")
        val uid = fu.uid
        try {
            // 1. إزالته من عضوية كل مجموعاته (الأرصدة مصفرة مسبقاً حسب الفحص).
            runCatching {
                val snap = db.collection(FirestoreCollections.GROUPS)
                    .whereArrayContains("members", uid).get().await()
                val batch = db.batch()
                for (doc in snap.documents) {
                    batch.update(
                        doc.reference, "members",
                        com.google.firebase.firestore.FieldValue.arrayRemove(uid)
                    )
                }
                // حذف الحساب عملية online أصلاً — الانتظار هنا آمن ومقصود.
                batch.commit().await()
            }
            // 2. حذف مستند المستخدم.
            runCatching { users.document(uid).delete().await() }
            // 3. حذف حساب المصادقة (يتطلب جلسة حديثة).
            fu.delete().await()
            // 4. خروج Google المحلي.
            runCatching {
                com.google.android.gms.auth.api.signin.GoogleSignIn
                    .getClient(
                        appContext,
                        com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN
                    )
                    .signOut().await()
            }
            AppResult.Success(Unit)
        } catch (e: Exception) {
            val msg = if (e is com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException) {
                "لأمانك: سجل خروجك ثم ادخل مجدداً وحاول الحذف"
            } else {
                e.localizedMessage?.takeIf { it.isNotBlank() } ?: "فشل حذف الحساب"
            }
            AppResult.Error(msg, e)
        }
    }

    override suspend fun logout(): AppResult<Unit> = withContext(io) {        try {
            auth.signOut()
            // خروج Google أيضاً حتى يظهر منتقي الحسابات في الدخول التالي.
            runCatching {
                com.google.android.gms.auth.api.signin.GoogleSignIn
                    .getClient(
                        appContext,
                        com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN
                    )
                    .signOut().await()
            }
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(FirebaseErrorMapper.authMessage(e), e)
        }
    }

    /** يجلب مستند المستخدم أو ينشئه (لحسابات قديمة أو دخول قبل إنشاء المستند). */
    private suspend fun getOrCreateUserDoc(
        uid: String,
        displayName: String?,
        email: String,
        photoUrl: String = ""
    ): User {
        val snap = runCatching { users.document(uid).get().await() }.getOrNull()
        snap?.toUser()?.let { return healEmailCase(uid, it) }
        val fallbackName = displayName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@")
        // البريد يُخزن lowercase دائماً — البحث حساس لحالة الأحرف.
        // صورة حساب Google تُحفظ مجاناً (رابط جاهز، بلا رفع).
        val user = User(
            id = uid,
            name = fallbackName,
            email = email.lowercase(),
            avatarUrl = photoUrl
        )
        runCatching { users.document(uid).set(user.toDto()).await() }
        return user
    }

    /**
     * إصلاح تلقائي للمستندات القديمة: إذا كان البريد المخزن فيه حروف
     * كبيرة يُحدّث لـ lowercase (كتابة تفاؤلية بلا انتظار) ويُرجع المُصلّح.
     * بهذا لا يحتاج المستخدم حذف أي شيء من Console يدوياً.
     */
    private fun healEmailCase(uid: String, user: User): User {
        if (user.email == user.email.lowercase()) return user
        val fixed = user.copy(email = user.email.lowercase())
        runCatching {
            users.document(uid).set(fixed.toDto())
                .addOnFailureListener { e ->
                    android.util.Log.w("QismaRepo", "healEmailCase failed", e)
                }
        }
        return fixed
    }

    private fun com.google.firebase.auth.FirebaseUser.toFallbackUser(): User =
        User(
            id = uid,
            name = displayName?.takeIf { it.isNotBlank() }
                ?: (email?.substringBefore("@").orEmpty()),
            email = email.orEmpty()
        )
}
