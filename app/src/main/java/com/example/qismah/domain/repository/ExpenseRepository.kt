package com.example.qismah.domain.repository

import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.Expense
import kotlinx.coroutines.flow.Flow

/**
 * عقد المصاريف — التنفيذ في Data عبر Firestore Collection ‏"expenses".
 */
interface ExpenseRepository {

    /** بث مصاريف مجموعة مرتبة بالأحدث أولاً. */
    fun observeGroupExpenses(groupId: String): Flow<List<Expense>>

    suspend fun addExpense(expense: Expense): AppResult<Expense>

    suspend fun updateExpense(expense: Expense): AppResult<Expense>

    suspend fun deleteExpense(expenseId: String): AppResult<Unit>
}
