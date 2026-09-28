package com.example.qismah.domain.model

import androidx.compose.runtime.Immutable

/**
 * المجموعة — تطابق Collection ‏"groups" في Firestore.
 *
 * @param members قائمة IDs الأعضاء (User IDs).
 */
@Immutable
data class Group(
    val id: String = "",
    val name: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: String = "",
    val members: List<String> = emptyList(),
    /** عملة المجموعة — تُحدد عند الإنشاء (EGP/SAR/YER/...) وتلزم كل مصاريفها */
    val currency: String = "EGP",
    /** غلاف المجموعة (Supabase Storage, اختياري) — aspect 2:1 */
    val coverUrl: String = ""
) {
    /** إجمالي الإنفاق يُحسب في الـ ViewModel من المصاريف، وليس مخزناً في Firestore. */
    fun memberCount(): Int = members.size
}
