package com.example.theoraclesplate.ui.checkout.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.location.LocationProviderHelper
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.BuyerAddressDto
import com.example.theoraclesplate.model.CartItem
import com.example.theoraclesplate.model.CheckoutQuoteDto
import com.example.theoraclesplate.model.CityDto
import com.example.theoraclesplate.model.CreateAddressRequest
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.model.PaymentConfigDto
import com.example.theoraclesplate.model.PlaceOrderRequest
import com.example.theoraclesplate.model.RazorpayOrderResponse
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class CheckoutState(
    val isLoading: Boolean = false,
    val isAddingAddress: Boolean = false,
    val isCapturingLocation: Boolean = false,
    val capturedLat: Double? = null,
    val capturedLng: Double? = null,
    val orderPlaced: Boolean = false,
    val error: String? = null,
    val restaurantName: String = "",
    val addresses: List<BuyerAddressDto> = emptyList(),
    val selectedAddress: BuyerAddressDto? = null,
    val cities: List<CityDto> = emptyList(),
    val addressLine: String = "",
    val paymentMethod: String = "COD",
    val paymentConfig: PaymentConfigDto = PaymentConfigDto(),
    val pendingRazorpayOrder: RazorpayOrderResponse? = null,
    val pendingLocalOrder: Order? = null,
    val note: String = "",
    val cartItems: List<CartItem> = emptyList(),
    val quote: CheckoutQuoteDto? = null,
    val totalAmount: Double = 0.0
)

sealed class CheckoutEvent {
    object PlaceOrder : CheckoutEvent()
    object RefreshQuote : CheckoutEvent()
    object CaptureCurrentLocation : CheckoutEvent()
    object CancelRazorpayCheckout : CheckoutEvent()
    data class VerifyRazorpayPayment(
        val razorpayOrderId: String,
        val razorpayPaymentId: String,
        val razorpaySignature: String
    ) : CheckoutEvent()
    data class RazorpayPaymentFailed(val reason: String) : CheckoutEvent()
    data class SelectAddress(val address: BuyerAddressDto) : CheckoutEvent()
    data class AddressChanged(val address: String) : CheckoutEvent()
    data class NoteChanged(val note: String) : CheckoutEvent()
    data class PaymentMethodChanged(val paymentMethod: String) : CheckoutEvent()
    data class CreateAddress(
        val label: String,
        val addressLine: String,
        val landmark: String?,
        val cityId: String,
        val lat: Double? = null,
        val lng: Double? = null
    ) : CheckoutEvent()
}

@HiltViewModel
class CheckoutViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    private val tokenManager: TokenManager,
    private val locationProviderHelper: LocationProviderHelper
) : ViewModel() {

    private val _state = MutableStateFlow(CheckoutState())
    val state = _state.asStateFlow()

    private val _eventFlow = MutableSharedFlow<UiEvent>()
    val eventFlow = _eventFlow.asSharedFlow()

    private var currentIdempotencyKey: String = UUID.randomUUID().toString()

    init {
        loadCheckoutData()
    }

    fun loadCheckoutData() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val cart = platformV1Repository.getCart()
                val addresses = platformV1Repository.getBuyerAddresses()
                val cities = platformV1Repository.getActiveCities()
                val paymentConfig = runCatching { platformV1Repository.getPaymentConfig() }
                    .getOrDefault(PaymentConfigDto())
                val defaultAddress = addresses.firstOrNull { it.isDefault } ?: addresses.firstOrNull()
                val safeMethod = if (!paymentConfig.onlinePaymentsEnabled && _state.value.paymentMethod == "RAZORPAY") {
                    "COD"
                } else {
                    _state.value.paymentMethod
                }

                _state.value = _state.value.copy(
                    restaurantName = cart.restaurantName.orEmpty(),
                    cartItems = cart.items,
                    addresses = addresses,
                    selectedAddress = defaultAddress,
                    addressLine = defaultAddress?.addressLine ?: _state.value.addressLine,
                    cities = cities,
                    paymentConfig = paymentConfig,
                    paymentMethod = safeMethod,
                    totalAmount = cart.itemSubtotal,
                    isLoading = false
                )

                if (cart.items.isNotEmpty()) {
                    refreshQuoteInternal(defaultAddress?.id)
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load checkout"
                )
            }
        }
    }

    private suspend fun refreshQuoteInternal(addressId: String?) {
        try {
            val quote = platformV1Repository.getCheckoutQuote(addressId)
            _state.value = _state.value.copy(
                quote = quote,
                totalAmount = quote.totalAmount,
                error = null
            )
        } catch (e: Exception) {
            _state.value = _state.value.copy(error = e.message)
        }
    }

    fun onEvent(event: CheckoutEvent) {
        when (event) {
            is CheckoutEvent.RefreshQuote -> {
                viewModelScope.launch { refreshQuoteInternal(_state.value.selectedAddress?.id) }
            }
            is CheckoutEvent.CaptureCurrentLocation -> {
                viewModelScope.launch {
                    _state.value = _state.value.copy(isCapturingLocation = true)
                    val coords = locationProviderHelper.getCurrentLocation()
                    if (coords != null) {
                        _state.value = _state.value.copy(
                            isCapturingLocation = false,
                            capturedLat = coords.first,
                            capturedLng = coords.second
                        )
                        _eventFlow.emit(UiEvent.ShowSnackbar("GPS coordinates captured"))
                    } else {
                        _state.value = _state.value.copy(isCapturingLocation = false)
                        _eventFlow.emit(UiEvent.ShowError("Unable to read GPS location. Check permissions."))
                    }
                }
            }
            is CheckoutEvent.SelectAddress -> {
                _state.value = _state.value.copy(
                    selectedAddress = event.address,
                    addressLine = event.address.addressLine
                )
                viewModelScope.launch { refreshQuoteInternal(event.address.id) }
            }
            is CheckoutEvent.AddressChanged -> {
                _state.value = _state.value.copy(addressLine = event.address, selectedAddress = null)
            }
            is CheckoutEvent.NoteChanged -> {
                _state.value = _state.value.copy(note = event.note)
            }
            is CheckoutEvent.PaymentMethodChanged -> {
                if (event.paymentMethod == "RAZORPAY" && !_state.value.paymentConfig.onlinePaymentsEnabled) {
                    viewModelScope.launch {
                        _eventFlow.emit(UiEvent.ShowError("Online payments unavailable — configure merchant credentials on backend."))
                    }
                } else {
                    _state.value = _state.value.copy(paymentMethod = event.paymentMethod)
                }
            }
            is CheckoutEvent.CreateAddress -> {
                viewModelScope.launch {
                    _state.value = _state.value.copy(isAddingAddress = true, error = null)
                    try {
                        val city = _state.value.cities.firstOrNull { it.id == event.cityId }
                        val resolvedLat = event.lat ?: _state.value.capturedLat ?: city?.centerLat
                        val resolvedLng = event.lng ?: _state.value.capturedLng ?: city?.centerLng
                        val created = platformV1Repository.createBuyerAddress(
                            CreateAddressRequest(
                                cityId = event.cityId,
                                label = event.label.ifBlank { "Home" },
                                addressLine = event.addressLine,
                                landmark = event.landmark?.takeIf { it.isNotBlank() },
                                lat = resolvedLat,
                                lng = resolvedLng,
                                isDefault = true
                            )
                        )
                        val refreshed = platformV1Repository.getBuyerAddresses()
                        _state.value = _state.value.copy(
                            isAddingAddress = false,
                            capturedLat = null,
                            capturedLng = null,
                            addresses = refreshed,
                            selectedAddress = created,
                            addressLine = created.addressLine
                        )
                        refreshQuoteInternal(created.id)
                    } catch (e: Exception) {
                        _state.value = _state.value.copy(isAddingAddress = false)
                        _eventFlow.emit(UiEvent.ShowError(e.message ?: "Failed to save address"))
                    }
                }
            }
            is CheckoutEvent.PlaceOrder -> {
                viewModelScope.launch {
                    val selected = _state.value.selectedAddress
                    val manualLine = _state.value.addressLine.trim()
                    if (selected == null && manualLine.isBlank()) {
                        _eventFlow.emit(UiEvent.ShowError("Please select or add a delivery address"))
                        return@launch
                    }
                    if (_state.value.cartItems.isEmpty()) {
                        _eventFlow.emit(UiEvent.ShowError("Your cart is empty"))
                        return@launch
                    }
                    if (_state.value.paymentMethod == "RAZORPAY" && !_state.value.paymentConfig.onlinePaymentsEnabled) {
                        _eventFlow.emit(UiEvent.ShowError("Online payments unavailable — configure merchant keys on backend."))
                        return@launch
                    }

                    _state.value = _state.value.copy(isLoading = true, error = null)
                    try {
                        val fallbackCityId = selected?.cityId ?: tokenManager.getSelectedCityId()
                        val order = platformV1Repository.placeOrder(
                            idempotencyKey = currentIdempotencyKey,
                            request = PlaceOrderRequest(
                                addressId = selected?.id,
                                addressLine = if (selected == null) manualLine else null,
                                cityId = fallbackCityId,
                                deliveryLat = selected?.lat ?: _state.value.capturedLat,
                                deliveryLng = selected?.lng ?: _state.value.capturedLng,
                                paymentMethod = _state.value.paymentMethod,
                                note = _state.value.note.takeIf { it.isNotBlank() }
                            )
                        )
                        currentIdempotencyKey = UUID.randomUUID().toString()
                        if (_state.value.paymentMethod == "RAZORPAY") {
                            val rzpOrder = platformV1Repository.createRazorpayOrder(order.orderId)
                            _state.value = _state.value.copy(
                                isLoading = false,
                                pendingLocalOrder = order,
                                pendingRazorpayOrder = rzpOrder
                            )
                        } else {
                            _state.value = _state.value.copy(isLoading = false, orderPlaced = true)
                            _eventFlow.emit(UiEvent.OrderPlaced(order))
                        }
                    } catch (e: Exception) {
                        _state.value = _state.value.copy(isLoading = false, error = e.message)
                        _eventFlow.emit(UiEvent.ShowError(e.message ?: "Error placing order"))
                    }
                }
            }
            is CheckoutEvent.VerifyRazorpayPayment -> {
                val localOrder = _state.value.pendingLocalOrder ?: return
                viewModelScope.launch {
                    _state.value = _state.value.copy(isLoading = true, error = null)
                    try {
                        val status = platformV1Repository.verifyRazorpayPayment(
                            orderId = localOrder.orderId,
                            razorpayOrderId = event.razorpayOrderId,
                            razorpayPaymentId = event.razorpayPaymentId,
                            razorpaySignature = event.razorpaySignature
                        )
                        _state.value = _state.value.copy(
                            isLoading = false,
                            pendingRazorpayOrder = null,
                            pendingLocalOrder = null,
                            orderPlaced = true
                        )
                        _eventFlow.emit(UiEvent.OrderPlaced(localOrder.copy(paymentStatus = status.status)))
                    } catch (e: Exception) {
                        _state.value = _state.value.copy(
                            isLoading = false,
                            pendingRazorpayOrder = null,
                            error = e.message ?: "Payment signature verification failed"
                        )
                        _eventFlow.emit(UiEvent.ShowError(e.message ?: "Payment verification failed"))
                    }
                }
            }
            is CheckoutEvent.RazorpayPaymentFailed -> {
                _state.value = _state.value.copy(
                    pendingRazorpayOrder = null,
                    error = event.reason
                )
                viewModelScope.launch {
                    _eventFlow.emit(UiEvent.ShowError(event.reason))
                }
            }
            is CheckoutEvent.CancelRazorpayCheckout -> {
                val localOrder = _state.value.pendingLocalOrder
                _state.value = _state.value.copy(pendingRazorpayOrder = null)
                viewModelScope.launch {
                    if (localOrder != null) {
                        _eventFlow.emit(
                            UiEvent.ShowError("Payment cancelled. Order ${localOrder.orderNumber} remains PENDING payment.")
                        )
                        _eventFlow.emit(UiEvent.OrderPlaced(localOrder))
                    }
                }
            }
        }
    }

    sealed class UiEvent {
        data class ShowSnackbar(val message: String) : UiEvent()
        data class OrderPlaced(val order: Order) : UiEvent()
        data class ShowError(val message: String) : UiEvent()
    }
}
