package io.appfactory.subradar.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.appfactory.subradar.MainActivity
import io.appfactory.subradar.R
import io.appfactory.subradar.data.local.SubRadarDatabase
import io.appfactory.subradar.data.preferences.UserPreferencesRepository
import io.appfactory.subradar.data.repository.SubscriptionRepository
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.model.AlertTrigger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object RenewalNotificationHelper {
    const val CHANNEL_ID = "subradar_renewals"
    const val ACTION_MARK_PAID = "io.appfactory.subradar.ACTION_MARK_PAID"
    const val ACTION_SNOOZE_24H = "io.appfactory.subradar.ACTION_SNOOZE_24H"
    const val EXTRA_SUBSCRIPTION_ID = "extra_subscription_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_OPEN_CHECKLIST = "extra_open_checklist"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel =
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.notification_channel_description)
                }
            manager.createNotificationChannel(channel)
        }
    }

    fun canPostNotifications(context: Context): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

    fun showDueAlerts(context: Context, alerts: List<AlertTrigger>) {
        ensureChannel(context)
        if (!canPostNotifications(context)) return

        alerts.take(5).forEach { alert ->
            val notificationId = alert.subscriptionId.hashCode()
            val formattedAmount = CurrencyNormalizer.formatMoney(alert.amount, alert.currencyCode)
            val title =
                if (alert.isTrialAlert) {
                    "Trial ends ${duePhrase(alert.daysUntilDue)}: ${alert.subscriptionName}"
                } else {
                    "Renewal ${duePhrase(alert.daysUntilDue)}: ${alert.subscriptionName}"
                }
            val body =
                if (alert.isTrialAlert) {
                    "Converts to $formattedAmount unless cancelled. Tap for checklist."
                } else {
                    "Scheduled charge: $formattedAmount. Swipe or tap action below."
                }

            val contentIntent =
                PendingIntent.getActivity(
                    context,
                    notificationId,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(EXTRA_SUBSCRIPTION_ID, alert.subscriptionId)
                        putExtra(EXTRA_OPEN_CHECKLIST, true)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

            val paidIntent = buildActionIntent(context, ACTION_MARK_PAID, alert.subscriptionId, notificationId, 1)
            val snoozeIntent = buildActionIntent(context, ACTION_SNOOZE_24H, alert.subscriptionId, notificationId, 2)

            val builder =
                NotificationCompat
                    .Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_popup_reminder)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setContentIntent(contentIntent)
                    .addAction(0, "Mark Paid", paidIntent)
                    .addAction(0, "Snooze 24h", snoozeIntent)
                    .addAction(0, "Cancel Checklist", contentIntent)

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                try {
                    NotificationManagerCompat.from(context).notify(notificationId, builder.build())
                } catch (_: SecurityException) {
                    // Notification permission revoked at runtime; degrade silently offline.
                }
            }
        }
    }

    private fun buildActionIntent(
        context: Context,
        action: String,
        subscriptionId: String,
        notificationId: Int,
        salt: Int,
    ): PendingIntent = PendingIntent.getBroadcast(
        context,
        notificationId + salt,
        Intent(context, RenewalActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_SUBSCRIPTION_ID, subscriptionId)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun duePhrase(daysUntilDue: Int): String = when {
        daysUntilDue <= 0 -> "today"
        daysUntilDue == 1 -> "tomorrow"
        else -> "in ${daysUntilDue}d"
    }
}

class RenewalActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val subscriptionId = intent.getStringExtra(RenewalNotificationHelper.EXTRA_SUBSCRIPTION_ID) ?: return
        val notificationId = intent.getIntExtra(RenewalNotificationHelper.EXTRA_NOTIFICATION_ID, 0)
        val action = intent.action ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo =
                    SubscriptionRepository(
                        database = SubRadarDatabase.getInstance(context),
                        preferencesRepository = UserPreferencesRepository(context),
                    )
                when (action) {
                    RenewalNotificationHelper.ACTION_MARK_PAID ->
                        repo.markPaidAndAdvance(subscriptionId, note = "Logged from notification")
                    RenewalNotificationHelper.ACTION_SNOOZE_24H ->
                        repo.snoozeSubscription(subscriptionId, days = 1L)
                }
                if (notificationId != 0) {
                    NotificationManagerCompat.from(context).cancel(notificationId)
                }
                SubRadarWidgetUpdater.refreshAsync(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
