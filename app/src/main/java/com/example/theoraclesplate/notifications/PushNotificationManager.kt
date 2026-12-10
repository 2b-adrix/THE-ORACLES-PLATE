package com.example.theoraclesplate.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.theoraclesplate.BuildConfig
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class PushNotificationManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tokenManager: TokenManager,
    private val platformV1Repository: PlatformV1Repository
) {
    companion object {
        const val CHANNEL_ORDERS = "orders_updates"
        const val CHANNEL_DELIVERY_OFFERS = "delivery_offers"
        const val CHANNEL_GENERAL = "general_alerts"

        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(NotificationManager::class.java) ?: return

            val ordersChannel = NotificationChannel(
                CHANNEL_ORDERS,
                "Order Updates",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time notifications for order confirmation, preparation, and delivery"
            }

            val deliveryChannel = NotificationChannel(
                CHANNEL_DELIVERY_OFFERS,
                "Delivery Offers & Dispatch",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Incoming delivery assignments and pickup updates"
            }

            val generalChannel = NotificationChannel(
                CHANNEL_GENERAL,
                "General Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Account and platform updates"
            }

            manager.createNotificationChannels(listOf(ordersChannel, deliveryChannel, generalChannel))
        }
    }

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun isFirebaseConfigured(): Boolean {
        return runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
    }

    fun hasNotificationPermission(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    private var lastRegisteredToken: String? = null
    private var lastRegisteredUserId: String? = null
    private var lastRegisteredFlavor: String? = null

    fun syncCurrentTokenIfLoggedIn() {
        ensureChannels(context)
        if (!tokenManager.isLoggedIn() || !isFirebaseConfigured()) {
            return
        }
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                if (!token.isNullOrBlank()) {
                    registerToken(token)
                }
            }
        }
    }

    fun registerToken(token: String) {
        val trimmedToken = token.trim()
        val currentUserId = tokenManager.getUserId().orEmpty()
        val currentFlavor = BuildConfig.FLAVOR

        if (!tokenManager.isLoggedIn() || trimmedToken.isBlank()) {
            return
        }

        synchronized(this) {
            if (trimmedToken == lastRegisteredToken &&
                currentUserId == lastRegisteredUserId &&
                currentFlavor == lastRegisteredFlavor
            ) {
                return
            }
        }

        ioScope.launch {
            runCatching {
                platformV1Repository.registerFcmToken(trimmedToken, currentFlavor)
                synchronized(this@PushNotificationManager) {
                    lastRegisteredToken = trimmedToken
                    lastRegisteredUserId = currentUserId
                    lastRegisteredFlavor = currentFlavor
                }
            }
        }
    }

    suspend fun unregisterCurrentToken() {
        if (!tokenManager.isLoggedIn()) {
            return
        }
        val token = fetchCurrentTokenOrNull()
        runCatching {
            platformV1Repository.unregisterFcmToken(token)
            synchronized(this) {
                lastRegisteredToken = null
                lastRegisteredUserId = null
                lastRegisteredFlavor = null
            }
        }
    }

    private suspend fun fetchCurrentTokenOrNull(): String? {
        if (!isFirebaseConfigured()) return null
        return withTimeoutOrNull(2500L) {
            suspendCancellableCoroutine { cont ->
                val result = runCatching {
                    FirebaseMessaging.getInstance().token
                        .addOnSuccessListener { token ->
                            if (cont.isActive) cont.resume(token?.takeIf { it.isNotBlank() })
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                }
                if (result.isFailure && cont.isActive) {
                    cont.resume(null)
                }
            }
        }
    }
}
