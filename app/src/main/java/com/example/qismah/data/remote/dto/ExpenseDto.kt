package com.example.qismah.data.remote.dto

import com.example.qismah.domain.model.Expense
import com.example.qismah.domain.model.ExpenseCategory
import com.example.qismah.domain.model.ExpensePayment
import com.example.qismah.domain.model.ExpenseSplit
import com.example.qismah.domain.model.SplitType
import com.google.firebase.firestore.DocumentSnapshot

/** عنصر واحد من Array ‏"splits" داخل مستند المصروف. */
data class ExpenseSplitDto(
    val userId: String = "",
    val owedAmount: Double = 0.0
)

/** عنصر واحد من Array ‏"payments" (الدافعون المتعددون). */
data class ExpensePaymentDto(
    val userId: String = "",
    val paidAmount: Double = 0.0
)

/**
 * DTO لمستند expenses.
 * يُخزن [category] و [splitType] كنص (enum name) لسهولة القراءة في Console.
 */
data class ExpenseDto(
    val groupId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val currency: String = "EGP",
    val paidBy: String = "",
    val payments: List<ExpensePaymentDto> = emptyList(),
    val date: Long = 0L,
    val createdAt: Long = 0L,
    val category: String = ExpenseCategory.OTHER.name,
    val splitType: String = SplitType.EQUAL.name,
    val splits: List<ExpenseSplitDto> = emptyList()
)

fun DocumentSnapshot.toExpense(): Expense? {
    val dto = toObject(ExpenseDto::class.java) ?: return null
    return Expense(
        id = id,
        groupId = dto.groupId,
        title = dto.title,
        amount = dto.amount,
        currency = dto.currency.ifBlank { "EGP" },
        paidBy = dto.paidBy.ifBlank { dto.payments.firstOrNull()?.userId.orEmpty() },
        payments = dto.payments.map { ExpensePayment(userId = it.userId, paidAmount = it.paidAmount) },
        date = dto.date,
        createdAt = dto.createdAt,
        category = runCatching { ExpenseCategory.valueOf(dto.category) }
            .getOrDefault(ExpenseCategory.OTHER),
        splitType = runCatching { SplitType.valueOf(dto.splitType) }
            .getOrDefault(SplitType.EQUAL),
        splits = dto.splits.map { ExpenseSplit(userId = it.userId, owedAmount = it.owedAmount) }
    )
}

fun Expense.toDto(): ExpenseDto = ExpenseDto(
    groupId = groupId,
    title = title,
    amount = amount,
    currency = currency,
    paidBy = paidBy.ifBlank { payments.firstOrNull()?.userId.orEmpty() },
    payments = payments.map { ExpensePaymentDto(userId = it.userId, paidAmount = it.paidAmount) },
    date = date,
    createdAt = createdAt,
    category = category.name,
    splitType = splitType.name,
    splits = splits.map { ExpenseSplitDto(userId = it.userId, owedAmount = it.owedAmount) }
)
