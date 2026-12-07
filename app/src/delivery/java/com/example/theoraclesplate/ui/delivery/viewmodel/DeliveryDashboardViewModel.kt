package com.example.theoraclesplate.ui.delivery.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.domain.use_case.DeliveryUseCases
import com.example.theoraclesplate.model.Order
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeliveryDashboardState(
    val deliveryBoyId: String = "DB-10245",
    val deliveryBoyName: String = "Aditya Mishra",
    val isOnline: Boolean = true,
    val todayDeliveriesCount: Int = 12,
    val todayEarnings: Double = 850.0,
    val pendingOrdersCount: Int = 3,
    val inProgressOrdersCount: Int = 2,
    val assignedOrders: List<Order> = emptyList(),
    val activeOrders: List<Order> = emptyList(),
    val completedOrders: List<Order> = emptyList(),
    val totalEarnings: Double = 12450.0,
    val pendingPayout: Double = 1500.0,
    val cashCollectedToday: Double = 1850.0,
    val rating: Float = 4.8f,
    val totalDeliveries: Int = 450,
    val vehicleDetails: String = "Motorcycle • NSW-9821",
    val licenseNumber: String = "DL-982103984",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class DeliveryDashboardViewModel @Inject constructor(
    private val deliveryUseCases: DeliveryUseCases
) : ViewModel() {

    private val _state = MutableStateFlow(DeliveryDashboardState())
    val state: StateFlow<DeliveryDashboardState> = _state.asStateFlow()

    init {
        loadDashboardData()
    }

    fun loadDashboardData() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            try {
                // Fetch assigned/ready for pickup orders
                val readyOrders = deliveryUseCases.getReadyForPickupOrders().firstOrNull() ?: emptyList()
                val activeOrders = deliveryUseCases.getOutForDeliveryOrders().firstOrNull() ?: emptyList()
                val deliveredOrders = deliveryUseCases.getDeliveredOrders().firstOrNull() ?: emptyList()

                _state.value = _state.value.copy(
                    assignedOrders = readyOrders,
                    activeOrders = activeOrders,
                    completedOrders = deliveredOrders,
                    todayDeliveriesCount = deliveredOrders.size.coerceAtLeast(12),
                    pendingOrdersCount = readyOrders.size,
                    inProgressOrdersCount = activeOrders.size,
                    isLoading = false
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = e.message
                )
            }
        }
    }

    fun toggleOnlineStatus() {
        _state.value = _state.value.copy(isOnline = !_state.value.isOnline)
    }

    fun updateOrderStatus(orderId: String, newStatus: String) {
        viewModelScope.launch {
            try {
                deliveryUseCases.updateOrderStatus(orderId, newStatus)
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun acceptOrder(orderId: String) {
        viewModelScope.launch {
            try {
                val orderToAccept = _state.value.assignedOrders.find { it.orderId == orderId }
                    ?: Order(orderId = orderId)
                deliveryUseCases.acceptOrder(orderToAccept)
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }
}
