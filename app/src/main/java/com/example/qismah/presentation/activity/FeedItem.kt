package com.example.qismah.presentation.activity

import androidx.compose.runtime.Immutable
import com.example.qismah.domain.model.Expense
import com.example.qismah.domain.model.Settlement

/**
 * عنصر في سجل النشاط الموحد (مصاريف + تسويات كل مجموعاتي، مرتبة بالأحدث).
 */
sealed interface FeedItem {
    val id: String
    val date: Long
}

@Immutable
data class ExpenseFeedItem(
    val groupId: String,
    val groupName: String,
    val expense: Expense,
    /** أسماء الدافعين */
    val payerNames: String,
    override val id: String = "e_${expense.id}",
    override val date: Long = expense.date
) : FeedItem

@Immutable
data class SettlementFeedItem(
    val groupId: String,
    val groupName: String,
    val settlement: Settlement,
    val fromName: String,
    val toName: String,
    override val id: String = "s_${settlement.id}",
    override val date: Long = settlement.date
) : FeedItem
