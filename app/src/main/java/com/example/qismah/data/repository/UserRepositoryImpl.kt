package com.example.qismah.data.repository

import com.example.qismah.data.remote.FirestoreCollections
import com.example.qismah.data.remote.dto.toDto
import com.example.qismah.data.remote.dto.toUser
import com.example.qismah.data.remote.mapper.FirebaseErrorMapper
import com.example.qismah.di.IoDispatcher
import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.User
import com.example.qismah.domain.repository.UserRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val db: FirebaseFirestore,
    @IoDispatcher private val io: CoroutineDispatcher
) : UserRepository {

    private val users get() = db.collection(FirestoreCollections.USERS)

    override suspend fun getUser(userId: String): User? = withContext(io) {
        runCatching { users.document(userId).get().await().toUser() }.getOrNull()
    }

    override fun observeUser(userId: String): Flow<User?> = callbackFlow {
        val reg = users.document(userId).addSnapshotListener { snap, _ ->
            trySend(snap?.toUser())
        }
        awaitClose { reg.remove() }
    }

    override suspend fun findByEmail(email: String): AppResult<User> = withContext(io) {
        val normalized = email.trim().lowercase()
        logSearch("findByEmail input='$normalized' project=${projectId()}")
        if (!normalized.contains("@")) {
            return@withContext AppResult.Error("أدخل بريداً إلكترونياً صالحاً")
        }
        try {
            val snap = users.whereEqualTo("email", normalized).limit(1).serverThenCache()
            val user = snap.documents.firstOrNull()?.toUser()
            logSearch("findByEmail docs=${snap.size()} found=${user != null}")
            if (user != null) AppResult.Success(user)
            else AppResult.Error("غير موجود — اطلب من الشخص فتح التطبيق وتسجيل الدخول أولاً")
        } catch (e: Exception) {
            logSearch("findByEmail FAILED: ${e.message}")
            AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل البحث — تحقق من الاتصال"), e)
        }
    }

    override suspend fun findByEmails(emails: List<String>): List<User> = withContext(io) {
        val distinct = emails.map { it.trim().lowercase() }
            .filter { it.contains("@") }.distinct()
        if (distinct.isEmpty()) return@withContext emptyList()
        val found = mutableListOf<User>()
        // whereIn يدعم حتى 30 عنصراً — دفعات كبيرة = رحلات شبكة أقل.
        for (chunk in distinct.chunked(30)) {
            runCatching {
                users.whereIn("email", chunk).serverThenCache()
                    .documents.mapNotNull { it.toUser() }
            }.getOrNull()?.let { found += it }
        }
        found
    }

    override suspend fun findByPhones(phonesE164: List<String>): List<User> = withContext(io) {
        val distinct = phonesE164.map { it.trim() }
            .filter { it.startsWith("+") }.distinct()
        if (distinct.isEmpty()) return@withContext emptyList()
        val found = mutableListOf<User>()
        for (chunk in distinct.chunked(30)) {
            runCatching {
                users.whereIn("phone", chunk).serverThenCache()
                    .documents.mapNotNull { it.toUser() }
            }.getOrNull()?.let { found += it }
        }
        found
    }

    override suspend fun searchByEmailPrefix(prefix: String, limit: Int): AppResult<List<User>> =
        withContext(io) {
            val normalized = prefix.trim().lowercase()
            logSearch("searchByEmailPrefix input='$normalized' project=${projectId()}")
            try {
                val snap = users.orderBy("email")
                    .startAt(normalized)
                    .endAt(normalized + "\uf8ff")
                    .limit(limit.toLong())
                    .serverThenCache()
                logSearch("searchByEmailPrefix docs=${snap.size()}")
                AppResult.Success(snap.documents.mapNotNull { it.toUser() })
            } catch (e: Exception) {
                logSearch("searchByEmailPrefix FAILED: ${e.message}")
                AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل البحث — تحقق من الاتصال"), e)
            }
        }

    override suspend fun updateProfile(
        userId: String,
        name: String,
        avatarUrl: String,
        phone: String?,
        region: String
    ): AppResult<User> = withContext(io) {
        try {
            val current = getUser(userId)
                ?: return@withContext AppResult.Error("المستخدم غير موجود")
            val updated = current.copy(
                name = name.trim().ifBlank { current.name },
                avatarUrl = avatarUrl.ifBlank { current.avatarUrl },
                phone = if (phone.isNullOrBlank()) current.phone
                else (com.example.qismah.core.phone.PhoneUtils.toE164Smart(
                    phone, region.ifBlank { null }
                ) ?: current.phone)
            )
            // كتابة تفاؤلية + إرجاع المحدّث فوراً (المستمعون يعكسونه لحظياً).
            users.document(userId).set(updated.toDto()).addOnFailureListener { e ->
                android.util.Log.w("QismaRepo", "updateProfile failed", e)
            }
            AppResult.Success(updated)
        } catch (e: Exception) {
            AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل حفظ الملف الشخصي"), e)
        }
    }

    /**
     * قراءة: السيرفر أولاً، وعند الفشل (offline غالباً) الكاش المحلي.
     * بهذا يعمل البحث offline للبيانات المحفوظة مسبقاً بدل إرجاع فارغ مضلل.
     */
    private suspend fun Query.serverThenCache(): QuerySnapshot {
        return try {
            get().await()
        } catch (e: Exception) {
            get(Source.CACHE).await()
        }
    }

    private fun projectId(): String = runCatching {
        com.google.firebase.FirebaseApp.getInstance().options.projectId ?: "unknown"
    }.getOrDefault("unknown")

    private fun logSearch(msg: String) {
        android.util.Log.d("QismaSearch", msg)
    }
}
