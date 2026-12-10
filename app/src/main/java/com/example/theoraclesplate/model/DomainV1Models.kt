package com.example.theoraclesplate.model

data class ApiErrorResponse(
    val timestamp: String? = null,
    val status: Int = 0,
    val error: String? = null,
    val message: String? = null,
    val path: String? = null,
    val details: Map<String, Any?>? = null
)

class CartConflictException(
    override val message: String,
    val existingRestaurantName: String? = null,
    val requestedRestaurantName: String? = null
) : Exception(message)

data class CityDto(
    val id: String = "",
    val name: String = "",
    val state: String = "",
    val country: String = "India",
    val centerLat: Double = 0.0,
    val centerLng: Double = 0.0,
    val isActive: Boolean = true
)

data class RestaurantDto(
    val id: String = "",
    val ownerUserId: String = "",
    val cityId: String = "",
    val cityName: String = "",
    val name: String = "",
    val description: String? = null,
    val address: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val phone: String? = null,
    val openingTime: String = "09:00",
    val closingTime: String = "23:00",
    val approvalStatus: String = "PENDING",
    val isOnline: Boolean = false,
    val commissionRate: Double = 15.0,
    val documentUrl: String? = null,
    val createdAt: String? = null
)

data class CreateRestaurantRequest(
    val name: String,
    val description: String? = null,
    val cityId: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val phone: String? = null,
    val openingTime: String = "09:00",
    val closingTime: String = "23:00"
)

data class MenuCategoryDto(
    val id: String = "",
    val restaurantId: String = "",
    val name: String = "",
    val displayOrder: Int = 0,
    val isActive: Boolean = true
)

data class RestaurantDetailDto(
    val restaurant: RestaurantDto = RestaurantDto(),
    val categories: List<MenuCategoryDto> = emptyList(),
    val items: List<FoodItem> = emptyList()
)

data class UpsertFoodItemRequest(
    val name: String,
    val description: String = "",
    val price: Double,
    val imageUrl: String = "",
    val categoryId: String? = null,
    val category: String = "General",
    val isVeg: Boolean = true,
    val isAvailable: Boolean = true
)

data class BuyerAddressDto(
    val id: String = "",
    val cityId: String? = null,
    val cityName: String = "",
    val label: String = "",
    val addressLine: String = "",
    val landmark: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
    val isDefault: Boolean = false
)

data class CreateAddressRequest(
    val cityId: String? = null,
    val label: String,
    val addressLine: String,
    val landmark: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
    val isDefault: Boolean = false
)

data class CartDto(
    val cartId: String? = null,
    val restaurantId: String? = null,
    val restaurantName: String? = null,
    val items: List<CartItem> = emptyList(),
    val totalQuantity: Int = 0,
    val itemSubtotal: Double = 0.0
)

data class AddCartItemRequest(
    val foodItemId: String,
    val quantity: Int = 1,
    val replaceCart: Boolean = false
)

data class CheckoutQuoteRequest(
    val addressId: String? = null,
    val deliveryLat: Double? = null,
    val deliveryLng: Double? = null
)

data class CheckoutQuoteDto(
    val restaurantId: String = "",
    val restaurantName: String = "",
    val itemCount: Int = 0,
    val itemSubtotal: Double = 0.0,
    val taxAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val distanceKm: Double = 0.0
)

data class PlaceOrderRequest(
    val addressId: String? = null,
    val addressLine: String? = null,
    val cityId: String? = null,
    val deliveryLat: Double? = null,
    val deliveryLng: Double? = null,
    val paymentMethod: String = "COD",
    val note: String? = null
)

data class OrderStatusHistoryDto(
    val id: String = "",
    val fromStatus: String? = null,
    val toStatus: String = "",
    val actorUserId: String? = null,
    val actorRole: String? = null,
    val note: String? = null,
    val createdAt: String? = null
)

data class OrderTransitionRequest(
    val estimatedPrepMinutes: Int? = null,
    val reason: String? = null
)

data class DeliveryProfileDto(
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String? = null,
    val partnerCode: String? = null,
    val cityId: String? = null,
    val cityName: String = "",
    val vehicleType: String? = null,
    val vehicleNumber: String? = null,
    val licenseNumber: String? = null,
    val kycStatus: String = "PENDING",
    val isOnline: Boolean = false,
    val currentLat: Double? = null,
    val currentLng: Double? = null,
    val rating: Float = 5.0f,
    val totalDeliveries: Int = 0
)

data class DeliveryAssignmentDto(
    val id: String = "",
    val orderId: String = "",
    val orderNumber: String? = null,
    val restaurantId: String? = null,
    val restaurantName: String = "",
    val restaurantAddress: String = "",
    val pickupLat: Double? = null,
    val pickupLng: Double? = null,
    val deliveryAddress: String = "",
    val deliveryLat: Double? = null,
    val deliveryLng: Double? = null,
    val buyerName: String = "",
    val paymentMethod: String = "COD",
    val orderTotal: Double = 0.0,
    val orderStatus: String = "",
    val deliveryPartnerId: String = "",
    val attemptNumber: Int = 1,
    val distanceKm: Double? = null,
    val searchRadiusKm: Int? = null,
    val status: String = "",
    val offeredAt: String? = null,
    val expiresAt: String? = null,
    val estimatedPayout: Double = 35.0,
    val items: List<OrderItem> = emptyList()
)

data class DeliveryEarningsDto(
    val completedDeliveries: Int = 0,
    val grossEarnings: Double = 0.0,
    val codCashCollected: Double = 0.0,
    val pendingPayout: Double = 0.0
)

data class DeliveryStatusUpdateRequest(
    val isOnline: Boolean,
    val lat: Double? = null,
    val lng: Double? = null,
    val cityId: String? = null
)

data class DeliveryCompleteRequest(
    val otp: String? = null,
    val codCollectedAmount: Double? = null
)

data class DeliveryOtpDto(
    val orderId: String = "",
    val orderNumber: String = "",
    val deliveryOtp: String = ""
)

data class AssignDriverRequest(
    val deliveryPartnerId: String,
    val reason: String? = null
)

data class DriverLocationUpdateRequest(
    val lat: Double,
    val lng: Double,
    val heading: Double? = null,
    val speedKmh: Double? = null
)

data class DriverLocationResponse(
    val driverUserId: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val updatedAt: String? = null,
    val activeOrderIds: List<String> = emptyList()
)

data class OrderTrackingDto(
    val orderId: String = "",
    val orderNumber: String = "",
    val status: String = "",
    val restaurantName: String = "",
    val pickupLat: Double? = null,
    val pickupLng: Double? = null,
    val deliveryLat: Double? = null,
    val deliveryLng: Double? = null,
    val deliveryPersonId: String? = null,
    val deliveryPersonName: String? = null,
    val deliveryPersonPhone: String? = null,
    val driverLat: Double? = null,
    val driverLng: Double? = null,
    val driverLocationUpdatedAt: String? = null,
    val dispatchAlert: Boolean = false
)

data class NotificationDto(
    val id: String = "",
    val eventType: String = "",
    val title: String = "",
    val body: String = "",
    val dataJson: String? = null,
    val isRead: Boolean = false,
    val createdAt: String? = null
)

data class NotificationListResponse(
    val notifications: List<NotificationDto> = emptyList(),
    val unreadCount: Long = 0L
)

data class RegisterFcmTokenRequest(
    val token: String,
    val appFlavor: String? = null
)

// ─── Payments & Finance v1 ──────────────────────────────────────────────────
data class PaymentConfigDto(
    val onlinePaymentsEnabled: Boolean = false,
    val keyId: String? = null,
    val currency: String = "INR",
    val routeEnabled: Boolean = false,
    val razorpayXEnabled: Boolean = false,
    val mode: String = "UNCONFIGURED"
)

data class CreateRazorpayOrderRequest(
    val orderId: String
)

data class RazorpayOrderResponse(
    val paymentId: String = "",
    val orderId: String = "",
    val gatewayOrderId: String = "",
    val amount: Double = 0.0,
    val amountPaise: Long = 0L,
    val currency: String = "INR",
    val keyId: String? = null,
    val status: String = ""
)

data class VerifyRazorpayPaymentRequest(
    val orderId: String,
    val razorpayOrderId: String,
    val razorpayPaymentId: String,
    val razorpaySignature: String
)

data class RefundDto(
    val id: String = "",
    val paymentId: String = "",
    val orderId: String = "",
    val gatewayRefundId: String? = null,
    val amount: Double = 0.0,
    val reason: String? = null,
    val status: String = "",
    val createdAt: String? = null
)

data class PaymentStatusDto(
    val id: String = "",
    val orderId: String = "",
    val provider: String = "",
    val gatewayOrderId: String? = null,
    val gatewayPaymentId: String? = null,
    val amount: Double = 0.0,
    val currency: String = "INR",
    val status: String = "",
    val codCollectedAt: String? = null,
    val createdAt: String? = null,
    val refunds: List<RefundDto> = emptyList()
)

data class RefundRequest(
    val orderId: String,
    val amount: Double? = null,
    val reason: String = "Customer support refund"
)

data class FinanceSummaryDto(
    val grossRevenue: Double = 0.0,
    val platformCommission: Double = 0.0,
    val sellerNetEarned: Double = 0.0,
    val sellerSettled: Double = 0.0,
    val sellerPendingSettlement: Double = 0.0,
    val deliveryGrossEarned: Double = 0.0,
    val codCollected: Double = 0.0,
    val deliveryPaidOut: Double = 0.0,
    val deliveryPendingPayout: Double = 0.0,
    val totalRefunds: Double = 0.0,
    val deliveredOrdersCount: Long = 0L,
    val razorpayConfigured: Boolean = false,
    val routeEnabled: Boolean = false,
    val razorpayXEnabled: Boolean = false
)

data class FinancialLedgerEntryDto(
    val id: String = "",
    val orderId: String? = null,
    val restaurantId: String? = null,
    val deliveryUserId: String? = null,
    val entryType: String = "",
    val amount: Double = 0.0,
    val currency: String = "INR",
    val description: String? = null,
    val createdAt: String? = null
)

data class SellerSettlementDto(
    val id: String = "",
    val restaurantId: String = "",
    val restaurantName: String = "",
    val sellerUserId: String = "",
    val periodStart: String? = null,
    val periodEnd: String? = null,
    val grossAmount: Double = 0.0,
    val commissionAmount: Double = 0.0,
    val netAmount: Double = 0.0,
    val status: String = "PENDING",
    val gatewayTransferId: String? = null,
    val settledAt: String? = null,
    val createdAt: String? = null
)

data class DeliveryPayoutDto(
    val id: String = "",
    val deliveryUserId: String = "",
    val partnerName: String = "",
    val periodStart: String? = null,
    val periodEnd: String? = null,
    val grossEarnings: Double = 0.0,
    val codDeductions: Double = 0.0,
    val netPayout: Double = 0.0,
    val status: String = "PENDING",
    val gatewayPayoutId: String? = null,
    val paidAt: String? = null,
    val createdAt: String? = null
)

data class SettlementRunRequest(
    val note: String? = null
)

data class SettleActionRequest(
    val gatewayReferenceId: String? = null
)

data class CreateCityRequest(
    val name: String,
    val state: String,
    val country: String = "India",
    val centerLat: Double,
    val centerLng: Double,
    val isActive: Boolean = true
)

data class CityStatusUpdateRequest(
    val isActive: Boolean
)

data class AuditLogDto(
    val id: String = "",
    val actorUserId: String? = null,
    val actorRole: String? = null,
    val action: String = "",
    val targetType: String? = null,
    val targetId: String? = null,
    val detailsJson: String? = null,
    val ipAddress: String? = null,
    val createdAt: String? = null
)

data class SupportTicketDto(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val orderId: String? = null,
    val category: String = "",
    val subject: String = "",
    val description: String = "",
    val status: String = "OPEN",
    val assignedAdminId: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

data class CreateSupportTicketRequest(
    val category: String,
    val orderId: String? = null,
    val subject: String,
    val description: String
)

data class UpdateSupportTicketStatusRequest(
    val status: String,
    val assignedAdminId: String? = null
)

data class CreateOrderReviewRequest(
    val rating: Float,
    val comment: String = "",
    val foodItemId: String? = null
)

data class OrderReviewDto(
    val id: String = "",
    val orderId: String? = null,
    val restaurantId: String? = null,
    val foodItemId: String? = null,
    val userId: String = "",
    val userName: String = "",
    val rating: Float = 0f,
    val comment: String = "",
    val timestamp: Long = 0L,
    val createdAt: String? = null
)

data class RestaurantReviewsSummaryDto(
    val restaurantId: String = "",
    val averageRating: Double = 0.0,
    val reviewCount: Int = 0,
    val reviews: List<OrderReviewDto> = emptyList()
)

data class MediaUploadResponse(
    val fileName: String = "",
    val relativePath: String = "",
    val imageUrl: String = "",
    val sizeBytes: Long = 0L
)
