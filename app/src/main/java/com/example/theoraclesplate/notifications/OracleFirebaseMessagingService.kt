package com.example.theoraclesplate.notifications

import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.theoraclesplate.R
import com.example.theoraclesplate.data.local.TokenManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class OracleFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var pushNotificationManager: PushNotificationManager

    @Inject
    lateinit var tokenManager: TokenManager

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (tokenManager.isLoggedIn()) {
            pushNotificationManager.registerToken(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        PushNotificationManager.ensureChannels(applicationContext)

        if (!pushNotificationManager.hasNotificationPermission()) {
            return
        }

        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "You have a new update."
        val eventType = message.data["eventType"] ?: message.data["type"] ?: ""
        val orderId = message.data["orderId"]

        val channelId = when {
            eventType.contains("OFFER", ignoreCase = true) ||
                eventType.contains("DELIVERY_", ignoreCase = true) -> PushNotificationManager.CHANNEL_DELIVERY_OFFERS
            eventType.contains("ORDER", ignoreCase = true) || !orderId.isNullOrBlank() -> PushNotificationManager.CHANNEL_ORDERS
            else -> PushNotificationManager.CHANNEL_GENERAL
        }

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!orderId.isNullOrBlank()) {
                putExtra("extra_order_id", orderId)
            }
            if (eventType.isNotBlank()) {
                putExtra("extra_event_type", eventType)
            }
        }

        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                this,
                (orderId ?: eventType).hashCode(),
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .apply {
                if (pendingIntent != null) {
                    setContentIntent(pendingIntent)
                }
            }
            .build()

        val notificationId = (orderId ?: "${title}_${System.currentTimeMillis()}").hashCode()
        runCatching {
            NotificationManagerCompat.from(this).notify(notificationId, notification)
        }
    }
}
