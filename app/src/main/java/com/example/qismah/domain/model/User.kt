package com.example.qismah.domain.model

import androidx.compose.runtime.Immutable

/**
 * مستخدم التطبيق — يطابق Collection ‏"users" في Firestore.
 */
@Immutable
data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val avatarUrl: String = "",
    /**
     * رقم الهاتف بصيغة E.164 (اختياري) — لمطابقة جهات الاتصال.
     * يُدخله المستخدم في التسجيل/الملف، ويُطبّع تلقائياً.
     */
    val phone: String = "",
    /** قائمة IDs الأصدقاء (إضافة أحادية — لاختيار سريع عند إنشاء المجموعات) */
    val friends: List<String> = emptyList()
)
