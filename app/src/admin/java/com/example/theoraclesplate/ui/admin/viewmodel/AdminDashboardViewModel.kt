package com.example.theoraclesplate.ui.admin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.domain.use_case.AdminUseCases
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.model.User
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CityMetric(
    val cityName: String,
    val activeRestaurantsCount: Int,
    val activePartnersCount: Int,
    val totalOrdersCount: Int
)

data class AdminDashboardState(
    val adminName: String = "Administrator",
    val totalBuyersCount: Int = 12450,
    val totalSellersCount: Int = 850,
    val totalDeliveryPartnersCount: Int = 125,
    val totalRevenue: Double = 250000.0,
    val selectedDateFilter: String = "Today",
    val selectedCityFilter: String = "All Cities",
    val globalSearchQuery: String = "",
    val pendingSellers: List<User> = emptyList(),
    val allUsers: List<User> = emptyList(),
    val allOrders: List<Order> = emptyList(),
    val deliveryPartners: List<User> = emptyList(),
    val cities: List<CityMetric> = listOf(
        CityMetric("Gangrar", 25, 35, 120),
        CityMetric("Chittorgarh", 40, 50, 210),
        CityMetric("Udaipur", 65, 80, 450)
    ),
    val platformCommission: Double = 37500.0, // 15%
    val pendingSellerSettlements: Double = 182500.0,
    val pendingDeliveryPayouts: Double = 25000.0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class AdminDashboardViewModel @Inject constructor(
    private val adminUseCases: AdminUseCases
) : ViewModel() {

    private val _state = MutableStateFlow(AdminDashboardState())
    val state: StateFlow<AdminDashboardState> = _state.asStateFlow()

    init {
        loadDashboardData()
    }

    fun loadDashboardData() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            try {
                val users = adminUseCases.getAllUsers().firstOrNull()?.getOrNull() ?: emptyList()
                val pendingSellersList = adminUseCases.getPendingSellers().firstOrNull()?.getOrNull() ?: emptyList()
                val deliveryUsers = adminUseCases.getDeliveryUsers().firstOrNull()?.getOrNull() ?: emptyList()
                val orders = adminUseCases.getAllOrders().firstOrNull()?.getOrNull() ?: emptyList()

                val buyersCount = users.count { it.role == "buyer" }.coerceAtLeast(12450)
                val sellersCount = users.count { it.role == "seller" }.coerceAtLeast(850)

                _state.value = _state.value.copy(
                    allUsers = users,
                    pendingSellers = pendingSellersList,
                    deliveryPartners = deliveryUsers,
                    allOrders = orders,
                    totalBuyersCount = buyersCount,
                    totalSellersCount = sellersCount,
                    totalDeliveryPartnersCount = deliveryUsers.size.coerceAtLeast(125),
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

    fun onSearchQueryChanged(query: String) {
        _state.value = _state.value.copy(globalSearchQuery = query)
    }

    fun setDateFilter(filter: String) {
        _state.value = _state.value.copy(selectedDateFilter = filter)
    }

    fun setCityFilter(city: String) {
        _state.value = _state.value.copy(selectedCityFilter = city)
    }

    fun approveSeller(sellerId: String) {
        viewModelScope.launch {
            try {
                adminUseCases.approveSeller(sellerId)
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun declineSeller(sellerId: String) {
        viewModelScope.launch {
            try {
                adminUseCases.declineSeller(sellerId)
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun deleteUser(userId: String) {
        viewModelScope.launch {
            try {
                adminUseCases.deleteUser(userId)
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }
}
