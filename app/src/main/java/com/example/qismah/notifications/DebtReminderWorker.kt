package com.example.qismah.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.qismah.MainActivity
import com.example.qismah.R
import com.example.qismah.domain.repository.AuthRepository
import com.example.qismah.domain.repository.ExpenseRepository
import com.example.qismah.domain.repository.GroupRepository
import com.example.qismah.domain.repository.SettlementRepository
import com.example.qismah.domain.usecase.balance.CalculateBalancesUseCase
import com.example.qismah.domain.usecase.balance.SimplifyDebtsUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/** قناة إشعارات التذكيرات (مشتركة لكل إشعارات الديون المحلية). */
const val REMINDERS_CHANNEL_ID = "debt_reminders"

/**
 * عامل التذكير اليومي: يحسب ديون المستخدم الحالي (مدين فقط)
 * من الكاش المحلي (يعمل offline) ويعرض إشعاراً واحداً ملخصاً.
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
        val manager = applicationContext
            .getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(
                REMINDERS_CHANNEL_ID,
                applicationContext.getString(R.string.reminders_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pending = PendingIntent.getActivity(
            applicationContext, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(applicationContext, REMINDERS_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(applicationContext.getString(R.string.debts_reminder_title))
            .setContentText(
                applicationContext.getString(
                    R.string.debts_reminder_body, debtsCount, groupsCount
                )
            )
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    applicationContext.getString(
                        R.string.debts_reminder_body, debtsCount, groupsCount
                    )
                )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        manager.notify(NOTIFICATION_DEBTS_ID, notification)
    }

    companion object {
        const val NOTIFICATION_DEBTS_ID = 1001
        const val UNIQUE_WORK_NAME = "daily_debt_reminders"
    }
}
