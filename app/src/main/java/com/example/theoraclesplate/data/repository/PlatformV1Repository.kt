package com.example.theoraclesplate.data.repository

import android.content.Context
import android.net.Uri
import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.model.*
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlatformV1Repository @Inject constructor(
    private val api: OracleApiService
) {
    private val gson = Gson()
    private val _cartFlow = MutableStateFlow(CartDto())
    val cartFlow: StateFlow<CartDto> = _cartFlow.asStateFlow()

    suspend fun getActiveCities(): List<CityDto> = wrapCall { api.getActiveCitiesV1() }

    suspend fun listRestaurants(cityId: String? = null, query: String? = null): List<RestaurantDto> =
        wrapCall { api.listRestaurantsV1(cityId, query) }

    suspend fun getRestaurantDetails(restaurantId: String): RestaurantDetailDto =
        wrapCall { api.getRestaurantDetailsV1(restaurantId) }

    suspend fun searchMenu(cityId: String? = null, query: String? = null, category: String? = null): List<FoodItem> =
        wrapCall { api.searchMenuV1(cityId, query, category) }

    suspend fun getFoodItem(foodItemId: String): FoodItem =
        wrapCall { api.getFoodItemV1(foodItemId) }

    suspend fun getBuyerAddresses(): List<BuyerAddressDto> = wrapCall { api.getBuyerAddressesV1() }

    suspend fun createBuyerAddress(request: CreateAddressRequest): BuyerAddressDto =
        wrapCall { api.createBuyerAddressV1(request) }

    suspend fun deleteBuyerAddress(addressId: String) = wrapCall { api.deleteBuyerAddressV1(addressId) }

    suspend fun getCart(): CartDto = wrapCall { api.getCartV1() }.also { _cartFlow.value = it }

    suspend fun addCartItem(foodItemId: String, quantity: Int = 1, replaceCart: Boolean = false): CartDto {
        val response = api.addCartItemV1(AddCartItemRequest(foodItemId, quantity, replaceCart))
        if (response.isSuccessful) {
            val body = response.body() ?: CartDto()
            _cartFlow.value = body
            return body
        }
        val errorBody = response.errorBody()?.string()
        val parsed = runCatching { gson.fromJson(errorBody, ApiErrorResponse::class.java) }.getOrNull()
        if (response.code() == 409 && parsed?.error == "CART_RESTAURANT_CONFLICT") {
            throw CartConflictException(
                message = parsed.message
                    ?: "Your cart already contains items from another restaurant. Clear your existing cart and add this item?",
                existingRestaurantName = parsed.details?.get("existingRestaurantName") as? String,
                requestedRestaurantName = parsed.details?.get("requestedRestaurantName") as? String
            )
        }
        throw IllegalStateException(parsed?.message ?: "Failed to update cart (HTTP ${response.code()})")
    }

    suspend fun updateCartItem(cartItemId: String, quantity: Int): CartDto =
        wrapCall { api.updateCartItemV1(cartItemId, mapOf("quantity" to quantity)) }.also { _cartFlow.value = it }

    suspend fun removeCartItem(cartItemId: String): CartDto =
        wrapCall { api.removeCartItemV1(cartItemId) }.also { _cartFlow.value = it }

    suspend fun clearCart(): CartDto =
        wrapCall { api.clearCartV1() }.also { _cartFlow.value = it }

    suspend fun getCheckoutQuote(addressId: String?): CheckoutQuoteDto =
        wrapCall { api.getCheckoutQuoteV1(CheckoutQuoteRequest(addressId = addressId)) }

    suspend fun placeOrder(idempotencyKey: String, request: PlaceOrderRequest): Order =
        wrapCall { api.placeOrderV1(idempotencyKey, request) }.also { _cartFlow.value = CartDto() }

    suspend fun getMyOrders(): List<Order> = wrapCall { api.getMyOrdersV1() }

    suspend fun getOrderById(orderId: String): Order = wrapCall { api.getOrderByIdV1(orderId) }

    suspend fun cancelOrder(orderId: String, reason: String? = null): Order =
        wrapCall { api.cancelOrderV1(orderId, if (reason != null) mapOf("reason" to reason) else emptyMap()) }

    suspend fun generateDeliveryOtp(orderId: String): DeliveryOtpDto =
        wrapCall { api.generateDeliveryOtpV1(orderId) }

    // ─── Seller ──────────────────────────────────────────────────────────────
    suspend fun getSellerRestaurants(): List<RestaurantDto> = wrapCall { api.getSellerRestaurantsV1() }

    suspend fun createSellerRestaurant(request: CreateRestaurantRequest): RestaurantDto =
        wrapCall { api.createSellerRestaurantV1(request) }

    suspend fun toggleRestaurantOnline(restaurantId: String, isOnline: Boolean): RestaurantDto =
        wrapCall { api.toggleRestaurantOnlineV1(restaurantId, mapOf("isOnline" to isOnline)) }

    suspend fun getSellerRestaurantMenu(restaurantId: String): RestaurantDetailDto =
        wrapCall { api.getSellerRestaurantMenuV1(restaurantId) }

    suspend fun uploadMenuImage(context: Context, imageUri: Uri): String = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Unable to read selected image")
        val mimeType = context.contentResolver.getType(imageUri) ?: "image/jpeg"
        val ext = when {
            mimeType.contains("png", ignoreCase = true) -> "png"
            mimeType.contains("webp", ignoreCase = true) -> "webp"
            else -> "jpg"
        }
        val body = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
        val part = MultipartBody.Part.createFormData("file", "dish_${System.currentTimeMillis()}.$ext", body)
        val response = wrapCall { api.uploadSellerMenuImageV1(part) }
        response.imageUrl
    }

    suspend fun addSellerMenuItem(restaurantId: String, request: UpsertFoodItemRequest): FoodItem =
        wrapCall { api.addSellerMenuItemV1(restaurantId, request) }

    suspend fun updateSellerMenuItem(foodItemId: String, request: UpsertFoodItemRequest): FoodItem =
        wrapCall { api.updateSellerMenuItemV1(foodItemId, request) }

    suspend fun setMenuItemAvailability(foodItemId: String, isAvailable: Boolean): FoodItem =
        wrapCall { api.setMenuItemAvailabilityV1(foodItemId, mapOf("isAvailable" to isAvailable)) }

    suspend fun deleteSellerMenuItem(foodItemId: String) = wrapCall { api.deleteSellerMenuItemV1(foodItemId) }

    suspend fun getSellerOrders(restaurantId: String? = null, status: String? = null): List<Order> =
        wrapCall { api.getSellerOrdersV1(restaurantId, status) }

    suspend fun sellerAcceptOrder(orderId: String, prepMinutes: Int = 20): Order =
        wrapCall { api.sellerAcceptOrderV1(orderId, OrderTransitionRequest(estimatedPrepMinutes = prepMinutes)) }

    suspend fun sellerRejectOrder(orderId: String, reason: String): Order =
        wrapCall { api.sellerRejectOrderV1(orderId, OrderTransitionRequest(reason = reason)) }

    suspend fun sellerMarkPreparing(orderId: String): Order =
        wrapCall { api.sellerMarkPreparingV1(orderId) }

    suspend fun sellerMarkReady(orderId: String): Order =
        wrapCall { api.sellerMarkReadyV1(orderId) }

    // ─── Delivery ────────────────────────────────────────────────────────────
    suspend fun getDeliveryProfile(): DeliveryProfileDto = wrapCall { api.getDeliveryProfileV1() }

    suspend fun updateDeliveryStatus(isOnline: Boolean, lat: Double? = null, lng: Double? = null, cityId: String? = null): DeliveryProfileDto =
        wrapCall { api.updateDeliveryStatusV1(DeliveryStatusUpdateRequest(isOnline, lat, lng, cityId)) }

    suspend fun getDeliveryOffers(): List<DeliveryAssignmentDto> = wrapCall { api.getDeliveryOffersV1() }

    suspend fun getActiveAssignments(): List<DeliveryAssignmentDto> = wrapCall { api.getActiveAssignmentsV1() }

    suspend fun getAssignmentHistory(): List<DeliveryAssignmentDto> = wrapCall { api.getAssignmentHistoryV1() }

    suspend fun acceptAssignment(assignmentId: String): DeliveryAssignmentDto =
        wrapCall { api.acceptAssignmentV1(assignmentId) }

    suspend fun rejectAssignment(assignmentId: String) = wrapCall { api.rejectAssignmentV1(assignmentId) }

    suspend fun confirmPickup(orderId: String): Order = wrapCall { api.confirmPickupV1(orderId) }

    suspend fun completeDelivery(orderId: String, otp: String, codCollectedAmount: Double?): Order =
        wrapCall {
            api.completeDeliveryV1(
                orderId,
                DeliveryCompleteRequest(otp = otp.trim(), codCollectedAmount = codCollectedAmount)
            )
        }

    suspend fun getDeliveryEarnings(): DeliveryEarningsDto = wrapCall { api.getDeliveryEarningsV1() }

    // ─── Admin ───────────────────────────────────────────────────────────────
    suspend fun adminListUsers(role: String? = null, status: String? = null): List<User> =
        wrapCall { api.adminListUsersV1(role, status) }

    suspend fun adminApproveRole(userId: String, role: String): User =
        wrapCall { api.adminApproveRoleV1(userId, role) }

    suspend fun adminRejectRole(userId: String, role: String): User =
        wrapCall { api.adminRejectRoleV1(userId, role) }

    suspend fun adminListRestaurants(status: String? = null, cityId: String? = null): List<RestaurantDto> =
        wrapCall { api.adminListRestaurantsV1(status, cityId) }

    suspend fun adminApproveRestaurant(restaurantId: String): RestaurantDto =
        wrapCall { api.adminApproveRestaurantV1(restaurantId) }

    suspend fun adminRejectRestaurant(restaurantId: String, reason: String = "Rejected by admin"): RestaurantDto =
        wrapCall { api.adminRejectRestaurantV1(restaurantId, mapOf("reason" to reason)) }

    suspend fun adminListDeliveryPartners(status: String? = null, cityId: String? = null): List<DeliveryProfileDto> =
        wrapCall { api.adminListDeliveryPartnersV1(status, cityId) }

    suspend fun adminApproveDeliveryPartner(userId: String): DeliveryProfileDto =
        wrapCall { api.adminApproveDeliveryPartnerV1(userId) }

    suspend fun adminListOrders(status: String? = null, cityId: String? = null): List<Order> =
        wrapCall { api.adminListOrdersV1(status, cityId) }

    suspend fun adminAssignDriver(orderId: String, deliveryPartnerId: String, reason: String? = null): Order =
        wrapCall { api.adminAssignDriverV1(orderId, AssignDriverRequest(deliveryPartnerId, reason)) }

    suspend fun adminCancelOrder(orderId: String, reason: String? = null): Order =
        wrapCall { api.adminCancelOrderV1(orderId, if (reason != null) mapOf("reason" to reason) else emptyMap()) }

    // ─── Tracking & Notifications ────────────────────────────────────────────
    suspend fun updateDriverLocation(lat: Double, lng: Double, heading: Double? = null, speedKmh: Double? = null): DriverLocationResponse =
        wrapCall { api.updateDriverLocationV1(DriverLocationUpdateRequest(lat, lng, heading, speedKmh)) }

    suspend fun getOrderTracking(orderId: String): OrderTrackingDto =
        wrapCall { api.getOrderTrackingV1(orderId) }

    suspend fun registerFcmToken(token: String, appFlavor: String): Map<String, Any> =
        wrapCall { api.registerFcmTokenV1(RegisterFcmTokenRequest(token, appFlavor)) }

    suspend fun unregisterFcmToken(token: String? = null): Map<String, Any> =
        wrapCall { api.unregisterFcmTokenV1(token) }

    suspend fun getNotifications(): NotificationListResponse =
        wrapCall { api.getNotificationsV1() }

    suspend fun markNotificationRead(notificationId: String): NotificationDto =
        wrapCall { api.markNotificationReadV1(notificationId) }

    suspend fun markAllNotificationsRead(): Map<String, Any> =
        wrapCall { api.markAllNotificationsReadV1() }

    // ─── Payments & Finance ──────────────────────────────────────────────────
    suspend fun getPaymentConfig(): PaymentConfigDto =
        wrapCall { api.getPaymentConfigV1() }

    suspend fun createRazorpayOrder(orderId: String): RazorpayOrderResponse =
        wrapCall { api.createRazorpayOrderV1(CreateRazorpayOrderRequest(orderId)) }

    suspend fun verifyRazorpayPayment(
        orderId: String,
        razorpayOrderId: String,
        razorpayPaymentId: String,
        razorpaySignature: String
    ): PaymentStatusDto = wrapCall {
        api.verifyRazorpayPaymentV1(
            VerifyRazorpayPaymentRequest(
                orderId = orderId,
                razorpayOrderId = razorpayOrderId,
                razorpayPaymentId = razorpayPaymentId,
                razorpaySignature = razorpaySignature
            )
        )
    }

    suspend fun getOrderPaymentStatus(orderId: String): PaymentStatusDto =
        wrapCall { api.getOrderPaymentStatusV1(orderId) }

    suspend fun initiateRefund(orderId: String, amount: Double? = null, reason: String): RefundDto =
        wrapCall { api.initiateRefundV1(RefundRequest(orderId, amount, reason)) }

    suspend fun getSellerFinanceSummary(restaurantId: String? = null): FinanceSummaryDto =
        wrapCall { api.getSellerFinanceSummaryV1(restaurantId) }

    suspend fun getSellerSettlements(): List<SellerSettlementDto> =
        wrapCall { api.getSellerSettlementsV1() }

    suspend fun getSellerFinanceLedger(): List<FinancialLedgerEntryDto> =
        wrapCall { api.getSellerFinanceLedgerV1() }

    suspend fun getDeliveryPayouts(): List<DeliveryPayoutDto> =
        wrapCall { api.getDeliveryPayoutsV1() }

    suspend fun getDeliveryFinanceLedger(): List<FinancialLedgerEntryDto> =
        wrapCall { api.getDeliveryFinanceLedgerV1() }

    suspend fun adminGetFinanceSummary(): FinanceSummaryDto =
        wrapCall { api.adminGetFinanceSummaryV1() }

    suspend fun adminGetFinanceLedger(): List<FinancialLedgerEntryDto> =
        wrapCall { api.adminGetFinanceLedgerV1() }

    suspend fun adminListSettlements(): List<SellerSettlementDto> =
        wrapCall { api.adminListSettlementsV1() }

    suspend fun adminGenerateSettlements(note: String? = null): List<SellerSettlementDto> =
        wrapCall { api.adminGenerateSettlementsV1(SettlementRunRequest(note)) }

    suspend fun adminMarkSettlementSettled(settlementId: String, gatewayReferenceId: String? = null): SellerSettlementDto =
        wrapCall { api.adminMarkSettlementSettledV1(settlementId, SettleActionRequest(gatewayReferenceId)) }

    suspend fun adminListPayouts(): List<DeliveryPayoutDto> =
        wrapCall { api.adminListPayoutsV1() }

    suspend fun adminGeneratePayouts(note: String? = null): List<DeliveryPayoutDto> =
        wrapCall { api.adminGeneratePayoutsV1(SettlementRunRequest(note)) }

    suspend fun adminMarkPayoutPaid(payoutId: String, gatewayReferenceId: String? = null): DeliveryPayoutDto =
        wrapCall { api.adminMarkPayoutPaidV1(payoutId, SettleActionRequest(gatewayReferenceId)) }

    // ─── Phase 6: Admin Cities, Audit Logs, Support & Reviews ───────────────
    suspend fun adminListCities(): List<CityDto> =
        wrapCall { api.adminListCitiesV1() }

    suspend fun adminCreateCity(request: CreateCityRequest): CityDto =
        wrapCall { api.adminCreateCityV1(request) }

    suspend fun adminToggleCityStatus(cityId: String, isActive: Boolean): CityDto =
        wrapCall { api.adminToggleCityStatusV1(cityId, CityStatusUpdateRequest(isActive)) }

    suspend fun adminListAuditLogs(action: String? = null, targetType: String? = null): List<AuditLogDto> =
        wrapCall { api.adminListAuditLogsV1(action, targetType) }

    suspend fun createSupportTicket(
        category: String,
        orderId: String? = null,
        subject: String,
        description: String
    ): SupportTicketDto = wrapCall {
        api.createSupportTicketV1(
            CreateSupportTicketRequest(
                category = category,
                orderId = orderId?.takeIf { it.isNotBlank() },
                subject = subject.trim(),
                description = description.trim()
            )
        )
    }

    suspend fun getMySupportTickets(): List<SupportTicketDto> =
        wrapCall { api.getMySupportTicketsV1() }

    suspend fun adminListSupportTickets(status: String? = null): List<SupportTicketDto> =
        wrapCall { api.adminListSupportTicketsV1(status) }

    suspend fun adminUpdateSupportTicketStatus(
        ticketId: String,
        status: String,
        assignedAdminId: String? = null
    ): SupportTicketDto = wrapCall {
        api.adminUpdateSupportTicketStatusV1(
            ticketId,
            UpdateSupportTicketStatusRequest(status = status, assignedAdminId = assignedAdminId)
        )
    }

    suspend fun submitOrderReview(
        orderId: String,
        rating: Float,
        comment: String,
        foodItemId: String? = null
    ): OrderReviewDto = wrapCall {
        api.submitOrderReviewV1(
            orderId,
            CreateOrderReviewRequest(rating = rating, comment = comment.trim(), foodItemId = foodItemId)
        )
    }

    suspend fun getRestaurantReviews(restaurantId: String): RestaurantReviewsSummaryDto =
        wrapCall { api.getRestaurantReviewsV1(restaurantId) }

    suspend fun getOrderReview(orderId: String): OrderReviewDto? {
        val response = api.getOrderReviewV1(orderId)
        if (response.code() == 404) return null
        if (!response.isSuccessful) {
            throw IllegalStateException("Failed to fetch review (${response.code()})")
        }
        return response.body()
    }

    // ─── Auth Lifecycle & Account Management ─────────────────────────────────
    suspend fun forgotPassword(email: String): String {
        val res = wrapCall { api.forgotPasswordV1(mapOf("email" to email.trim())) }
        return res["message"] ?: "If an account exists for that email, reset instructions have been sent."
    }

    suspend fun resetPassword(token: String, newPassword: String): String {
        val res = wrapCall {
            api.resetPasswordV1(
                mapOf(
                    "token" to token.trim(),
                    "newPassword" to newPassword
                )
            )
        }
        return res["message"] ?: "Password reset successful. Please log in."
    }

    suspend fun resendEmailVerification(): String {
        val res = wrapCall { api.resendVerificationV1() }
        return res["message"] ?: "Verification email sent."
    }

    suspend fun deleteAccount(password: String, reason: String? = null): String {
        val payload = buildMap {
            put("password", password)
            if (!reason.isNullOrBlank()) {
                put("reason", reason.trim())
            }
        }
        val res = wrapCall { api.deleteAccountV1(payload) }
        return res["message"] ?: "Your account has been permanently deleted."
    }

    private suspend inline fun <T> wrapCall(block: suspend () -> T): T {
        return try {
            block()
        } catch (e: HttpException) {
            val raw = e.response()?.errorBody()?.string()
            val parsed = runCatching { gson.fromJson(raw, ApiErrorResponse::class.java) }.getOrNull()
            throw IllegalStateException(parsed?.message ?: e.message ?: "Request failed (${e.code()})", e)
        }
    }
}
