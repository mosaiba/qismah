package com.example.qismah.domain.repository

import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.User
import kotlinx.coroutines.flow.Flow

/**
 * عقد المصادقة — التنفيذ في Data عبر Firebase Auth + Firestore ‏(users).
 */
interface AuthRepository {

    /** المستخدم الحالي (null = غير مسجل الدخول). */
    fun observeAuthState(): Flow<User?>

    suspend fun getCurrentUser(): User?

    suspend fun currentUid(): String?

    suspend fun login(email: String, password: String): AppResult<User>

    suspend fun register(
        name: String,
        email: String,
        password: String,
        phone: String = "",
        /** دولة الرقم المفضلة (من المنتقي/الشريحة) — فارغ = تلقائي */
        region: String = ""
    ): AppResult<User>

    /** الدخول عبر Google بواسطة ID token قادم من Google Sign-In. */
    suspend fun signInWithGoogle(idToken: String): AppResult<User>

    /**
     * حذف الحساب نهائياً (Auth + مستند المستخدم + إزالته من كل المجموعات).
     * يُستدعى فقط بعد التأكد من تصفير كل الأرصدة (GetBlockingGroupsUseCase).
     * قد يفشل إن طالت الجلسة (يتطلب دخولاً حديثاً) — أعد الدخول وحاول.
     */
    suspend fun deleteAccount(): AppResult<Unit>

    suspend fun logout(): AppResult<Unit>
}
