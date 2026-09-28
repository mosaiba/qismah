package com.example.qismah.domain.repository

import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.Group
import kotlinx.coroutines.flow.Flow

/**
 * عقد المجموعات — التنفيذ في Data عبر Firestore Collection ‏"groups".
 * يعتمد على Offline Persistence: القراءة من الكاش أولاً تلقائياً.
 */
interface GroupRepository {

    /** بث مجموعات مستخدم معين (عضو فيها). */
    fun observeUserGroups(userId: String): Flow<List<Group>>

    /** بث مجموعة واحدة بالـ ID. */
    fun observeGroup(groupId: String): Flow<Group?>

    suspend fun getGroup(groupId: String): AppResult<Group>

    /**
     * @param memberIds قائمة IDs الأعضاء (يجب أن تتضمن المنشئ).
     * @param currency عملة المجموعة (EGP/SAR/YER/...) — تلزم كل مصاريفها.
     * @param coverUrl غلاف المجموعة (يُرفع بعد الإنشاء عادة — يقبل فارغاً).
     */
    suspend fun createGroup(
        name: String,
        createdBy: String,
        memberIds: List<String>,
        currency: String = "EGP",
        coverUrl: String = ""
    ): AppResult<Group>

    suspend fun addMember(groupId: String, userId: String): AppResult<Unit>

    suspend fun removeMember(groupId: String, userId: String): AppResult<Unit>

    /** تحديث بيانات المجموعة (اسم/عملة) — للمنشئ فقط (يُفرض في الـ VM والقواعد). */
    suspend fun updateGroup(group: Group): AppResult<Group>

    suspend fun deleteGroup(groupId: String): AppResult<Unit>
}
