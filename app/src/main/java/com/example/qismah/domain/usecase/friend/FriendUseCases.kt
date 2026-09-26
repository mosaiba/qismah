package com.example.qismah.domain.usecase.friend

import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.User
import com.example.qismah.domain.repository.FriendRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetFriendsUseCase @Inject constructor(
    private val repo: FriendRepository
) {
    operator fun invoke(userId: String): Flow<List<User>> = repo.observeFriends(userId)
}

class AddFriendUseCase @Inject constructor(
    private val repo: FriendRepository
) {
    suspend operator fun invoke(
        userId: String,
        friendId: String,
        source: String = FriendRepository.SOURCE_EMAIL
    ): AppResult<Unit> {
        if (userId.isBlank()) return AppResult.Error("يجب تسجيل الدخول أولاً")
        if (friendId.isBlank()) return AppResult.Error("الصديق غير محدد")
        if (userId == friendId) return AppResult.Error("لا يمكنك إضافة نفسك كصديق")
        return repo.addFriend(userId, friendId, source)
    }
}

class RemoveFriendUseCase @Inject constructor(
    private val repo: FriendRepository
) {
    suspend operator fun invoke(userId: String, friendId: String): AppResult<Unit> {
        if (userId.isBlank() || friendId.isBlank()) {
            return AppResult.Error("بيانات غير مكتملة")
        }
        return repo.removeFriend(userId, friendId)
    }
}
