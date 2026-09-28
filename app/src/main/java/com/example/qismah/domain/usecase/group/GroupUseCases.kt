package com.example.qismah.domain.usecase.group

import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.Group
import com.example.qismah.domain.repository.GroupRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class CreateGroupUseCase @Inject constructor(
    private val repo: GroupRepository
) {
    suspend operator fun invoke(
        name: String,
        createdBy: String,
        memberIds: List<String>,
        currency: String = "EGP",
        coverUrl: String = ""
    ): AppResult<Group> {
        if (name.isBlank()) return AppResult.Error("اسم المجموعة مطلوب")
        if (createdBy.isBlank()) return AppResult.Error("يجب تسجيل الدخول أولاً")
        if (memberIds.isEmpty()) return AppResult.Error("أضف عضواً واحداً على الأقل")
        // نضمن وجود المنشئ ضمن الأعضاء.
        val members = (memberIds + createdBy).distinct()
        return repo.createGroup(name.trim(), createdBy, members, currency.ifBlank { "EGP" }, coverUrl)
    }
}

class GetUserGroupsUseCase @Inject constructor(
    private val repo: GroupRepository
) {
    operator fun invoke(userId: String): Flow<List<Group>> = repo.observeUserGroups(userId)
}

class GetGroupByIdUseCase @Inject constructor(
    private val repo: GroupRepository
) {
    operator fun invoke(groupId: String): Flow<Group?> = repo.observeGroup(groupId)
}
