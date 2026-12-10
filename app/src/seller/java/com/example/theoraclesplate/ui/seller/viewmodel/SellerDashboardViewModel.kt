package com.example.theoraclesplate.ui.seller.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.realtime.RealtimeEventClient
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.CityDto
import com.example.theoraclesplate.model.CreateRestaurantRequest
import com.example.theoraclesplate.model.FinanceSummaryDto
import com.example.theoraclesplate.model.FinancialLedgerEntryDto
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.model.RestaurantDto
import com.example.theoraclesplate.model.SellerSettlementDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class RestaurantBranch(
    val id: String,
    val name: String,
    val city: String,
    val status: String = "PENDING",
    val isOnline: Boolean = false
)

data class SellerDashboardState(
    val sellerName: String = "",
    val sellerId: String = "",
    val cities: List<CityDto> = emptyList(),
    val selectedRestaurant: RestaurantBranch? = null,
    val availableRestaurants: List<RestaurantBranch> = emptyList(),
    val isOnline: Boolean = false,
    val todayOrdersCount: Int = 0,
    val todayRevenue: Double = 0.0,
    val pendingOrdersCount: Int = 0,
    val completedOrdersCount: Int = 0,
    val incomingOrders: List<Order> = emptyList(),
    val preparingOrders: List<Order> = emptyList(),
    val readyOrders: List<Order> = emptyList(),
    val completedOrders: List<Order> = emptyList(),
    val grossOrderValue: Double = 0.0,
    val platformCommission: Double = 0.0,
    val netEarnings: Double = 0.0,
    val pendingSettlement: Double = 0.0,
    val financeSummary: FinanceSummaryDto? = null,
    val settlements: List<SellerSettlementDto> = emptyList(),
    val ledgerEntries: List<FinancialLedgerEntryDto> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class SellerDashboardViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    private val tokenManager: TokenManager,
    private val realtimeEventClient: RealtimeEventClient
) : ViewModel() {

    private val _state = MutableStateFlow(
        SellerDashboardState(
            sellerName = tokenManager.getUserName() ?: "Seller Partner",
            sellerId = tokenManager.getUserId().orEmpty()
        )
    )
    val state: StateFlow<SellerDashboardState> = _state.asStateFlow()

    init {
        loadSellerDashboard()
        if (tokenManager.isLoggedIn()) {
            realtimeEventClient.ensureConnected()
        }
        viewModelScope.launch {
            realtimeEventClient.events.collect { event ->
                if (event.eventType.startsWith("ORDER_") || event.eventType.startsWith("DELIVERY_")) {
                    loadSellerDashboard()
                }
            }
        }
    }

    fun loadSellerDashboard() {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = true,
                errorMessage = null,
                sellerName = tokenManager.getUserName() ?: "Seller Partner",
                sellerId = tokenManager.getUserId().orEmpty()
            )
            try {
                var cities: List<CityDto> = emptyList()
                var restaurants: List<RestaurantDto> = emptyList()
                var settlements: List<SellerSettlementDto> = emptyList()
                var ledger: List<FinancialLedgerEntryDto> = emptyList()

                coroutineScope {
                    val citiesDeferred = async { runCatching { platformV1Repository.getActiveCities() }.getOrDefault(emptyList()) }
                    val restaurantsDeferred = async { platformV1Repository.getSellerRestaurants() }
                    val settlementsDeferred = async { runCatching { platformV1Repository.getSellerSettlements() }.getOrDefault(emptyList()) }
                    val ledgerDeferred = async { runCatching { platformV1Repository.getSellerFinanceLedger() }.getOrDefault(emptyList()) }

                    cities = citiesDeferred.await()
                    restaurants = restaurantsDeferred.await()
                    settlements = settlementsDeferred.await()
                    ledger = ledgerDeferred.await()
                }

                val branches = restaurants.map { it.toBranch() }
                val savedId = tokenManager.getSelectedRestaurantId()
                val selected = branches.firstOrNull { it.id == savedId } ?: branches.firstOrNull()
                if (selected != null) {
                    tokenManager.saveSelectedRestaurantId(selected.id)
                }

                var orders: List<Order> = emptyList()
                var financeSummary: FinanceSummaryDto? = null
                if (selected != null) {
                    coroutineScope {
                        val ordersDeferred = async { platformV1Repository.getSellerOrders(restaurantId = selected.id) }
                        val financeDeferred = async { runCatching { platformV1Repository.getSellerFinanceSummary(selected.id) }.getOrNull() }
                        orders = ordersDeferred.await()
                        financeSummary = financeDeferred.await()
                    }
                }

                val rawSelected = restaurants.firstOrNull { it.id == selected?.id }
                val commissionRate = (rawSelected?.commissionRate ?: 15.0) / 100.0

                applyDashboardData(
                    cities = cities,
                    branches = branches,
                    selected = selected,
                    orders = orders,
                    commissionRate = commissionRate,
                    financeSummary = financeSummary,
                    settlements = settlements,
                    ledgerEntries = ledger
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Failed to load seller dashboard"
                )
            }
        }
    }

    private fun applyDashboardData(
        cities: List<CityDto>,
        branches: List<RestaurantBranch>,
        selected: RestaurantBranch?,
        orders: List<Order>,
        commissionRate: Double,
        financeSummary: FinanceSummaryDto?,
        settlements: List<SellerSettlementDto>,
        ledgerEntries: List<FinancialLedgerEntryDto>
    ) {
        val incoming = orders.filter { it.normalizedStatus() in setOf("PLACED", "AWAITING_SELLER", "PENDING", "NEW") }
        val preparing = orders.filter { it.normalizedStatus() in setOf("ACCEPTED", "PREPARING") }
        val ready = orders.filter { it.normalizedStatus() in setOf("READY_FOR_PICKUP", "READY", "PICKED_UP", "OUT_FOR_DELIVERY") }
        val completed = orders.filter { it.normalizedStatus() in setOf("DELIVERED", "COMPLETED") }

        val useLedger = financeSummary != null && financeSummary.deliveredOrdersCount > 0L
        val gross = if (useLedger) financeSummary!!.grossRevenue else completed.sumOf { it.totalAmount }
        val commission = if (useLedger) financeSummary!!.platformCommission else (gross * commissionRate)
        val net = if (useLedger) financeSummary!!.sellerNetEarned else (gross - commission)
        val pendingSettle = if (useLedger) financeSummary!!.sellerPendingSettlement else (preparing + ready).sumOf { it.totalAmount * (1.0 - commissionRate) }

        _state.value = _state.value.copy(
            cities = cities,
            availableRestaurants = branches,
            selectedRestaurant = selected,
            isOnline = selected?.isOnline ?: false,
            incomingOrders = incoming,
            preparingOrders = preparing,
            readyOrders = ready,
            completedOrders = completed,
            todayOrdersCount = orders.size,
            todayRevenue = gross,
            pendingOrdersCount = incoming.size,
            completedOrdersCount = completed.size,
            grossOrderValue = gross,
            platformCommission = commission,
            netEarnings = net,
            pendingSettlement = pendingSettle,
            financeSummary = financeSummary,
            settlements = settlements,
            ledgerEntries = ledgerEntries,
            isLoading = false
        )
    }

    fun selectRestaurant(branch: RestaurantBranch) {
        tokenManager.saveSelectedRestaurantId(branch.id)
        _state.value = _state.value.copy(
            selectedRestaurant = branch,
            isOnline = branch.isOnline
        )
        loadSellerDashboard()
    }

    fun createRestaurant(
        name: String,
        cityId: String,
        address: String,
        phone: String?
    ) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)
            try {
                val city = _state.value.cities.firstOrNull { it.id == cityId }
                val created = platformV1Repository.createSellerRestaurant(
                    CreateRestaurantRequest(
                        name = name.trim(),
                        cityId = cityId,
                        address = address.trim(),
                        lat = city?.centerLat ?: 24.5854,
                        lng = city?.centerLng ?: 73.7125,
                        phone = phone?.takeIf { it.isNotBlank() }
                    )
                )
                tokenManager.saveSelectedRestaurantId(created.id)
                loadSellerDashboard()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Failed to create restaurant"
                )
            }
        }
    }

    fun toggleOnlineStatus() {
        val current = _state.value.selectedRestaurant ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(errorMessage = null)
            try {
                val updated = platformV1Repository.toggleRestaurantOnline(current.id, !_state.value.isOnline)
                _state.value = _state.value.copy(
                    isOnline = updated.isOnline,
                    selectedRestaurant = updated.toBranch()
                )
                loadSellerDashboard()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    errorMessage = e.message ?: "Unable to toggle online status"
                )
            }
        }
    }

    fun acceptOrder(orderId: String, prepMinutes: Int = 20) {
        viewModelScope.launch {
            try {
                platformV1Repository.sellerAcceptOrder(orderId, prepMinutes)
                loadSellerDashboard()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun rejectOrder(orderId: String, reason: String) {
        viewModelScope.launch {
            try {
                platformV1Repository.sellerRejectOrder(orderId, reason.ifBlank { "Rejected by restaurant" })
                loadSellerDashboard()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun markPreparing(orderId: String) {
        viewModelScope.launch {
            try {
                platformV1Repository.sellerMarkPreparing(orderId)
                loadSellerDashboard()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun markReady(orderId: String) {
        viewModelScope.launch {
            try {
                platformV1Repository.sellerMarkReady(orderId)
                loadSellerDashboard()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun updateOrderStatus(orderId: String, newStatus: String, prepMinutes: Int = 20) {
        when (newStatus.trim().uppercase(Locale.ROOT).replace(" ", "_")) {
            "ACCEPTED" -> acceptOrder(orderId, prepMinutes)
            "PREPARING" -> markPreparing(orderId)
            "READY", "READY_FOR_PICKUP" -> markReady(orderId)
            "REJECTED", "CANCELLED" -> rejectOrder(orderId, "Rejected by seller")
        }
    }

    private fun Order.normalizedStatus(): String =
        status.trim().uppercase(Locale.ROOT).replace(" ", "_")

    private fun RestaurantDto.toBranch(): RestaurantBranch = RestaurantBranch(
        id = id,
        name = name,
        city = cityName,
        status = approvalStatus,
        isOnline = isOnline
    )
}
