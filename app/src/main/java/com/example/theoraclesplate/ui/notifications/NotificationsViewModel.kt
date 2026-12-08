package com.example.theoraclesplate.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.realtime.RealtimeConnectionState
import com.example.theoraclesplate.data.realtime.RealtimeEventClient
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.NotificationDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationsUiState(
    val notifications: List<NotificationDto> = emptyList(),
    val unreadCount: Long = 0L,
    val isLoading: Boolean = false,
    val error: String? = null,
    val connectionState: RealtimeConnectionState = RealtimeConnectionState.DISCONNECTED
)

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    private val realtimeEventClient: RealtimeEventClient,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _state = MutableStateFlow(NotificationsUiState())
    val state: StateFlow<NotificationsUiState> = _state.asStateFlow()

    init {
        if (tokenManager.isLoggedIn()) {
            realtimeEventClient.ensureConnected()
            refresh()
        }
        viewModelScope.launch {
            realtimeEventClient.connectionState.collectLatest { connState ->
                _state.value = _state.value.copy(connectionState = connState)
            }
        }
        viewModelScope.launch {
            realtimeEventClient.events.collect { event ->
                if (event.eventType !in setOf("DRIVER_LOCATION", "CONNECTED", "PONG")) {
                    refresh()
                }
            }
        }
    }

    fun refresh() {
        if (!tokenManager.isLoggedIn()) return
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val res = platformV1Repository.getNotifications()
                _state.value = _state.value.copy(
                    notifications = res.notifications,
                    unreadCount = res.unreadCount,
                    isLoading = false
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load notifications"
                )
            }
        }
    }

    fun markRead(notificationId: String) {
        viewModelScope.launch {
            try {
                platformV1Repository.markNotificationRead(notificationId)
                refresh()
            } catch (_: Exception) {
            }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            try {
                platformV1Repository.markAllNotificationsRead()
                refresh()
            } catch (_: Exception) {
            }
        }
    }
}
