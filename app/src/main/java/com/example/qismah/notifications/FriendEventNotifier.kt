package com.example.qismah.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.qismah.MainActivity
import com.example.qismah.R
import com.example.qismah.di.ApplicationScope
import com.example.qismah.domain.model.FriendEvent
import com.example.qismah.domain.repository.AuthRepository
import com.example.qismah.domain.repository.FriendRepository
import com.example.qismah.presentation.common.formatMoney
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

const val FRIEND_EVENTS_CHANNEL_ID = "friend_events"

/**
 * مراقب الأحداث الواردة على مستوى التطبيق — **للأحداث غير الصامتة فقط**
 * (البريد/جهات الاتصال): إشعار نظام "فلان أضافك ✓" حتى خارج الشاشة.
 * الأحداث الصامتة (QR حضوري) يتجاهلها هنا وتعرضها شاشة الأصدقاء
 * كرسالة داخل التطبيق — ثم يستهلك كلٌ ما يعرضه (يحذفه) لمرة واحدة.
 *
 * يعمل طالما التطبيق حي (مفتوح أو في الخلفية) + يلحق المتأخرات عند الفتح.
 * (الدفع والتطبيق مغلق تماماً يتطلب FCM مدفوعاً — غير متاح على Spark)
 */
@Singleton
class FriendEventNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val scope: CoroutineScope,
    private val auth: AuthRepository,
    private val friends: FriendRepository
) {
    private val shownIds = mutableSetOf<String>()
    private var started = false

    @OptIn(ExperimentalCoroutinesApi::class)
    fun start() {
        if (started) return
        started = true
        scope.launch {
            auth.observeAuthState().filterNotNull().flatMapLatest { user ->
                friends.observeIncomingEvents(user.id)
            }.collect { events ->
                events.filter { it.id !in shownIds }.forEach { event ->
                    shownIds += event.id
                    when {
                        // صداقة بالبريد/جهات الاتصال: إشعار نظام (الصامت للشاشة فقط).
                        event.type == "friend_added" && !event.silent -> {
                            showFriendAdded(event)
                            friends.consumeEvent(event.id)
                        }
                        // تأكيد تسوية: إشعار نظام دائماً للدافع.
                        event.type == "settlement_done" -> {
                            showSettlementDone(event)
                            friends.consumeEvent(event.id)
                        }
                        // تعديل مصروف: إشعار نظام للأعضاء.
                        event.type == "expense_updated" -> {
                            showExpenseEvent(
                                event = event,
                                titleRes = R.string.expense_updated_title,
                                bodyRes = R.string.expense_updated_body
                            )
                            friends.consumeEvent(event.id)
                        }
                        // حذف مصروف: إشعار نظام للأعضاء.
                        event.type == "expense_deleted" -> {
                            showExpenseEvent(
                                event = event,
                                titleRes = R.string.expense_deleted_title,
                                bodyRes = R.string.expense_deleted_body
                            )
                            friends.consumeEvent(event.id)
                        }
                        // الصامت تستهلكه شاشة الأصدقاء — يُترك هنا.
                    }
                }
            }
        }
    }

    private fun showFriendAdded(event: FriendEvent) {
        showEventNotification(
            id = event.id.hashCode(),
            title = context.getString(R.string.friend_added_title),
            body = context.getString(R.string.friend_added_body, event.fromName)
        )
    }

    private fun showSettlementDone(event: FriendEvent) {
        showEventNotification(
            id = event.id.hashCode(),
            title = context.getString(R.string.settlement_done_title),
            body = context.getString(
                R.string.settlement_done_body,
                event.fromName,
                formatMoney(event.amount, event.currency),
                event.groupName
            )
        )
    }

    private fun showExpenseEvent(event: FriendEvent, titleRes: Int, bodyRes: Int) {
        showEventNotification(
            id = event.id.hashCode(),
            title = context.getString(titleRes),
            body = context.getString(bodyRes, event.fromName, event.detail, event.groupName)
        )
    }

    private fun showEventNotification(id: Int, title: String, body: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(
                FRIEND_EVENTS_CHANNEL_ID,
                context.getString(R.string.friend_events_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            )
        )
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pending = PendingIntent.getActivity(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, FRIEND_EVENTS_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        manager.notify(id, notification)
    }
}
