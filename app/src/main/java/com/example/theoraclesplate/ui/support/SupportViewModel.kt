package com.example.theoraclesplate.ui.support

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.realtime.RealtimeEventClient
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.SupportTicketDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SupportUiState(
    val tickets: List<SupportTicketDto> = emptyList(),
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val actionMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class SupportViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    private val tokenManager: TokenManager,
    private val realtimeEventClient: RealtimeEventClient
) : ViewModel() {

    private val _state = MutableStateFlow(SupportUiState())
    val state: StateFlow<SupportUiState> = _state.asStateFlow()

    init {
        if (tokenManager.isLoggedIn()) {
            loadMyTickets()
            realtimeEventClient.ensureConnected()
        }
        viewModelScope.launch {
            realtimeEventClient.events.collect { event ->
                if (event.eventType == "SUPPORT_TICKET_UPDATED") {
                    loadMyTickets()
                }
            }
        }
    }

    fun loadMyTickets() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)
            try {
                val tickets = platformV1Repository.getMySupportTickets()
                _state.value = _state.value.copy(tickets = tickets, isLoading = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Failed to load support tickets"
                )
            }
        }
    }

    fun submitTicket(
        category: String,
        orderId: String?,
        subject: String,
        description: String
    ) {
        if (subject.isBlank() || description.isBlank()) {
            _state.value = _state.value.copy(errorMessage = "Subject and description are required.")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isSubmitting = true, errorMessage = null, actionMessage = null)
            try {
                val created = platformV1Repository.createSupportTicket(
                    category = category,
                    orderId = orderId,
                    subject = subject,
                    description = description
                )
                _state.value = _state.value.copy(
                    tickets = listOf(created) + _state.value.tickets,
                    isSubmitting = false,
                    actionMessage = "Support ticket submitted (#${created.id.take(8)})."
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isSubmitting = false,
                    errorMessage = e.message ?: "Failed to submit support ticket"
                )
            }
        }
    }

    fun clearMessages() {
        _state.value = _state.value.copy(actionMessage = null, errorMessage = null)
    }
}
