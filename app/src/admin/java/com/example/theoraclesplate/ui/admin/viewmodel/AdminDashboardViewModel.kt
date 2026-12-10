package com.example.theoraclesplate.ui.admin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.realtime.RealtimeConnectionState
import com.example.theoraclesplate.data.realtime.RealtimeEventClient
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.domain.use_case.AdminUseCases
import com.example.theoraclesplate.model.AuditLogDto
import com.example.theoraclesplate.model.CityDto
import com.example.theoraclesplate.model.CreateCityRequest
import com.example.theoraclesplate.model.DeliveryPayoutDto
import com.example.theoraclesplate.model.DeliveryProfileDto
import com.example.theoraclesplate.model.FinanceSummaryDto
import com.example.theoraclesplate.model.FinancialLedgerEntryDto
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.model.RestaurantDto
import com.example.theoraclesplate.model.SellerSettlementDto
import com.example.theoraclesplate.model.SupportTicketDto
import com.example.theoraclesplate.model.User
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CityMetric(
    val cityId: String,
    val cityName: String,
    val stateName: String = "",
    val isActive: Boolean = true,
    val centerLat: Double = 0.0,
    val centerLng: Double = 0.0,
    val activeRestaurantsCount: Int,
    val activePartnersCount: Int,
    val totalOrdersCount: Int
)

data class AdminDashboardState(
    val adminName: String = "Administrator",
    val totalBuyersCount: Int = 0,
    val totalSellersCount: Int = 0,
    val totalDeliveryPartnersCount: Int = 0,
    val totalRestaurantsCount: Int = 0,
    val totalRevenue: Double = 0.0,
    val selectedDateFilter: String = "All",
    val selectedCityFilter: String = "All Cities",
    val globalSearchQuery: String = "",
    val pendingSellers: List<User> = emptyList(),
    val pendingRestaurants: List<RestaurantDto> = emptyList(),
    val allRestaurants: List<RestaurantDto> = emptyList(),
    val allUsers: List<User> = emptyList(),
    val allOrders: List<Order> = emptyList(),
    val deliveryPartners: List<DeliveryProfileDto> = emptyList(),
    val liveDriverLocations: Map<String, Pair<Double, Double>> = emptyMap(),
    val liveConnectionState: RealtimeConnectionState = RealtimeConnectionState.DISCONNECTED,
    val cities: List<CityMetric> = emptyList(),
    val supportTickets: List<SupportTicketDto> = emptyList(),
    val auditLogs: List<AuditLogDto> = emptyList(),
    val openSupportTicketsCount: Int = 0,
    val dispatchAlertsCount: Int = 0,
    val platformCommission: Double = 0.0,
    val pendingSellerSettlements: Double = 0.0,
    val pendingDeliveryPayouts: Double = 0.0,
    val financeSummary: FinanceSummaryDto? = null,
    val settlements: List<SellerSettlementDto> = emptyList(),
    val payouts: List<DeliveryPayoutDto> = emptyList(),
    val ledgerEntries: List<FinancialLedgerEntryDto> = emptyList(),
    val actionMessage: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class AdminDashboardViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    private val adminUseCases: AdminUseCases,
    private val tokenManager: TokenManager,
    private val realtimeEventClient: RealtimeEventClient
) : ViewModel() {

    private val _state = MutableStateFlow(
        AdminDashboardState(adminName = tokenManager.getUserName() ?: "Administrator")
    )
    val state: StateFlow<AdminDashboardState> = _state.asStateFlow()

    private var lastLoadTimestamp: Long = 0L

    init {
        loadDashboardData(forceRefresh = true)
        if (tokenManager.isLoggedIn()) {
            realtimeEventClient.ensureConnected()
        }
        viewModelScope.launch {
            realtimeEventClient.connectionState.collectLatest { conn ->
                _state.value = _state.value.copy(liveConnectionState = conn)
            }
        }
        viewModelScope.launch {
            realtimeEventClient.events.collect { event ->
                when (event.eventType) {
                    "DRIVER_LOCATION" -> {
                        val driverId = event.payload["driverUserId"]?.toString()
                        val lat = (event.payload["lat"] as? Number)?.toDouble()
                        val lng = (event.payload["lng"] as? Number)?.toDouble()
                        if (driverId != null && lat != null && lng != null) {
                            val updatedMap = _state.value.liveDriverLocations + (driverId to (lat to lng))
                            val updatedPartners = _state.value.deliveryPartners.map { partner ->
                                if (partner.userId == driverId) {
                                    partner.copy(currentLat = lat, currentLng = lng)
                                } else {
                                    partner
                                }
                            }
                            _state.value = _state.value.copy(
                                liveDriverLocations = updatedMap,
                                deliveryPartners = updatedPartners
                            )
                        }
                    }
                    "ORDER_PLACED",
                    "ORDER_ACCEPTED",
                    "ORDER_REJECTED",
                    "ORDER_PREPARING",
                    "ORDER_READY_FOR_PICKUP",
                    "ORDER_CANCELLED",
                    "DELIVERY_OFFERED",
                    "DELIVERY_ACCEPTED",
                    "ORDER_PICKED_UP",
                    "ORDER_DELIVERED",
                    "DISPATCH_ALERT",
                    "SUPPORT_TICKET_UPDATED" -> loadDashboardData(forceRefresh = true)
                }
            }
        }
    }

    fun loadDashboardData(forceRefresh: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!forceRefresh && now - lastLoadTimestamp < 2000L && _state.value.allUsers.isNotEmpty()) {
            return
        }
        lastLoadTimestamp = now
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = true,
                errorMessage = null,
                adminName = tokenManager.getUserName() ?: "Administrator"
            )
            try {
                var users: List<User> = emptyList()
                var pendingSellers: List<User> = emptyList()
                var restaurants: List<RestaurantDto> = emptyList()
                var partners: List<DeliveryProfileDto> = emptyList()
                var orders: List<Order> = emptyList()
                var adminCities: List<CityDto> = emptyList()
                var supportTickets: List<SupportTicketDto> = emptyList()
                var auditLogs: List<AuditLogDto> = emptyList()
                var financeSummary: FinanceSummaryDto? = null
                var settlements: List<SellerSettlementDto> = emptyList()
                var payouts: List<DeliveryPayoutDto> = emptyList()
                var ledger: List<FinancialLedgerEntryDto> = emptyList()

                coroutineScope {
                    val usersDeferred = async { platformV1Repository.adminListUsers() }
                    val pendingSellersDeferred = async { platformV1Repository.adminListUsers(role = "SELLER", status = "PENDING") }
                    val restaurantsDeferred = async { platformV1Repository.adminListRestaurants() }
                    val partnersDeferred = async { platformV1Repository.adminListDeliveryPartners() }
                    val ordersDeferred = async { platformV1Repository.adminListOrders() }
                    val adminCitiesDeferred = async {
                        runCatching { platformV1Repository.adminListCities() }
                            .getOrElse { runCatching { platformV1Repository.getActiveCities() }.getOrDefault(emptyList()) }
                    }
                    val supportTicketsDeferred = async { runCatching { platformV1Repository.adminListSupportTickets() }.getOrDefault(emptyList()) }
                    val auditLogsDeferred = async { runCatching { platformV1Repository.adminListAuditLogs() }.getOrDefault(emptyList()) }
                    val financeSummaryDeferred = async { runCatching { platformV1Repository.adminGetFinanceSummary() }.getOrNull() }
                    val settlementsDeferred = async { runCatching { platformV1Repository.adminListSettlements() }.getOrDefault(emptyList()) }
                    val payoutsDeferred = async { runCatching { platformV1Repository.adminListPayouts() }.getOrDefault(emptyList()) }
                    val ledgerDeferred = async { runCatching { platformV1Repository.adminGetFinanceLedger() }.getOrDefault(emptyList()) }

                    users = usersDeferred.await()
                    pendingSellers = pendingSellersDeferred.await()
                    restaurants = restaurantsDeferred.await()
                    partners = partnersDeferred.await()
                    orders = ordersDeferred.await()
                    adminCities = adminCitiesDeferred.await()
                    supportTickets = supportTicketsDeferred.await()
                    auditLogs = auditLogsDeferred.await()
                    financeSummary = financeSummaryDeferred.await()
                    settlements = settlementsDeferred.await()
                    payouts = payoutsDeferred.await()
                    ledger = ledgerDeferred.await()
                }

                val pendingRestaurants = restaurants.filter { it.approvalStatus.equals("PENDING", ignoreCase = true) }

                val buyersCount = users.count { user ->
                    user.role.equals("BUYER", ignoreCase = true) ||
                        user.roles.any { it.role.equals("BUYER", ignoreCase = true) }
                }
                val sellersCount = users.count { user ->
                    user.role.equals("SELLER", ignoreCase = true) ||
                        user.roles.any { it.role.equals("SELLER", ignoreCase = true) }
                }

                val deliveredOrders = orders.filter { it.status.equals("DELIVERED", ignoreCase = true) }
                val fallbackRevenue = deliveredOrders.sumOf { it.totalAmount }
                val useLedger = financeSummary != null && financeSummary.deliveredOrdersCount > 0L
                val totalRevenue = if (useLedger) financeSummary!!.grossRevenue else fallbackRevenue
                val commission = if (useLedger) financeSummary!!.platformCommission else (fallbackRevenue * 0.15)
                val driverPending = if (useLedger) financeSummary!!.deliveryPendingPayout else (deliveredOrders.size * 35.0)
                val sellerPending = if (useLedger) financeSummary!!.sellerPendingSettlement
                    else (fallbackRevenue - commission - driverPending).coerceAtLeast(0.0)

                val cityMetrics = adminCities.map { city ->
                    CityMetric(
                        cityId = city.id,
                        cityName = city.name,
                        stateName = city.state,
                        isActive = city.isActive,
                        centerLat = city.centerLat,
                        centerLng = city.centerLng,
                        activeRestaurantsCount = restaurants.count { it.cityId == city.id && it.approvalStatus == "APPROVED" },
                        activePartnersCount = partners.count { it.cityId == city.id && it.kycStatus == "APPROVED" },
                        totalOrdersCount = orders.count { it.cityId == city.id }
                    )
                }

                _state.value = _state.value.copy(
                    allUsers = users,
                    pendingSellers = pendingSellers,
                    pendingRestaurants = pendingRestaurants,
                    allRestaurants = restaurants,
                    deliveryPartners = partners,
                    allOrders = orders,
                    cities = cityMetrics,
                    supportTickets = supportTickets,
                    auditLogs = auditLogs,
                    openSupportTicketsCount = supportTickets.count {
                        it.status.equals("OPEN", ignoreCase = true) || it.status.equals("IN_PROGRESS", ignoreCase = true)
                    },
                    totalBuyersCount = buyersCount,
                    totalSellersCount = sellersCount,
                    totalRestaurantsCount = restaurants.size,
                    totalDeliveryPartnersCount = partners.size,
                    totalRevenue = totalRevenue,
                    platformCommission = commission,
                    pendingSellerSettlements = sellerPending,
                    pendingDeliveryPayouts = driverPending,
                    financeSummary = financeSummary,
                    settlements = settlements,
                    payouts = payouts,
                    ledgerEntries = ledger,
                    dispatchAlertsCount = orders.count { it.dispatchAlert },
                    isLoading = false
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Failed to load admin dashboard"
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
                platformV1Repository.adminApproveRole(sellerId, "SELLER")
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun declineSeller(sellerId: String) {
        viewModelScope.launch {
            try {
                platformV1Repository.adminRejectRole(sellerId, "SELLER")
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun approveRestaurant(restaurantId: String) {
        viewModelScope.launch {
            try {
                platformV1Repository.adminApproveRestaurant(restaurantId)
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun assignDriver(orderId: String, deliveryPartnerId: String, reason: String? = null) {
        viewModelScope.launch {
            try {
                platformV1Repository.adminAssignDriver(orderId, deliveryPartnerId, reason)
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun generateSellerSettlements() {
        viewModelScope.launch {
            try {
                val created = platformV1Repository.adminGenerateSettlements("Weekly seller settlement run")
                _state.value = _state.value.copy(
                    actionMessage = if (created.isEmpty()) "No unsettled seller balances pending." else "Generated ${created.size} seller settlement(s)."
                )
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun markSellerSettlementSettled(settlementId: String, gatewayReferenceId: String? = null) {
        viewModelScope.launch {
            try {
                platformV1Repository.adminMarkSettlementSettled(settlementId, gatewayReferenceId?.takeIf { it.isNotBlank() })
                _state.value = _state.value.copy(actionMessage = "Settlement marked as SETTLED.")
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun generateDeliveryPayouts() {
        viewModelScope.launch {
            try {
                val created = platformV1Repository.adminGeneratePayouts("Weekly delivery payout run")
                _state.value = _state.value.copy(
                    actionMessage = if (created.isEmpty()) "No unsettled partner earnings pending." else "Generated ${created.size} delivery payout(s)."
                )
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun markDeliveryPayoutPaid(payoutId: String, gatewayReferenceId: String? = null) {
        viewModelScope.launch {
            try {
                platformV1Repository.adminMarkPayoutPaid(payoutId, gatewayReferenceId?.takeIf { it.isNotBlank() })
                _state.value = _state.value.copy(actionMessage = "Partner payout marked as PAID.")
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun initiateRefund(orderId: String, amount: Double?, reason: String) {
        viewModelScope.launch {
            try {
                val refund = platformV1Repository.initiateRefund(
                    orderId = orderId,
                    amount = amount,
                    reason = reason.ifBlank { "Admin support refund" }
                )
                _state.value = _state.value.copy(
                    actionMessage = "Refund ₹${String.format("%.2f", refund.amount)} ${refund.status}."
                )
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message)
            }
        }
    }

    fun createCity(
        name: String,
        stateName: String,
        country: String,
        centerLat: Double,
        centerLng: Double,
        isActive: Boolean
    ) {
        viewModelScope.launch {
            try {
                val created = platformV1Repository.adminCreateCity(
                    CreateCityRequest(
                        name = name.trim(),
                        state = stateName.trim(),
                        country = country.trim().ifBlank { "India" },
                        centerLat = centerLat,
                        centerLng = centerLng,
                        isActive = isActive
                    )
                )
                _state.value = _state.value.copy(actionMessage = "City '${created.name}' added.")
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message ?: "Failed to create city")
            }
        }
    }

    fun toggleCityStatus(cityId: String, isActive: Boolean) {
        viewModelScope.launch {
            try {
                val updated = platformV1Repository.adminToggleCityStatus(cityId, isActive)
                _state.value = _state.value.copy(
                    actionMessage = "${updated.name} is now ${if (updated.isActive) "ACTIVE" else "INACTIVE"}."
                )
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message ?: "Failed to update city status")
            }
        }
    }

    fun updateSupportTicketStatus(ticketId: String, status: String) {
        viewModelScope.launch {
            try {
                platformV1Repository.adminUpdateSupportTicketStatus(ticketId, status)
                _state.value = _state.value.copy(actionMessage = "Ticket updated to $status.")
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message ?: "Failed to update ticket")
            }
        }
    }

    fun refreshAuditLogs(action: String? = null, targetType: String? = null) {
        viewModelScope.launch {
            try {
                val logs = platformV1Repository.adminListAuditLogs(action, targetType)
                _state.value = _state.value.copy(auditLogs = logs)
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = e.message ?: "Failed to load audit logs")
            }
        }
    }

    fun clearActionMessage() {
        _state.value = _state.value.copy(actionMessage = null, errorMessage = null)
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
