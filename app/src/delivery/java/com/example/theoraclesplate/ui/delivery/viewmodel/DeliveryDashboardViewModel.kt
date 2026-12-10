package com.example.theoraclesplate.ui.delivery.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.location.LocationProviderHelper
import com.example.theoraclesplate.data.realtime.RealtimeEventClient
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.CityDto
import com.example.theoraclesplate.model.DeliveryAssignmentDto
import com.example.theoraclesplate.model.DeliveryEarningsDto
import com.example.theoraclesplate.model.DeliveryPayoutDto
import com.example.theoraclesplate.model.DeliveryProfileDto
import com.example.theoraclesplate.model.FinancialLedgerEntryDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeliveryDashboardState(
    val profile: DeliveryProfileDto? = null,
    val deliveryBoyId: String = "",
    val deliveryBoyName: String = "",
    val deliveryBoyEmail: String = "",
    val kycStatus: String = "PENDING",
    val isOnline: Boolean = false,
    val isGpsStreaming: Boolean = false,
    val todayDeliveriesCount: Int = 0,
    val todayEarnings: Double = 0.0,
    val pendingOrdersCount: Int = 0,
    val inProgressOrdersCount: Int = 0,
    val offers: List<DeliveryAssignmentDto> = emptyList(),
    val activeAssignments: List<DeliveryAssignmentDto> = emptyList(),
    val completedAssignments: List<DeliveryAssignmentDto> = emptyList(),
    val earnings: DeliveryEarningsDto = DeliveryEarningsDto(),
    val payouts: List<DeliveryPayoutDto> = emptyList(),
    val ledgerEntries: List<FinancialLedgerEntryDto> = emptyList(),
    val totalEarnings: Double = 0.0,
    val pendingPayout: Double = 0.0,
    val cashCollectedToday: Double = 0.0,
    val rating: Float = 5.0f,
    val totalDeliveries: Int = 0,
    val vehicleDetails: String = "Not configured",
    val licenseNumber: String = "Not submitted",
    val availableCities: List<CityDto> = emptyList(),
    val isUpdatingCity: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class DeliveryDashboardViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    private val tokenManager: TokenManager,
    private val realtimeEventClient: RealtimeEventClient,
    private val locationProviderHelper: LocationProviderHelper
) : ViewModel() {

    private val _state = MutableStateFlow(
        DeliveryDashboardState(
            deliveryBoyName = tokenManager.getUserName() ?: "Delivery Partner",
            deliveryBoyEmail = tokenManager.getUserEmail().orEmpty(),
            deliveryBoyId = tokenManager.getUserId().orEmpty()
        )
    )
    val state: StateFlow<DeliveryDashboardState> = _state.asStateFlow()

    private var locationTrackingJob: Job? = null

    init {
        loadDashboardData()
        if (tokenManager.isLoggedIn()) {
            realtimeEventClient.ensureConnected()
        }
        viewModelScope.launch {
            realtimeEventClient.events.collect { event ->
                if (event.eventType in setOf(
                        "DELIVERY_OFFERED",
                        "ORDER_READY_FOR_PICKUP",
                        "DELIVERY_ACCEPTED",
                        "ORDER_PICKED_UP",
                        "ORDER_DELIVERED",
                        "DISPATCH_ALERT",
                        "ORDER_CANCELLED"
                    )
                ) {
                    loadDashboardData()
                }
            }
        }
    }

    fun loadDashboardData() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)
            try {
                var profile: DeliveryProfileDto
                var offers: List<DeliveryAssignmentDto>
                var active: List<DeliveryAssignmentDto>
                var history: List<DeliveryAssignmentDto>
                var earnings: DeliveryEarningsDto
                var payouts: List<DeliveryPayoutDto>
                var ledger: List<FinancialLedgerEntryDto>
                var cities: List<CityDto>

                coroutineScope {
                    val profileDeferred = async { platformV1Repository.getDeliveryProfile() }
                    val offersDeferred = async { platformV1Repository.getDeliveryOffers() }
                    val activeDeferred = async { platformV1Repository.getActiveAssignments() }
                    val historyDeferred = async { platformV1Repository.getAssignmentHistory() }
                    val earningsDeferred = async { platformV1Repository.getDeliveryEarnings() }
                    val payoutsDeferred = async { runCatching { platformV1Repository.getDeliveryPayouts() }.getOrDefault(emptyList()) }
                    val ledgerDeferred = async { runCatching { platformV1Repository.getDeliveryFinanceLedger() }.getOrDefault(emptyList()) }
                    val citiesDeferred = async { runCatching { platformV1Repository.getActiveCities() }.getOrDefault(emptyList()) }

                    profile = profileDeferred.await()
                    offers = offersDeferred.await()
                    active = activeDeferred.await()
                    history = historyDeferred.await()
                    earnings = earningsDeferred.await()
                    payouts = payoutsDeferred.await()
                    ledger = ledgerDeferred.await()
                    cities = citiesDeferred.await()
                }

                val vehicleText = listOfNotNull(
                    profile.vehicleType?.takeIf { it.isNotBlank() },
                    profile.vehicleNumber?.takeIf { it.isNotBlank() }
                ).joinToString(" • ").ifBlank { "Vehicle not registered" }

                _state.value = _state.value.copy(
                    profile = profile,
                    deliveryBoyId = profile.partnerCode?.takeIf { it.isNotBlank() } ?: profile.userId,
                    deliveryBoyName = profile.name.ifBlank { tokenManager.getUserName() ?: "Delivery Partner" },
                    deliveryBoyEmail = profile.email.ifBlank { tokenManager.getUserEmail().orEmpty() },
                    kycStatus = profile.kycStatus,
                    isOnline = profile.isOnline,
                    offers = offers,
                    activeAssignments = active,
                    completedAssignments = history,
                    earnings = earnings,
                    payouts = payouts,
                    ledgerEntries = ledger,
                    availableCities = cities,
                    todayDeliveriesCount = earnings.completedDeliveries,
                    todayEarnings = earnings.grossEarnings,
                    totalEarnings = earnings.grossEarnings,
                    pendingPayout = earnings.pendingPayout,
                    cashCollectedToday = earnings.codCashCollected,
                    pendingOrdersCount = offers.size,
                    inProgressOrdersCount = active.size,
                    rating = profile.rating,
                    totalDeliveries = profile.totalDeliveries,
                    vehicleDetails = vehicleText,
                    licenseNumber = profile.licenseNumber?.takeIf { it.isNotBlank() } ?: "Not submitted",
                    isLoading = false
                )
                if (profile.isOnline) {
                    startLiveLocationTracking()
                } else {
                    stopLiveLocationTracking()
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Failed to load delivery dashboard"
                )
            }
        }
    }

    fun hasLocationPermission(): Boolean = locationProviderHelper.hasLocationPermission()

    fun isLocationServicesEnabled(): Boolean = locationProviderHelper.isLocationServicesEnabled()

    fun startLiveLocationTracking() {
        if (!_state.value.isOnline && _state.value.activeAssignments.isEmpty()) return
        if (!locationProviderHelper.hasLocationPermission()) return
        if (locationTrackingJob?.isActive == true) return

        _state.value = _state.value.copy(isGpsStreaming = true)
        locationTrackingJob = viewModelScope.launch {
            locationProviderHelper.locationUpdatesFlow(intervalMs = 8000L)
                .catch {
                    _state.value = _state.value.copy(isGpsStreaming = false)
                }
                .collect { (lat, lng) ->
                    if (!_state.value.isOnline) {
                        stopLiveLocationTracking()
                        return@collect
                    }
                    _state.value = _state.value.copy(
                        profile = _state.value.profile?.copy(currentLat = lat, currentLng = lng),
                        isGpsStreaming = true
                    )
                    runCatching {
                        platformV1Repository.updateDriverLocation(lat, lng)
                    }
                }
        }
    }

    fun stopLiveLocationTracking() {
        locationTrackingJob?.cancel()
        locationTrackingJob = null
        _state.value = _state.value.copy(isGpsStreaming = false)
    }

    fun toggleOnlineStatus() {
        val current = _state.value.profile
        val targetOnline = !_state.value.isOnline
        viewModelScope.launch {
            _state.value = _state.value.copy(errorMessage = null)
            try {
                val gps = if (targetOnline && locationProviderHelper.hasLocationPermission()) {
                    locationProviderHelper.getCurrentLocation()
                } else {
                    null
                }
                val updated = platformV1Repository.updateDeliveryStatus(
                    isOnline = targetOnline,
                    lat = gps?.first ?: current?.currentLat,
                    lng = gps?.second ?: current?.currentLng,
                    cityId = current?.cityId
                )
                _state.value = _state.value.copy(
                    profile = updated,
                    isOnline = updated.isOnline
                )
                if (updated.isOnline) {
                    startLiveLocationTracking()
                } else {
                    stopLiveLocationTracking()
                }
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    errorMessage = e.message ?: "Unable to update online status"
                )
            }
        }
    }

    fun updateServiceCity(cityId: String) {
        val current = _state.value.profile
        viewModelScope.launch {
            _state.value = _state.value.copy(isUpdatingCity = true, errorMessage = null)
            try {
                val updated = platformV1Repository.updateDeliveryStatus(
                    isOnline = _state.value.isOnline,
                    lat = current?.currentLat,
                    lng = current?.currentLng,
                    cityId = cityId
                )
                _state.value = _state.value.copy(
                    profile = updated,
                    isUpdatingCity = false
                )
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isUpdatingCity = false,
                    errorMessage = e.message ?: "Unable to update service city"
                )
            }
        }
    }

    fun acceptOffer(assignmentId: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(errorMessage = null)
            try {
                platformV1Repository.acceptAssignment(assignmentId)
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    errorMessage = e.message ?: "Unable to accept assignment"
                )
            }
        }
    }

    fun rejectOffer(assignmentId: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(errorMessage = null)
            try {
                platformV1Repository.rejectAssignment(assignmentId)
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    errorMessage = e.message ?: "Unable to reject assignment"
                )
            }
        }
    }

    fun confirmPickup(orderId: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(errorMessage = null)
            try {
                platformV1Repository.confirmPickup(orderId)
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    errorMessage = e.message ?: "Unable to confirm pickup"
                )
            }
        }
    }

    fun completeDelivery(orderId: String, otp: String, codCollectedAmount: Double?) {
        val normalizedOtp = otp.trim()
        if (!normalizedOtp.matches(Regex("^\\d{6}$"))) {
            _state.value = _state.value.copy(
                errorMessage = "Enter the 6-digit delivery OTP provided by the customer"
            )
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(errorMessage = null)
            try {
                platformV1Repository.completeDelivery(orderId, normalizedOtp, codCollectedAmount)
                loadDashboardData()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    errorMessage = e.message ?: "Unable to complete delivery"
                )
            }
        }
    }

    override fun onCleared() {
        stopLiveLocationTracking()
        super.onCleared()
    }
}
