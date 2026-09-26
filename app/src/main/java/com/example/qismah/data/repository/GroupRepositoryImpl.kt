package com.example.qismah.data.repository

import com.example.qismah.data.remote.FirestoreCollections
import com.example.qismah.data.remote.dto.toDto
import com.example.qismah.data.remote.dto.toGroup
import com.example.qismah.data.remote.mapper.FirebaseErrorMapper
import com.example.qismah.di.IoDispatcher
import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.Group
import com.example.qismah.domain.repository.GroupRepository
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * تنفيذ المجموعات عبر Firestore.
 * Offline-first: الـ snapshot listeners تخدم من الكاش تلقائياً،
 * والكتابات تُحفظ في طابور المزامنة عند انقطاع الإنترنت.
 */
@Singleton
class GroupRepositoryImpl @Inject constructor(
    private val db: FirebaseFirestore,
    @IoDispatcher private val io: CoroutineDispatcher
) : GroupRepository {

    private val groups get() = db.collection(FirestoreCollections.GROUPS)

    override fun observeUserGroups(userId: String): Flow<List<Group>> = callbackFlow {
        val reg = groups.whereArrayContains("members", userId)
            .addSnapshotListener { snap, error ->
                // عند الخطأ (مثل انقطاع أول تحميل) نعتمد على الكاش: لا نغلق الـ Flow.
                if (error != null) return@addSnapshotListener
                trySend(snap?.documents?.mapNotNull { it.toGroup() }.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    override fun observeGroup(groupId: String): Flow<Group?> = callbackFlow {
        val reg = groups.document(groupId).addSnapshotListener { snap, error ->
            if (error != null) return@addSnapshotListener
            trySend(snap?.toGroup())
        }
        awaitClose { reg.remove() }
    }

    override suspend fun getGroup(groupId: String): AppResult<Group> = withContext(io) {
        try {
            val snap = groups.document(groupId).get().await()
            val group = snap.toGroup() ?: return@withContext AppResult.Error("المجموعة غير موجودة")
            AppResult.Success(group)
        } catch (e: Exception) {
            AppResult.Error(FirebaseErrorMapper.dbMessage(e), e)
        }
    }

    override suspend fun createGroup(
        name: String,
        createdBy: String,
        memberIds: List<String>,
        currency: String
    ): AppResult<Group> = withContext(io) {
        try {
            val ref = groups.document()
            val group = Group(
                id = ref.id,
                name = name,
                createdAt = System.currentTimeMillis(),
                createdBy = createdBy,
                members = memberIds.distinct(),
                currency = currency.ifBlank { "EGP" }
            )
            // كتابة تفاؤلية: لا ننتظر تأكيد السيرفر (قد يعلق offline)،
            // الكاش المحلي يتحدث فوراً والمزامنة تلقائية.
            ref.set(group.toDto()).logFailure("createGroup")
            AppResult.Success(group)
        } catch (e: Exception) {
            AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل إنشاء المجموعة"), e)
        }
    }

    override suspend fun addMember(groupId: String, userId: String): AppResult<Unit> =
        withContext(io) {
            try {
                groups.document(groupId).update("members", FieldValue.arrayUnion(userId))
                    .logFailure("addMember")
                AppResult.Success(Unit)
            } catch (e: Exception) {
                AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل إضافة العضو"), e)
            }
        }

    override suspend fun removeMember(groupId: String, userId: String): AppResult<Unit> =
        withContext(io) {
            try {
                groups.document(groupId).update("members", FieldValue.arrayRemove(userId))
                    .logFailure("removeMember")
                AppResult.Success(Unit)
            } catch (e: Exception) {
                AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل إزالة العضو"), e)
            }
        }

    override suspend fun updateGroup(group: Group): AppResult<Group> = withContext(io) {
        try {
            if (group.id.isBlank()) return@withContext AppResult.Error("المجموعة غير محددة")
            // كتابة تفاؤلية للمستند الكامل (الأعضاء محفوظون في الكائن نفسه).
            groups.document(group.id).set(group.toDto()).logFailure("updateGroup")
            AppResult.Success(group)
        } catch (e: Exception) {
            AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل تعديل المجموعة"), e)
        }
    }

    override suspend fun deleteGroup(groupId: String): AppResult<Unit> = withContext(io) {
        try {
            // ملاحظة: لا نحذف المصاريف/التسويات المرتبطة (cascade) — تُترك للتنظيف من Console
            // أو تُحذف عبر Cloud Function في إصدار لاحق.
            groups.document(groupId).delete().logFailure("deleteGroup")
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل حذف المجموعة"), e)
        }
    }

    /** تسجيل فشل المزامنة اللاحق في Logcat (الكتابة التفاؤلية لا تُرجع الخطأ للـ UI). */
    private fun com.google.android.gms.tasks.Task<*>.logFailure(op: String) {
        addOnFailureListener { e ->
            android.util.Log.w("QismaRepo", "Firestore write failed [$op]", e)
        }
    }
}
