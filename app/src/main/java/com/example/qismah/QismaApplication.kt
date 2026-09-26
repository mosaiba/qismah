package com.example.qismah

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.qismah.notifications.FriendEventNotifier
import com.example.qismah.notifications.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * نقطة دخول Hilt + مزود WorkManager بحقن Hilt
 * (لتغذية DebtReminderWorker بالمستودعات).
 */
@HiltAndroidApp
class QismaApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var friendEventNotifier: FriendEventNotifier

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        // تذكير يومي بالديون — يُجدول مرة واحدة ويبقى (KEEP).
        ReminderScheduler.scheduleDaily(this)
        // مراقبة إشعارات الأصدقاء الواردة ("فلان أضافك").
        friendEventNotifier.start()
    }
}
