package com.example.qismah.data.remote.mapper

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException

/**
 * ترجمة استثناءات Firebase إلى رسائل عربية واضحة للعرض في الـ UI.
 */
object FirebaseErrorMapper {

    fun authMessage(t: Throwable): String = when (t) {
        is FirebaseAuthUserCollisionException -> "هذا البريد الإلكتروني مسجل بالفعل"
        is FirebaseAuthWeakPasswordException -> "كلمة المرور ضعيفة — استخدم 6 أحرف على الأقل"
        is FirebaseAuthInvalidUserException -> "لا يوجد حساب مسجل بهذا البريد الإلكتروني"
        is FirebaseAuthInvalidCredentialsException -> "البريد الإلكتروني أو كلمة المرور غير صحيحة"
        is FirebaseNetworkException -> "لا يوجد اتصال بالإنترنت — تحقق من الشبكة وحاول مجدداً"
        else -> generalMessage(t)
    }

    fun dbMessage(t: Throwable, fallback: String = "حدث خطأ أثناء حفظ البيانات"): String {
        if (t is FirebaseFirestoreException) {
            return when (t.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "لا يوجد اتصال — تم الحفظ محلياً وستتم المزامنة تلقائياً عند عودة الإنترنت"
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "لا تملك صلاحية تنفيذ هذه العملية"
                FirebaseFirestoreException.Code.NOT_FOUND -> "العنصر المطلوب غير موجود"
                FirebaseFirestoreException.Code.ALREADY_EXISTS -> "هذا العنصر موجود بالفعل"
                else -> t.localizedMessage ?: fallback
            }
        }
        return generalMessage(t, fallback)
    }

    private fun generalMessage(t: Throwable, fallback: String = "حدث خطأ غير متوقع"): String =
        t.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
}
