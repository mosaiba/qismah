package com.example.qismah.domain.usecase.expense

import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.Expense
import com.example.qismah.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import kotlin.math.abs

class AddExpenseUseCase @Inject constructor(
    private val repo: ExpenseRepository
) {
    suspend operator fun invoke(expense: Expense): AppResult<Expense> {
        if (expense.groupId.isBlank()) return AppResult.Error("المجموعة غير محددة")
        if (expense.title.isBlank()) return AppResult.Error("عنوان المصروف مطلوب")
        if (expense.amount <= 0) return AppResult.Error("يجب أن يكون المبلغ أكبر من صفر")
        val payers = expense.effectivePayers()
        if (payers.isEmpty()) return AppResult.Error("حدد من دفع المصروف")
        val paidSum = payers.sumOf { it.paidAmount }
        if (abs(paidSum - expense.amount) > 0.01) {
            return AppResult.Error("مجموع ما دفعه الدافعون ($paidSum) لا يساوي المبلغ (${expense.amount})")
        }
        if (expense.splits.isEmpty()) return AppResult.Error("حدد تفاصيل التقسيم")
        val sum = expense.splits.sumOf { it.owedAmount }
        if (abs(sum - expense.amount) > 0.01) {
            return AppResult.Error("مجموع الحصص ($sum) لا يساوي المبلغ (${expense.amount})")
        }
        return repo.addExpense(expense)
    }
}

class GetGroupExpensesUseCase @Inject constructor(
    private val repo: ExpenseRepository
) {
    operator fun invoke(groupId: String): Flow<List<Expense>> = repo.observeGroupExpenses(groupId)
}

class DeleteExpenseUseCase @Inject constructor(
    private val repo: ExpenseRepository
) {
    suspend operator fun invoke(expenseId: String): AppResult<Unit> {
        if (expenseId.isBlank()) return AppResult.Error("المصروف غير محدد")
        return repo.deleteExpense(expenseId)
    }
}

class UpdateExpenseUseCase @Inject constructor(
    private val repo: ExpenseRepository
) {
    /** نفس تحقق الإضافة — يُستخدم عند تعديل المنشئ للمصروف. */
    suspend operator fun invoke(expense: Expense): AppResult<Expense> {
        if (expense.id.isBlank()) return AppResult.Error("المصروف غير محدد")
        if (expense.groupId.isBlank()) return AppResult.Error("المجموعة غير محددة")
        if (expense.title.isBlank()) return AppResult.Error("عنوان المصروف مطلوب")
        if (expense.amount <= 0) return AppResult.Error("يجب أن يكون المبلغ أكبر من صفر")
        val payers = expense.effectivePayers()
        if (payers.isEmpty()) return AppResult.Error("حدد من دفع المصروف")
        val paidSum = payers.sumOf { it.paidAmount }
        if (abs(paidSum - expense.amount) > 0.01) {
            return AppResult.Error("مجموع ما دفعه الدافعون ($paidSum) لا يساوي المبلغ (${expense.amount})")
        }
        if (expense.splits.isEmpty()) return AppResult.Error("حدد تفاصيل التقسيم")
        val sum = expense.splits.sumOf { it.owedAmount }
        if (abs(sum - expense.amount) > 0.01) {
            return AppResult.Error("مجموع الحصص ($sum) لا يساوي المبلغ (${expense.amount})")
        }
        return repo.updateExpense(expense)
    }
}
