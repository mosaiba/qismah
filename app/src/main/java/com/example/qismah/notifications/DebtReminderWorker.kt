package com.example.qismah.notifications

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.qismah.R
import com.example.qismah.core.notifications.NotificationChannels
import com.example.qismah.domain.repository.AuthRepository
import com.example.qismah.domain.repository.ExpenseRepository
import com.example.qismah.domain.repository.GroupRepository
import com.example.qismah.domain.repository.SettlementRepository
import com.example.qismah.domain.usecase.balance.CalculateBalancesUseCase
import com.example.qismah.domain.usecase.balance.SimplifyDebtsUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * عامل التذكير اليومي (Notify v2): يحسب ديون المستخدم الحالي (مدين فقط)
 * ويعرض إشعاراً واحداً ملخصاً عبر قناة التذكيرات الموحدة.
 * لا يعمل لغير المسجلين، ولا يزعج من لا ديون عليه.
 */
@HiltWorker
class DebtReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val auth: AuthRepository,
    private val groups: GroupRepository,
    private val expenses: ExpenseRepository,
    private val settlements: SettlementRepository,
    private val calculateBalances: CalculateBalancesUseCase,
    private val simplifyDebts: SimplifyDebtsUseCase
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val me = auth.getCurrentUser() ?: return Result.success()
            val myGroups = groups.observeUserGroups(me.id).first()
            var debtsCount = 0
            var groupsWithDebts = 0
            for (g in myGroups) {
                val ex = expenses.observeGroupExpenses(g.id).first()
                val st = settlements.observeGroupSettlements(g.id).first()
                val mine = simplifyDebts(calculateBalances(ex, st, g.members))
                    .filter { it.fromUserId == me.id }
                if (mine.isNotEmpty()) {
                    debtsCount += mine.size
                    groupsWithDebts++
                }
            }
            if (debtsCount > 0) {
                showReminder(debtsCount, groupsWithDebts)
            }
            Result.success()
        } catch (e: Exception) {
            // فشل عابر (كاش فارغ أول مرة) — أعد المحاولة لاحقاً دون إزعاج.
            Result.retry()
        }
    }

    private fun showReminder(debtsCount: Int, groupsCount: Int) {
        val body = applicationContext.getString(
            R.string.debts_reminder_body, debtsCount, groupsCount,
        )
        NotificationChannels.show(
            applicationContext,
            NotificationChannels.REMINDERS,
            applicationContext.getString(R.string.debts_reminder_title),
            body,
            kind = "reminder",
            notificationId = NOTIFICATION_DEBTS_ID,
        )
    }

    companion object {
        const val NOTIFICATION_DEBTS_ID = 1001
        const val UNIQUE_WORK_NAME = "daily_debt_reminders"
    }
}
