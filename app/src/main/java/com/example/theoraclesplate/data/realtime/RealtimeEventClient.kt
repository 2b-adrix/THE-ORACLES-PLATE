package com.example.theoraclesplate.data.realtime

import com.example.theoraclesplate.BuildConfig
import com.example.theoraclesplate.data.local.TokenManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import javax.inject.Inject
import javax.inject.Singleton

data class RealtimeEvent(
    val eventId: String = "",
    val eventType: String = "",
    val aggregateType: String = "",
    val aggregateId: String = "",
    val timestamp: String = "",
    val payload: Map<String, Any?> = emptyMap()
)

enum class RealtimeConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

@Singleton
class RealtimeEventClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val tokenManager: TokenManager
) {
    private val gson = Gson()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _events = MutableSharedFlow<RealtimeEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<RealtimeEvent> = _events.asSharedFlow()

    private val _connectionState = MutableStateFlow(RealtimeConnectionState.DISCONNECTED)
    val connectionState: StateFlow<RealtimeConnectionState> = _connectionState.asStateFlow()

    @Volatile
    private var activeSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var backoffMs: Long = 2000L

    init {
        scope.launch {
            tokenManager.sessionExpiredFlow.collectLatest {
                disconnect()
            }
        }
    }

    fun ensureConnected() {
        val token = tokenManager.getToken()
        if (token.isNullOrBlank()) {
            disconnect()
            return
        }
        if (activeSocket != null || _connectionState.value == RealtimeConnectionState.CONNECTING) {
            return
        }
        connectInternal(token)
    }

    fun disconnect() {
        reconnectJob?.cancel()
        reconnectJob = null
        activeSocket?.close(1000, "Client disconnected")
        activeSocket = null
        _connectionState.value = RealtimeConnectionState.DISCONNECTED
    }

    private fun connectInternal(token: String) {
        val wsUrl = buildWsUrl(BuildConfig.API_BASE_URL)
        _connectionState.value = RealtimeConnectionState.CONNECTING

        val request = Request.Builder()
            .url(wsUrl)
            .header("Authorization", "Bearer $token")
            .build()

        activeSocket = okHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                backoffMs = 2000L
                _connectionState.value = RealtimeConnectionState.CONNECTED
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                parseEvent(text)?.let { event ->
                    _events.tryEmit(event)
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                activeSocket = null
                _connectionState.value = RealtimeConnectionState.DISCONNECTED
                scheduleReconnect()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                activeSocket = null
                _connectionState.value = RealtimeConnectionState.DISCONNECTED
                scheduleReconnect()
            }
        })
    }

    private fun scheduleReconnect() {
        if (!tokenManager.isLoggedIn()) return
        if (reconnectJob?.isActive == true) return
        val delayMs = backoffMs
        backoffMs = (backoffMs * 2).coerceAtMost(20000L)
        reconnectJob = scope.launch {
            delay(delayMs)
            val token = tokenManager.getToken()
            if (!token.isNullOrBlank()) {
                connectInternal(token)
            }
        }
    }

    internal fun parseEvent(rawJson: String): RealtimeEvent? {
        return runCatching {
            val type = object : TypeToken<Map<String, Any?>>() {}.type
            val map: Map<String, Any?> = gson.fromJson(rawJson, type) ?: return null
            @Suppress("UNCHECKED_CAST")
            val payload = (map["payload"] as? Map<String, Any?>) ?: emptyMap()
            RealtimeEvent(
                eventId = map["eventId"]?.toString().orEmpty(),
                eventType = map["eventType"]?.toString().orEmpty(),
                aggregateType = map["aggregateType"]?.toString().orEmpty(),
                aggregateId = map["aggregateId"]?.toString().orEmpty(),
                timestamp = map["timestamp"]?.toString().orEmpty(),
                payload = payload
            )
        }.getOrNull()
    }

    internal fun buildWsUrl(httpBaseUrl: String): String {
        val trimmed = httpBaseUrl.trim().trimEnd('/')
        val wsBase = when {
            trimmed.startsWith("https://", ignoreCase = true) -> "wss://" + trimmed.removePrefix("https://")
            trimmed.startsWith("http://", ignoreCase = true) -> "ws://" + trimmed.removePrefix("http://")
            else -> "ws://$trimmed"
        }
        return "$wsBase/ws/events"
    }
}
