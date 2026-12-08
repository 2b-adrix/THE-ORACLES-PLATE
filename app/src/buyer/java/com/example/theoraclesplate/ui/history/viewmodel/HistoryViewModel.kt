package com.example.theoraclesplate.ui.history.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.realtime.RealtimeEventClient
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.CartConflictException
import com.example.theoraclesplate.model.Order
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistoryState(
    val orders: List<Order> = emptyList(),
    val reviewedOrderIds: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val isSubmittingReview: Boolean = false,
    val error: String? = null,
    val reorderConflictOrder: Order? = null,
    val reorderConflictMessage: String? = null
)

sealed class HistoryEvent {
    data class Reorder(val order: Order, val replaceCart: Boolean = false) : HistoryEvent()
    data class CancelOrder(val orderId: String) : HistoryEvent()
    data class SubmitReview(val orderId: String, val rating: Float, val comment: String) : HistoryEvent()
    object Refresh : HistoryEvent()
    object DismissConflict : HistoryEvent()
}

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    private val tokenManager: TokenManager,
    private val realtimeEventClient: RealtimeEventClient
) : ViewModel() {

    private val _state = MutableStateFlow(HistoryState())
    val state = _state.asStateFlow()

    private val _eventFlow = MutableSharedFlow<UiEvent>()
    val eventFlow = _eventFlow.asSharedFlow()

    init {
        getOrderHistory()
        if (tokenManager.isLoggedIn()) {
            realtimeEventClient.ensureConnected()
        }
        viewModelScope.launch {
            realtimeEventClient.events.collect { event ->
                if (event.eventType.startsWith("ORDER_") || event.eventType.startsWith("DELIVERY_") || event.eventType == "DISPATCH_ALERT") {
                    getOrderHistory()
                }
            }
        }
    }

    fun getOrderHistory() {
        viewModelScope.launch {
            if (!tokenManager.isLoggedIn()) {
                _state.value = _state.value.copy(error = "User not logged in.", isLoading = false)
                return@launch
            }
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val orders = platformV1Repository.getMyOrders()
                _state.value = _state.value.copy(orders = orders, isLoading = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load order history."
                )
            }
        }
    }

    fun onEvent(event: HistoryEvent) {
        when (event) {
            is HistoryEvent.Refresh -> getOrderHistory()
            is HistoryEvent.DismissConflict -> {
                _state.value = _state.value.copy(reorderConflictOrder = null, reorderConflictMessage = null)
            }
            is HistoryEvent.Reorder -> {
                viewModelScope.launch {
                    _state.value = _state.value.copy(
                        isLoading = true,
                        reorderConflictOrder = null,
                        reorderConflictMessage = null
                    )
                    try {
                        if (!tokenManager.isLoggedIn()) {
                            _eventFlow.emit(UiEvent.ShowSnackbar("You need to be logged in to reorder."))
                            _state.value = _state.value.copy(isLoading = false)
                            return@launch
                        }
                        var first = true
                        for (item in event.order.items) {
                            val foodId = item.foodItemId.ifBlank { item.id }
                            platformV1Repository.addCartItem(
                                foodItemId = foodId,
                                quantity = item.quantity.coerceAtLeast(1),
                                replaceCart = event.replaceCart && first
                            )
                            first = false
                        }
                        _eventFlow.emit(UiEvent.NavigateToCart)
                    } catch (conflict: CartConflictException) {
                        _state.value = _state.value.copy(
                            reorderConflictOrder = event.order,
                            reorderConflictMessage = conflict.message
                        )
                    } catch (e: Exception) {
                        _eventFlow.emit(UiEvent.ShowSnackbar(e.message ?: "Failed to reorder items."))
                    } finally {
                        _state.value = _state.value.copy(isLoading = false)
                    }
                }
            }
            is HistoryEvent.CancelOrder -> {
                viewModelScope.launch {
                    _state.value = _state.value.copy(isLoading = true)
                    try {
                        platformV1Repository.cancelOrder(event.orderId, "Cancelled by buyer")
                        _eventFlow.emit(UiEvent.ShowSnackbar("Order cancelled successfully."))
                        getOrderHistory()
                    } catch (e: Exception) {
                        _state.value = _state.value.copy(isLoading = false)
                        _eventFlow.emit(UiEvent.ShowSnackbar(e.message ?: "Failed to cancel order."))
                    }
                }
            }
            is HistoryEvent.SubmitReview -> {
                viewModelScope.launch {
                    _state.value = _state.value.copy(isSubmittingReview = true)
                    try {
                        platformV1Repository.submitOrderReview(
                            orderId = event.orderId,
                            rating = event.rating,
                            comment = event.comment
                        )
                        _state.value = _state.value.copy(
                            reviewedOrderIds = _state.value.reviewedOrderIds + event.orderId,
                            isSubmittingReview = false
                        )
                        _eventFlow.emit(UiEvent.ShowSnackbar("Thank you! Your review has been submitted."))
                    } catch (e: Exception) {
                        val msg = e.message ?: "Failed to submit review."
                        val alreadyReviewed = msg.contains("already reviewed", ignoreCase = true)
                        _state.value = _state.value.copy(
                            reviewedOrderIds = if (alreadyReviewed) _state.value.reviewedOrderIds + event.orderId else _state.value.reviewedOrderIds,
                            isSubmittingReview = false
                        )
                        _eventFlow.emit(UiEvent.ShowSnackbar(msg))
                    }
                }
            }
        }
    }

    sealed class UiEvent {
        object NavigateToCart : UiEvent()
        data class ShowSnackbar(val message: String) : UiEvent()
    }
}
