package com.example.theoraclesplate.buyer.ui.tracking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.realtime.RealtimeConnectionState
import com.example.theoraclesplate.data.realtime.RealtimeEvent
import com.example.theoraclesplate.data.realtime.RealtimeEventClient
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.model.OrderTrackingDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OrderTrackingState(
    val order: Order? = null,
    val tracking: OrderTrackingDto? = null,
    val deliveryOtp: String? = null,
    val isOtpLoading: Boolean = false,
    val connectionState: RealtimeConnectionState = RealtimeConnectionState.DISCONNECTED,
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class OrderTrackingViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    private val realtimeEventClient: RealtimeEventClient
) : ViewModel() {

    private val _state = MutableStateFlow(OrderTrackingState())
    val state: StateFlow<OrderTrackingState> = _state.asStateFlow()

    private var pollJob: Job? = null
    private var realtimeJob: Job? = null
    private var connectionJob: Job? = null

    fun startTracking(orderId: String) {
        realtimeEventClient.ensureConnected()

        connectionJob?.cancel()
        connectionJob = viewModelScope.launch {
            realtimeEventClient.connectionState.collectLatest { conn ->
                _state.value = _state.value.copy(connectionState = conn)
            }
        }

        realtimeJob?.cancel()
        realtimeJob = viewModelScope.launch {
            realtimeEventClient.events.collect { event ->
                handleRealtimeEvent(orderId, event)
            }
        }

        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = _state.value.order == null, error = null)
            while (isActive) {
                val isTerminal = fetchOrderAndTracking(orderId)
                if (isTerminal) break
                delay(6000)
            }
        }
    }

    fun refreshDeliveryOtp(orderId: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isOtpLoading = true)
            val otp = runCatching { platformV1Repository.generateDeliveryOtp(orderId).deliveryOtp }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
            _state.value = _state.value.copy(
                deliveryOtp = otp ?: _state.value.deliveryOtp,
                isOtpLoading = false
            )
        }
    }

    private suspend fun fetchOrderAndTracking(orderId: String): Boolean {
        return try {
            coroutineScope {
                val orderDeferred = async { platformV1Repository.getOrderById(orderId) }
                val trackingDeferred = async { runCatching { platformV1Repository.getOrderTracking(orderId) }.getOrNull() }
                val order = orderDeferred.await()
                val tracking = trackingDeferred.await() ?: _state.value.tracking
                val isTerminal = order.status in setOf("DELIVERED", "CANCELLED", "REJECTED", "DELIVERY_FAILED")
                val currentOtp = when {
                    isTerminal -> null
                    !_state.value.deliveryOtp.isNullOrBlank() -> _state.value.deliveryOtp
                    else -> runCatching { platformV1Repository.generateDeliveryOtp(orderId).deliveryOtp }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                }
                _state.value = _state.value.copy(
                    order = order,
                    tracking = tracking,
                    deliveryOtp = currentOtp,
                    isLoading = false,
                    error = null
                )
                isTerminal
            }
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                isLoading = false,
                error = e.message ?: "Failed to load order status"
            )
            false
        }
    }

    private fun handleRealtimeEvent(orderId: String, event: RealtimeEvent) {
        when (event.eventType) {
            "DRIVER_LOCATION" -> {
                val activeOrders = (event.payload["activeOrderIds"] as? List<*>)
                    ?.mapNotNull { it?.toString() }
                    ?: emptyList()
                val driverUserId = event.payload["driverUserId"]?.toString()
                val currentDriverId = _state.value.tracking?.deliveryPersonId ?: _state.value.order?.deliveryPersonId
                val matchesOrder = orderId in activeOrders || (driverUserId != null && driverUserId == currentDriverId)
                if (!matchesOrder) return

                val lat = (event.payload["lat"] as? Number)?.toDouble() ?: return
                val lng = (event.payload["lng"] as? Number)?.toDouble() ?: return
                val updatedAt = event.payload["updatedAt"]?.toString() ?: event.timestamp
                val currentTracking = _state.value.tracking ?: _state.value.order?.let { order ->
                    OrderTrackingDto(
                        orderId = order.orderId,
                        orderNumber = order.orderNumber,
                        status = order.status,
                        restaurantName = order.restaurantName,
                        pickupLat = order.pickupLat,
                        pickupLng = order.pickupLng,
                        deliveryLat = order.deliveryLat,
                        deliveryLng = order.deliveryLng,
                        deliveryPersonId = order.deliveryPersonId,
                        deliveryPersonName = order.deliveryPersonName
                    )
                }
                if (currentTracking != null) {
                    _state.value = _state.value.copy(
                        tracking = currentTracking.copy(
                            driverLat = lat,
                            driverLng = lng,
                            driverLocationUpdatedAt = updatedAt
                        )
                    )
                }
            }
            "ORDER_ACCEPTED",
            "ORDER_REJECTED",
            "ORDER_PREPARING",
            "ORDER_READY_FOR_PICKUP",
            "ORDER_CANCELLED",
            "DELIVERY_ACCEPTED",
            "ORDER_PICKED_UP",
            "ORDER_DELIVERED",
            "DISPATCH_ALERT" -> {
                val eventOrderId = event.payload["orderId"]?.toString() ?: event.aggregateId
                if (eventOrderId == orderId) {
                    viewModelScope.launch {
                        fetchOrderAndTracking(orderId)
                    }
                }
            }
        }
    }
}
