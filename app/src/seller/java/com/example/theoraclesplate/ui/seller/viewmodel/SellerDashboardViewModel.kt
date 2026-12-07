package com.example.theoraclesplate.ui.seller.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.domain.use_case.OrderUseCases
import com.example.theoraclesplate.model.Order
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RestaurantBranch(
    val id: String,
    val name: String,
    val city: String,
    val status: String = "APPROVED"
)

data class SellerDashboardState(
    val sellerName: String = "Aditya Mishra",
    val sellerId: String = "SEL-90182",
    val selectedRestaurant: RestaurantBranch = RestaurantBranch("rest-1", "Italian Bistro (Main)", "Gangrar"),
    val availableRestaurants: List<RestaurantBranch> = listOf(
        RestaurantBranch("rest-1", "Italian Bistro (Main)", "Gangrar"),
        RestaurantBranch("rest-2", "Italian Bistro", "Chittorgarh Branch"),
        RestaurantBranch("rest-3", "Italian Bistro", "Udaipur Branch")
    ),
    val isOnline: Boolean = true,
    val todayOrdersCount: Int = 28,
    val todayRevenue: Double = 4250.0,
    val pendingOrdersCount: Int = 4,
    val completedOrdersCount: Int = 24,
    val incomingOrders: List<Order> = emptyList(),
    val preparingOrders: List<Order> = emptyList(),
    val readyOrders: List<Order> = emptyList(),
    val completedOrders: List<Order> = emptyList(),
    val grossOrderValue: Double = 32450.0,
    val platformCommission: Double = 4867.5, // 15%
    val netEarnings: Double = 27582.5,
    val pendingSettlement: Double = 3450.0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class SellerDashboardViewModel @Inject constructor(
    private val orderUseCases: OrderUseCases
) : ViewModel() {

    private val _state = MutableStateFlow(SellerDashboardState())
    val state: StateFlow<SellerDashboardState> = _state.asStateFlow()

    init {
        loadSellerDashboard()
    }

    fun loadSellerDashboard() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            try {
                val orders = orderUseCases.getOrdersForSeller(_state.value.selectedRestaurant.id).firstOrNull() ?: emptyList()
                val incoming = orders.filter { it.status == "Pending" || it.status == "Assigned" || it.status == "New" }
                val preparing = orders.filter { it.status == "Preparing" || it.status == "Accepted" }
                val ready = orders.filter { it.status == "Ready" || it.status == "Ready for Pickup" }
                val completed = orders.filter { it.status == "Delivered" || it.status == "Completed" }

                _state.value = _state.value.copy(
                    incomingOrders = incoming,
                    preparingOrders = preparing,
                    readyOrders = ready,
                    completedOrders = completed,
                    pendingOrdersCount = incoming.size,
                    completedOrdersCount = completed.size,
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

    fun selectRestaurant(branch: RestaurantBranch) {
        _state.value = _state.value.copy(selectedRestaurant = branch)
        loadSellerDashboard()
    }

    fun toggleOnlineStatus() {
        _state.value = _state.value.copy(isOnline = !_state.value.isOnline)
    }

    fun updateOrderStatus(orderId: String, newStatus: String) {
        viewModelScope.launch {
            try {
                orderUseCases.updateOrderStatus(orderId, newStatus)
                loadSellerDashboard()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }
}
