package com.example.qismah.data.repository

import android.content.Context
import com.example.qismah.data.remote.FirestoreCollections
import com.example.qismah.data.remote.mapper.FirebaseErrorMapper
import com.example.qismah.data.remote.supabase.SupabaseDiagnostics
import com.example.qismah.data.remote.supabase.SupabaseRestClient
import com.example.qismah.data.remote.supabase.SupabaseUserSync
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import javax.inject.Inject
import javax.inject.Singleton

/**
 * تنفيذ المصادقة: Firebase Auth للجلسة + Supabase `users` للملف الشخصي.
 * (قُطع من مستندات Firestore — يُستخدم Firestore الآن للدردشة ومرآة
 * العضوية وتنظيف الحسابات المحذوفة فقط.)
 */
@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
    private val rest: SupabaseRestClient,
    private val supabaseSync: SupabaseUserSync,
    private val diagnostics: SupabaseDiagnostics,
    @ApplicationContext private val appContext: Context,
    @IoDispatcher private val io: CoroutineDispatcher
) : AuthRepository {

    private val users get() = db.collection(FirestoreCollections.USERS)

    /** صف Supabase `users` → نموذج المجال (null عند الخروج/الانقطاع/غياب المفاتيح). */
    private suspend fun fetchSupabaseUser(uid: String): User? {
        val token = runCatching {
            auth.currentUser?.getIdToken(false)?.await()?.token
        }.getOrNull()
        if (token.isNullOrBlank()) {
            // بلا جلسة صالحة: ليس عطلاً في الخلفية — لا نبلّغ التشخيص.
            diagnostics.clearProfileFailure()
            return null
        }
        return when (
            val r = rest.postgrestResult(
                "users?select=id,name,email,phone,avatar_url&id=eq.$uid&limit=1",
                "GET", null, token,
            )
        ) {
            is SupabaseRestClient.SupaResult.Ok -> {
                diagnostics.clearProfileFailure()
                runCatching {
                    val arr = JSONArray(r.body)
                    if (arr.length() == 0) return null
                    val o = arr.getJSONObject(0)
                    User(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        email = o.optString("email"),
                        avatarUrl = o.optString("avatar_url"),
                        phone = o.optString("phone"),
                    )
                }.getOrNull()
            }
            is SupabaseRestClient.SupaResult.Http -> {
                diagnostics.reportProfileFailure(
                    SupabaseDiagnostics.ProfileFailure(r.code, r.body),
                )
                null
            }
            SupabaseRestClient.SupaResult.Network ->
                diagnostics.reportProfileFailure(
                    SupabaseDiagnostics.ProfileFailure(-2),
                ).let { null }
            SupabaseRestClient.SupaResult.NotConfigured ->
                diagnostics.reportProfileFailure(
                    SupabaseDiagnostics.ProfileFailure(-1),
                ).let { null }
        }
    }

    override fun observeAuthState(): Flow<User?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { fbAuth ->
            val fu = fbAuth.currentUser
            if (fu == null) {
                trySend(null)
            } else {
                // صف Supabase عند كل تغير جلسة (بلا realtime على REST؛ القوائم تُحدّث بالـ polling).
                launch(io) {
                    trySend(fetchSupabaseUser(fu.uid) ?: fu.toFallbackUser())
                }
            }
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun getCurrentUser(): User? = withContext(io) {
        val fu = auth.currentUser ?: return@withContext null
        fetchSupabaseUser(fu.uid) ?: fu.toFallbackUser()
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
                // Hybrid identity (Spec §2): mirror UID + profile into Supabase.
                runCatching {
                    supabaseSync.syncCurrentUser(user.name, user.email, user.phone, user.avatarUrl)
                }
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
                // الملف الشخصي في Supabase حصراً (بلا مستند Firestore).
                runCatching {
                    supabaseSync.syncCurrentUser(user.name, user.email, user.phone, "")
                }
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
                // Hybrid identity (Spec §2): mirror UID + profile into Supabase.
                runCatching {
                    supabaseSync.syncCurrentUser(user.name, user.email, user.phone, user.avatarUrl)
                }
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
            // 2b. إيقاف استهداف هذا الجهاز (نظافة fcm_token — migration 0003 §5).
            runCatching { supabaseSync.updateFcmToken(null) }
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
            // Token hygiene (see migration 0003 §5): clear BEFORE sign-out
            // while we still have a session, so triggers stop targeting
            // this device instead of spamming it.
            runCatching { supabaseSync.updateFcmToken(null) }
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

    /** يجلب صف Supabase أو ينشئه (لحسابات قديمة أو دخول قبل إنشاء الصف). */
    private suspend fun getOrCreateUserDoc(
        uid: String,
        displayName: String?,
        email: String,
        photoUrl: String = ""
    ): User {
        fetchSupabaseUser(uid)?.let { return it }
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
        runCatching { supabaseSync.syncCurrentUser(user.name, user.email, "", user.avatarUrl) }
        return fetchSupabaseUser(uid) ?: user
    }

    private fun com.google.firebase.auth.FirebaseUser.toFallbackUser(): User =
        User(
            id = uid,
            name = displayName?.takeIf { it.isNotBlank() }
                ?: (email?.substringBefore("@").orEmpty()),
            email = email.orEmpty(),
            phone = phoneNumber.orEmpty()
        )
}
