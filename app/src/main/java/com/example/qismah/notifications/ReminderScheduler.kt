package com.example.qismah.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * جدولة التذكير اليومي بالديون (مرة كل 24 ساعة، تُحفظ عبر إعادة التشغيل).
 * يعمل offline — الحساب من الكاش المحلي.
 */
object ReminderScheduler {

    fun scheduleDaily(context: Context) {
        val request = PeriodicWorkRequestBuilder<DebtReminderWorker>(24, TimeUnit.HOURS)
            .addTag(DebtReminderWorker.UNIQUE_WORK_NAME)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DebtReminderWorker.UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
