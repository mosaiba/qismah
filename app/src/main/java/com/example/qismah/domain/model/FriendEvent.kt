package com.example.qismah.domain.model

import androidx.compose.runtime.Immutable

/**
 * حدث وارد للمستخدم (إشعار داخل التطبيق).
 * يُكتب في Collection ‏"notifications" ويُستهلك (يُحذف) بعد العرض.
 */
@Immutable
data class FriendEvent(
    val id: String = "",
    /** مستلم الحدث */
    val toUserId: String = "",
    /** من قام بالفعل */
    val fromUserId: String = "",
    val fromName: String = "",
    /** friend_added / settlement_done — قابل للتوسع */
    val type: String = "friend_added",
    /** لتسوية دين: المبلغ المؤكد استلامه */
    val amount: Double = 0.0,
    val currency: String = "EGP",
    val groupName: String = "",
    /** لتعديل/حذف مصروف: عنوان المصروف */
    val detail: String = "",
    /** مقروء — صندوق الإشعارات الدائم (غير المقروء بشارة) */
    val read: Boolean = false,
    /**
     * صامت (QR حضوريا): رسالة داخل التطبيق فقط بلا إشعار نظام.
     * البريد/جهات الاتصال: إشعار نظام.
     */
    val silent: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
