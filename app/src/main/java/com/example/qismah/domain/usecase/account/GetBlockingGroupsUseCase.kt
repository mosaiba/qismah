package com.example.qismah.domain.usecase.account

import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.repository.ExpenseRepository
import com.example.qismah.domain.repository.GroupRepository
import com.example.qismah.domain.repository.SettlementRepository
import com.example.qismah.domain.usecase.balance.CalculateBalancesUseCase
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import kotlin.math.abs

/**
 * المجموعات التي تمنع حذف الحساب: أي مجموعة رصيد المستخدم فيها غير صفري.
 * @return Success بأسماء المجموعات العائقة (فارغة = الحذف مسموح).
 */
class GetBlockingGroupsUseCase @Inject constructor(
    private val groups: GroupRepository,
    private val expenses: ExpenseRepository,
    private val settlements: SettlementRepository,
    private val balances: CalculateBalancesUseCase
) {
    suspend operator fun invoke(userId: String): AppResult<List<String>> {
        if (userId.isBlank()) return AppResult.Error("يجب تسجيل الدخول أولاً")
        return try {
            val blocking = mutableListOf<String>()
            val myGroups = groups.observeUserGroups(userId).first()
            for (g in myGroups) {
                val exps = expenses.observeGroupExpenses(g.id).first()
                val stls = settlements.observeGroupSettlements(g.id).first()
                val net = balances(exps, stls, g.members)[userId] ?: 0.0
                if (abs(net) > 0.009) blocking += g.name
            }
            AppResult.Success(blocking)
        } catch (e: Exception) {
            AppResult.Error("فشل فحص الأرصدة — تحقق من الاتصال", e)
        }
    }
}
