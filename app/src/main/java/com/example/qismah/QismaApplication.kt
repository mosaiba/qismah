package com.example.qismah

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.qismah.core.notifications.NotificationChannels
import com.example.qismah.data.remote.supabase.SupabaseUserSync
import com.example.qismah.notifications.ReminderScheduler
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * نقطة دخول Hilt + مزود WorkManager بحقن Hilt
 * (لتغذية DebtReminderWorker بالمستودعات).
 */
@HiltAndroidApp
class QismaApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var userSync: SupabaseUserSync

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        // Hybrid push channels (money + mentions + reminders).
        NotificationChannels.ensureAll(this)
        // Spec §2: register this device's FCM token against users.fcm_token.
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                appScope.launch {
                    runCatching { userSync.updateFcmToken(token) }
                }
            }
        }
        // تذكير يومي بالديون — يُجدول مرة واحدة ويبقى (KEEP).
        ReminderScheduler.scheduleDaily(this)
    }
}
