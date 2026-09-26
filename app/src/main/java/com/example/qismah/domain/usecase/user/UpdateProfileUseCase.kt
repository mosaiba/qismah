package com.example.qismah.domain.usecase.user

import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.User
import com.example.qismah.domain.repository.UserRepository
import javax.inject.Inject

class UpdateProfileUseCase @Inject constructor(
    private val repo: UserRepository
) {
    suspend operator fun invoke(
        userId: String,
        name: String,
        avatarUrl: String = "",
        phone: String? = null,
        region: String = ""
    ): AppResult<User> {
        if (userId.isBlank()) return AppResult.Error("يجب تسجيل الدخول أولاً")
        if (name.isBlank()) return AppResult.Error("الاسم مطلوب")
        if (!phone.isNullOrBlank() &&
            com.example.qismah.core.phone.PhoneUtils.toE164Smart(
                phone, region.ifBlank { null }
            ) == null
        ) {
            return AppResult.Error("رقم الهاتف غير صالح — جرّب بمفتاح الدولة (+967)")
        }
        return repo.updateProfile(userId, name, avatarUrl, phone, region)
    }
}
