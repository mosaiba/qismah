package com.example.qismah.data.repository

import com.example.qismah.data.remote.FirestoreCollections
import com.example.qismah.data.remote.dto.toDto
import com.example.qismah.data.remote.dto.toFriendEvent
import com.example.qismah.data.remote.mapper.FirebaseErrorMapper
import com.example.qismah.di.IoDispatcher
import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.FriendEvent
import com.example.qismah.domain.model.User
import com.example.qismah.domain.repository.FriendRepository
import com.example.qismah.domain.repository.UserRepository
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FriendRepositoryImpl @Inject constructor(
    private val db: FirebaseFirestore,
    private val users: UserRepository,
    @IoDispatcher private val io: CoroutineDispatcher
) : FriendRepository {

    private val usersCol get() = db.collection(FirestoreCollections.USERS)

    private val notificationsCol get() = db.collection(FirestoreCollections.NOTIFICATIONS)

    override fun observeFriends(userId: String): Flow<List<User>> = callbackFlow {
        val reg = usersCol.document(userId).addSnapshotListener { snap, error ->
            if (error != null) return@addSnapshotListener
            val ids = snap?.get("friends") as? List<String> ?: emptyList()
            // حل الـ IDs لمستخدمين (الكاش يخدم offline).
            launch {
                val resolved = ids.mapNotNull { runCatching { users.getUser(it) }.getOrNull() }
                trySend(resolved)
            }
        }
        awaitClose { reg.remove() }
    }

    override suspend fun addFriend(
        userId: String,
        friendId: String,
        source: String
    ): AppResult<Unit> =
        withContext(io) {
            try {
                // صداقة متبادلة: أضيفه عندي + أضيف نفسي عنده.
                // (الكتابة الثانية تنجح بعد تحديث قاعدة users بالاستثناء — راجع الرسالة)
                // كتابة تفاؤلية: تظهر فوراً من الكاش وتُزامَن لاحقاً.
                usersCol.document(userId)
                    .update("friends", FieldValue.arrayUnion(friendId))
                    .addOnFailureListener { e ->
                        android.util.Log.w("QismaRepo", "addFriend self failed", e)
                    }
                usersCol.document(friendId)
                    .update("friends", FieldValue.arrayUnion(userId))
                    .addOnFailureListener { e ->
                        android.util.Log.w("QismaRepo", "addFriend mirror failed", e)
                    }
                // إشعار الطرف الثاني ("فلان أضافك") — صامت للـ QR، نظام لغيره.
                runCatching { users.getUser(userId) }.getOrNull()?.let { me ->
                    notifyFriendAdded(
                        friendId,
                        me,
                        silent = source == FriendRepository.SOURCE_QR
                    )
                }
                AppResult.Success(Unit)
            } catch (e: Exception) {
                AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل إضافة الصديق"), e)
            }
        }

    override suspend fun removeFriend(userId: String, friendId: String): AppResult<Unit> =
        withContext(io) {
            try {
                // إزالة متبادلة: من قائمتي + من قائمته.
                // (المرآة تنجح بقاعدة users المشددة: إزالة النفس فقط — راجع الرسالة)
                usersCol.document(userId)
                    .update("friends", FieldValue.arrayRemove(friendId))
                    .addOnFailureListener { e ->
                        android.util.Log.w("QismaRepo", "removeFriend self failed", e)
                    }
                usersCol.document(friendId)
                    .update("friends", FieldValue.arrayRemove(userId))
                    .addOnFailureListener { e ->
                        android.util.Log.w("QismaRepo", "removeFriend mirror failed", e)
                    }
                AppResult.Success(Unit)
            } catch (e: Exception) {
                AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل إزالة الصديق"), e)
            }
        }

    override suspend fun notifyFriendAdded(
        toUserId: String,
        fromUser: User,
        silent: Boolean
    ): AppResult<Unit> = sendEvent(
        FriendEvent(
            toUserId = toUserId,
            fromUserId = fromUser.id,
            fromName = fromUser.name,
            type = "friend_added",
            silent = silent,
            createdAt = System.currentTimeMillis()
        )
    )

    override suspend fun sendEvent(event: FriendEvent): AppResult<Unit> =
        withContext(io) {
            try {
                val ref = notificationsCol.document()
                ref.set(event.copy(id = ref.id).toDto()).addOnFailureListener { e ->
                    android.util.Log.w("QismaRepo", "sendEvent failed", e)
                }
                AppResult.Success(Unit)
            } catch (e: Exception) {
                // فشل الإشعار لا يفشل العملية الأصلية — يُسجل فقط.
                android.util.Log.w("QismaRepo", "sendEvent dispatch failed", e)
                AppResult.Success(Unit)
            }
        }

    override fun observeIncomingEvents(userId: String): Flow<List<FriendEvent>> = callbackFlow {
        val reg = notificationsCol.whereEqualTo("toUserId", userId)
            .addSnapshotListener { snap, error ->
                if (error != null) return@addSnapshotListener
                trySend(
                    snap?.documents?.mapNotNull { it.toFriendEvent() }
                        ?.sortedByDescending { it.createdAt }
                        .orEmpty()
                )
            }
        awaitClose { reg.remove() }
    }

    override suspend fun consumeEvent(eventId: String): AppResult<Unit> = withContext(io) {
        try {
            // تعليم كمقروء (يبقى في الصندوق للمراجعة).
            notificationsCol.document(eventId).update("read", true)
                .addOnFailureListener { e ->
                    android.util.Log.w("QismaRepo", "consumeEvent failed", e)
                }
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(FirebaseErrorMapper.dbMessage(e), e)
        }
    }

    override suspend fun markAllRead(userId: String): AppResult<Unit> = withContext(io) {
        try {
            val snap: QuerySnapshot = notificationsCol.whereEqualTo("toUserId", userId)
                .get().await()
            val batch = db.batch()
            for (doc in snap.documents) {
                batch.update(doc.reference, "read", true)
            }
            // كتابة تفاؤلية بلا انتظار (تعلق offline).
            batch.commit().addOnFailureListener { e ->
                android.util.Log.w("QismaRepo", "markAllRead failed", e)
            }
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل تعليم المقروء"), e)
        }
    }

    override suspend fun deleteEvent(eventId: String): AppResult<Unit> = withContext(io) {
        try {
            notificationsCol.document(eventId).delete().addOnFailureListener { e ->
                android.util.Log.w("QismaRepo", "deleteEvent failed", e)
            }
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل حذف الإشعار"), e)
        }
    }
}
