package com.example.qismah.domain.usecase.auth

import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.User
import com.example.qismah.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val repo: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String): AppResult<User> {
        if (email.isBlank() || password.isBlank()) {
            return AppResult.Error("البريد الإلكتروني وكلمة المرور مطلوبان")
        }
        if (!email.contains("@")) return AppResult.Error("صيغة البريد الإلكتروني غير صحيحة")
        return repo.login(email.trim(), password)
    }
}

class RegisterUseCase @Inject constructor(
    private val repo: AuthRepository
) {
    suspend operator fun invoke(
        name: String,
        email: String,
        password: String,
        phone: String = "",
        region: String = ""
    ): AppResult<User> {
        if (name.isBlank()) return AppResult.Error("الاسم مطلوب")
        if (email.isBlank() || !email.contains("@")) {
            return AppResult.Error("صيغة البريد الإلكتروني غير صحيحة")
        }
        if (password.length < 6) return AppResult.Error("كلمة المرور يجب أن تكون 6 أحرف على الأقل")
        // الهاتف إجباري — به يجدك أصدقاؤك من جهات الاتصال.
        if (phone.isBlank()) return AppResult.Error("رقم الهاتف مطلوب")
        if (com.example.qismah.core.phone.PhoneUtils.toE164Smart(
                phone, region.ifBlank { null }
            ) == null
        ) {
            return AppResult.Error("رقم الهاتف غير صالح — جرّب بمفتاح الدولة (+967)")
        }
        return repo.register(name.trim(), email.trim(), password, phone.trim(), region)
    }
}

class LogoutUseCase @Inject constructor(
    private val repo: AuthRepository
) {
    suspend operator fun invoke(): AppResult<Unit> = repo.logout()
}

class ObserveAuthStateUseCase @Inject constructor(
    private val repo: AuthRepository
) {
    operator fun invoke(): Flow<User?> = repo.observeAuthState()
}

class GetCurrentUserUseCase @Inject constructor(
    private val repo: AuthRepository
) {
    suspend operator fun invoke(): User? = repo.getCurrentUser()
}

class SignInWithGoogleUseCase @Inject constructor(
    private val repo: AuthRepository
) {
    suspend operator fun invoke(idToken: String): AppResult<User> {
        if (idToken.isBlank()) return AppResult.Error("فشل الدخول عبر Google — حاول مجدداً")
        return repo.signInWithGoogle(idToken)
    }
}
