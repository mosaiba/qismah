package com.example.qismah.domain.repository

import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.FriendEvent
import com.example.qismah.domain.model.User
import kotlinx.coroutines.flow.Flow

/**
 * عقد الأصدقاء — يُخزنون كمصفوفة friends في مستند المستخدم نفسه
 * (لا collection جديدة).
 * الإضافة **متبادلة تلقائياً**: كل طرف يظهر في قائمة الآخر.
 * (تتطلب قاعدة users الاستثناء الخاص — راجع تعليمات النشر)
 */
interface FriendRepository {

    companion object {
        const val SOURCE_EMAIL = "email"
        const val SOURCE_QR = "qr"
        const val SOURCE_CONTACTS = "contacts"
        const val SOURCE_FRIENDS = "friends"
    }

    /** بث قائمة أصدقاء مستخدم (كائنات كاملة، لا IDs فقط). */
    fun observeFriends(userId: String): Flow<List<User>>

    /**
     * @param source مصدر الإضافة (email/qr/contacts/friends) —
     *   الـ QR صامت (رسالة داخل التطبيق)، والباقي إشعار نظام للطرف الثاني.
     */
    suspend fun addFriend(
        userId: String,
        friendId: String,
        source: String = SOURCE_EMAIL
    ): AppResult<Unit>

    suspend fun removeFriend(userId: String, friendId: String): AppResult<Unit>

    /**
     * إشعار الطرف الثاني ("فلان أضافك") — يُستدعى تلقائياً مع الإضافة المتبادلة.
     * @param silent صامت (QR): رسالة داخل التطبيق فقط. غيره: إشعار نظام.
     */
    suspend fun notifyFriendAdded(
        toUserId: String,
        fromUser: User,
        silent: Boolean = false
    ): AppResult<Unit>

    /**
     * حدث عام (مثل تأكيد تسوية) — إشعار نظام دائماً لغير الصامت.
     */
    suspend fun sendEvent(event: FriendEvent): AppResult<Unit>

    /** بث الأحداث الواردة لي (صندوق دائم مرتب بالأحدث). */
    fun observeIncomingEvents(userId: String): Flow<List<FriendEvent>>

    /**
     * استهلاك حدث بعد عرضه كنظام (تعليم كمقروء — يبقى في الصندوق).
     * الأحداث الصامتة تستهلكها شاشة الأصدقاء بنفس الطريقة.
     */
    suspend fun consumeEvent(eventId: String): AppResult<Unit>

    /** تعليم كل الوارد كمقروء. */
    suspend fun markAllRead(userId: String): AppResult<Unit>

    /** حذف حدث من الصندوق نهائياً (باختيار المستخدم). */
    suspend fun deleteEvent(eventId: String): AppResult<Unit>
}
