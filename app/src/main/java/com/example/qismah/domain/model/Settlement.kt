package com.example.qismah.domain.model

import androidx.compose.runtime.Immutable

/**
 * التسوية (دفعة تصفية دين) — تطابق Collection ‏"settlements" في Firestore.
 *
 * @param paidBy المُرسل (المدين الذي يدفع)
 * @param paidTo المستلم (الدائن)
 */
@Immutable
data class Settlement(
    val id: String = "",
    val groupId: String = "",
    val paidBy: String = "",
    val paidTo: String = "",
    val amount: Double = 0.0,
    /** Unix epoch millis */
    val date: Long = System.currentTimeMillis()
)
