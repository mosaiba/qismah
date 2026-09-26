package com.example.qismah.domain.repository

import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.User
import kotlinx.coroutines.flow.Flow

/**
 * عقد المستخدمين — للبحث عن الأعضاء وعرض الأسماء.
 * Collection ‏"users" في Firestore.
 *
 * ملاحظة: كل البريد يُطبّع لـ lowercase عند الحفظ والبحث
 * (بحث Firestore حساس لحالة الأحرف).
 */
interface UserRepository {

    suspend fun getUser(userId: String): User?

    fun observeUser(userId: String): Flow<User?>

    /**
     * بحث دقيق بالبريد.
     * @return Success(user) عند وجوده، Error برسالة عربية ("غير مسجل" أو "لا اتصال").
     */
    suspend fun findByEmail(email: String): AppResult<User>

    /**
     * بحث تدريجي بالبريد.
     * @return Success(list) — القائمة الفارغة تعني "لا نتائج"، و Error تعني فشل (شبكة/صلاحيات).
     */
    suspend fun searchByEmailPrefix(prefix: String, limit: Int = 10): AppResult<List<User>>

    /**
     * تحديث الاسم والهاتف و/أو الصورة. القيم الفارغة تُتجاهل (لا تمسح الموجود).
     * @return المستخدم بعد التحديث.
     */
    suspend fun updateProfile(
        userId: String,
        name: String,
        avatarUrl: String = "",
        phone: String? = null,
        region: String = ""
    ): AppResult<User>

    /**
     * مطابقة دفعة بريدية (لجهات الاتصال) — تُنفذ whereIn على دفعات.
     * @return المستخدمون المسجلون فقط من القائمة.
     */
    suspend fun findByEmails(emails: List<String>): List<User>

    /**
     * مطابقة دفعة هواتف بصيغة E.164 (لجهات الاتصال).
     * @return المستخدمون المسجلون فقط من القائمة.
     */
    suspend fun findByPhones(phonesE164: List<String>): List<User>
}
