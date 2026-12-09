package com.example.theoraclesplate.location

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.theoraclesplate.MainActivity
import com.example.theoraclesplate.R
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.location.LocationProviderHelper
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class DeliveryLocationForegroundService : Service() {

    @Inject
    lateinit var locationProviderHelper: LocationProviderHelper

    @Inject
    lateinit var platformV1Repository: PlatformV1Repository

    @Inject
    lateinit var tokenManager: TokenManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var trackingJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP || !tokenManager.isLoggedIn() || !locationProviderHelper.hasLocationPermission()) {
            stopTrackingAndSelf()
            return START_NOT_STICKY
        }

        ensureNotificationChannel()
        val notification = buildNotification("Sharing live delivery location for active dispatch")
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            } else {
                0
            }
        )

        startLocationStreaming()
        return START_STICKY
    }

    private fun startLocationStreaming() {
        if (trackingJob?.isActive == true) return
        trackingJob = serviceScope.launch {
            locationProviderHelper.locationUpdatesFlow(intervalMs = 8000L)
                .catch {
                    stopTrackingAndSelf()
                }
                .collect { (lat, lng) ->
                    if (!tokenManager.isLoggedIn() || !locationProviderHelper.hasLocationPermission()) {
                        stopTrackingAndSelf()
                        return@collect
                    }
                    runCatching {
                        platformV1Repository.updateDriverLocation(lat, lng)
                    }
                }
        }
    }

    private fun stopTrackingAndSelf() {
        trackingJob?.cancel()
        trackingJob = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Active Delivery Location",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Displayed while you are online or completing a delivery"
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(contentText: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.logo2)
            .setContentTitle("Oracle's Plate Delivery Online")
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()
    }

    override fun onDestroy() {
        trackingJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "delivery_tracking"
        private const val NOTIFICATION_ID = 7001
        private const val ACTION_START = "com.example.theoraclesplate.delivery.ACTION_START_LOCATION"
        private const val ACTION_STOP = "com.example.theoraclesplate.delivery.ACTION_STOP_LOCATION"

        fun start(context: Context) {
            runCatching {
                val intent = Intent(context, DeliveryLocationForegroundService::class.java).apply {
                    action = ACTION_START
                }
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                val intent = Intent(context, DeliveryLocationForegroundService::class.java).apply {
                    action = ACTION_STOP
                }
                context.stopService(intent)
            }
        }
    }
}
