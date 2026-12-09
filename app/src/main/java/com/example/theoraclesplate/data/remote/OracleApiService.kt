package com.example.theoraclesplate.data.remote

import com.example.theoraclesplate.model.*
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.*

interface OracleApiService {

    // ─── Auth v1 ─────────────────────────────────────────────────────────────
    @POST("api/v1/auth/register")
    suspend fun registerV1(@Body request: Map<String, String>): AuthResponse

    @POST("api/v1/auth/login")
    suspend fun loginV1(@Body request: Map<String, String>): AuthResponse

    @POST("api/v1/auth/google")
    suspend fun loginWithGoogleV1(@Body request: Map<String, String>): AuthResponse

    @POST("api/v1/auth/refresh")
    suspend fun refreshV1(@Body request: Map<String, String>): Response<AuthResponse>

    @POST("api/v1/auth/logout")
    suspend fun logoutV1(@Body request: Map<String, String>): Map<String, String>

    @POST("api/v1/auth/forgot-password")
    suspend fun forgotPasswordV1(@Body request: Map<String, String>): Map<String, String>

    @POST("api/v1/auth/reset-password")
    suspend fun resetPasswordV1(@Body request: Map<String, String>): Map<String, String>

    @POST("api/v1/auth/resend-verification")
    suspend fun resendVerificationV1(): Map<String, String>

    @POST("api/v1/account/delete")
    suspend fun deleteAccountV1(@Body request: Map<String, String>): Map<String, String>

    @POST("api/v1/auth/roles/request")
    suspend fun requestRoleV1(@Body request: Map<String, String>): User

    @GET("api/v1/users/me")
    suspend fun getMeV1(): User

    @PUT("api/v1/users/me")
    suspend fun updateMeV1(@Body updates: Map<String, String>): User

    // ─── Cities & Discovery v1 ───────────────────────────────────────────────
    @GET("api/v1/cities/active")
    suspend fun getActiveCitiesV1(): List<CityDto>

    @GET("api/v1/restaurants")
    suspend fun listRestaurantsV1(
        @Query("cityId") cityId: String? = null,
        @Query("q") query: String? = null
    ): List<RestaurantDto>

    @GET("api/v1/restaurants/{restaurantId}")
    suspend fun getRestaurantDetailsV1(@Path("restaurantId") restaurantId: String): RestaurantDetailDto

    @GET("api/v1/menu/search")
    suspend fun searchMenuV1(
        @Query("cityId") cityId: String? = null,
        @Query("q") query: String? = null,
        @Query("category") category: String? = null
    ): List<FoodItem>

    @GET("api/v1/menu/{foodItemId}")
    suspend fun getFoodItemV1(@Path("foodItemId") foodItemId: String): FoodItem

    // ─── Buyer Addresses & Cart v1 ───────────────────────────────────────────
    @GET("api/v1/buyer/addresses")
    suspend fun getBuyerAddressesV1(): List<BuyerAddressDto>

    @POST("api/v1/buyer/addresses")
    suspend fun createBuyerAddressV1(@Body request: CreateAddressRequest): BuyerAddressDto

    @DELETE("api/v1/buyer/addresses/{addressId}")
    suspend fun deleteBuyerAddressV1(@Path("addressId") addressId: String): Response<Unit>

    @GET("api/v1/cart")
    suspend fun getCartV1(): CartDto

    @POST("api/v1/cart/items")
    suspend fun addCartItemV1(@Body request: AddCartItemRequest): Response<CartDto>

    @PUT("api/v1/cart/items/{cartItemId}")
    suspend fun updateCartItemV1(
        @Path("cartItemId") cartItemId: String,
        @Body body: Map<String, Int>
    ): CartDto

    @DELETE("api/v1/cart/items/{cartItemId}")
    suspend fun removeCartItemV1(@Path("cartItemId") cartItemId: String): CartDto

    @DELETE("api/v1/cart")
    suspend fun clearCartV1(): CartDto

    // ─── Buyer Checkout & Orders v1 ──────────────────────────────────────────
    @POST("api/v1/checkout/quote")
    suspend fun getCheckoutQuoteV1(@Body request: CheckoutQuoteRequest): CheckoutQuoteDto

    @POST("api/v1/orders")
    suspend fun placeOrderV1(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: PlaceOrderRequest
    ): Order

    @GET("api/v1/orders/my")
    suspend fun getMyOrdersV1(): List<Order>

    @GET("api/v1/orders/{orderId}")
    suspend fun getOrderByIdV1(@Path("orderId") orderId: String): Order

    @POST("api/v1/orders/{orderId}/cancel")
    suspend fun cancelOrderV1(
        @Path("orderId") orderId: String,
        @Body body: Map<String, String> = emptyMap()
    ): Order

    @POST("api/v1/orders/{orderId}/delivery-otp")
    suspend fun generateDeliveryOtpV1(@Path("orderId") orderId: String): DeliveryOtpDto

    // ─── Seller Restaurants, Menu & Orders v1 ────────────────────────────────
    @GET("api/v1/seller/restaurants")
    suspend fun getSellerRestaurantsV1(): List<RestaurantDto>

    @POST("api/v1/seller/restaurants")
    suspend fun createSellerRestaurantV1(@Body request: CreateRestaurantRequest): RestaurantDto

    @PATCH("api/v1/seller/restaurants/{restaurantId}/online")
    suspend fun toggleRestaurantOnlineV1(
        @Path("restaurantId") restaurantId: String,
        @Body body: Map<String, Boolean>
    ): RestaurantDto

    @GET("api/v1/seller/restaurants/{restaurantId}/menu")
    suspend fun getSellerRestaurantMenuV1(@Path("restaurantId") restaurantId: String): RestaurantDetailDto

    @Multipart
    @POST("api/v1/seller/media/upload")
    suspend fun uploadSellerMenuImageV1(@Part file: MultipartBody.Part): MediaUploadResponse

    @POST("api/v1/seller/restaurants/{restaurantId}/menu")
    suspend fun addSellerMenuItemV1(
        @Path("restaurantId") restaurantId: String,
        @Body request: UpsertFoodItemRequest
    ): FoodItem

    @PUT("api/v1/seller/menu/{foodItemId}")
    suspend fun updateSellerMenuItemV1(
        @Path("foodItemId") foodItemId: String,
        @Body request: UpsertFoodItemRequest
    ): FoodItem

    @PATCH("api/v1/seller/menu/{foodItemId}/availability")
    suspend fun setMenuItemAvailabilityV1(
        @Path("foodItemId") foodItemId: String,
        @Body body: Map<String, Boolean>
    ): FoodItem

    @DELETE("api/v1/seller/menu/{foodItemId}")
    suspend fun deleteSellerMenuItemV1(@Path("foodItemId") foodItemId: String): Response<Unit>

    @GET("api/v1/seller/orders")
    suspend fun getSellerOrdersV1(
        @Query("restaurantId") restaurantId: String? = null,
        @Query("status") status: String? = null
    ): List<Order>

    @POST("api/v1/seller/orders/{orderId}/accept")
    suspend fun sellerAcceptOrderV1(
        @Path("orderId") orderId: String,
        @Body request: OrderTransitionRequest = OrderTransitionRequest(estimatedPrepMinutes = 20)
    ): Order

    @POST("api/v1/seller/orders/{orderId}/reject")
    suspend fun sellerRejectOrderV1(
        @Path("orderId") orderId: String,
        @Body request: OrderTransitionRequest
    ): Order

    @POST("api/v1/seller/orders/{orderId}/preparing")
    suspend fun sellerMarkPreparingV1(@Path("orderId") orderId: String): Order

    @POST("api/v1/seller/orders/{orderId}/ready")
    suspend fun sellerMarkReadyV1(@Path("orderId") orderId: String): Order

    // ─── Delivery Partner v1 ─────────────────────────────────────────────────
    @GET("api/v1/delivery/profile")
    suspend fun getDeliveryProfileV1(): DeliveryProfileDto

    @PATCH("api/v1/delivery/status")
    suspend fun updateDeliveryStatusV1(@Body request: DeliveryStatusUpdateRequest): DeliveryProfileDto

    @GET("api/v1/delivery/assignments/offers")
    suspend fun getDeliveryOffersV1(): List<DeliveryAssignmentDto>

    @GET("api/v1/delivery/assignments/active")
    suspend fun getActiveAssignmentsV1(): List<DeliveryAssignmentDto>

    @GET("api/v1/delivery/assignments/history")
    suspend fun getAssignmentHistoryV1(): List<DeliveryAssignmentDto>

    @POST("api/v1/delivery/assignments/{assignmentId}/accept")
    suspend fun acceptAssignmentV1(@Path("assignmentId") assignmentId: String): DeliveryAssignmentDto

    @POST("api/v1/delivery/assignments/{assignmentId}/reject")
    suspend fun rejectAssignmentV1(@Path("assignmentId") assignmentId: String): Response<Unit>

    @POST("api/v1/delivery/orders/{orderId}/pickup")
    suspend fun confirmPickupV1(@Path("orderId") orderId: String): Order

    @POST("api/v1/delivery/orders/{orderId}/deliver")
    suspend fun completeDeliveryV1(
        @Path("orderId") orderId: String,
        @Body request: DeliveryCompleteRequest
    ): Order

    @GET("api/v1/delivery/earnings")
    suspend fun getDeliveryEarningsV1(): DeliveryEarningsDto

    // ─── Admin v1 ────────────────────────────────────────────────────────────
    @GET("api/v1/admin/users")
    suspend fun adminListUsersV1(
        @Query("role") role: String? = null,
        @Query("status") status: String? = null
    ): List<User>

    @POST("api/v1/admin/users/{userId}/roles/{role}/approve")
    suspend fun adminApproveRoleV1(
        @Path("userId") userId: String,
        @Path("role") role: String
    ): User

    @POST("api/v1/admin/users/{userId}/roles/{role}/reject")
    suspend fun adminRejectRoleV1(
        @Path("userId") userId: String,
        @Path("role") role: String
    ): User

    @GET("api/v1/admin/restaurants")
    suspend fun adminListRestaurantsV1(
        @Query("status") status: String? = null,
        @Query("cityId") cityId: String? = null
    ): List<RestaurantDto>

    @POST("api/v1/admin/restaurants/{restaurantId}/approve")
    suspend fun adminApproveRestaurantV1(@Path("restaurantId") restaurantId: String): RestaurantDto

    @POST("api/v1/admin/restaurants/{restaurantId}/reject")
    suspend fun adminRejectRestaurantV1(
        @Path("restaurantId") restaurantId: String,
        @Body body: Map<String, String> = emptyMap()
    ): RestaurantDto

    @GET("api/v1/admin/delivery-partners")
    suspend fun adminListDeliveryPartnersV1(
        @Query("status") status: String? = null,
        @Query("cityId") cityId: String? = null
    ): List<DeliveryProfileDto>

    @POST("api/v1/admin/delivery-partners/{userId}/approve")
    suspend fun adminApproveDeliveryPartnerV1(@Path("userId") userId: String): DeliveryProfileDto

    @GET("api/v1/admin/orders")
    suspend fun adminListOrdersV1(
        @Query("status") status: String? = null,
        @Query("cityId") cityId: String? = null
    ): List<Order>

    @POST("api/v1/admin/orders/{orderId}/assign-driver")
    suspend fun adminAssignDriverV1(
        @Path("orderId") orderId: String,
        @Body request: AssignDriverRequest
    ): Order

    @POST("api/v1/admin/orders/{orderId}/cancel")
    suspend fun adminCancelOrderV1(
        @Path("orderId") orderId: String,
        @Body body: Map<String, String> = emptyMap()
    ): Order

    // ─── Tracking & Notifications v1 ─────────────────────────────────────────
    @POST("api/v1/tracking/location")
    suspend fun updateDriverLocationV1(@Body request: DriverLocationUpdateRequest): DriverLocationResponse

    @GET("api/v1/tracking/orders/{orderId}")
    suspend fun getOrderTrackingV1(@Path("orderId") orderId: String): OrderTrackingDto

    @POST("api/v1/notifications/fcm-token")
    suspend fun registerFcmTokenV1(@Body request: RegisterFcmTokenRequest): Map<String, Any>

    @DELETE("api/v1/notifications/fcm-token")
    suspend fun unregisterFcmTokenV1(@Query("token") token: String? = null): Map<String, Any>

    @GET("api/v1/notifications")
    suspend fun getNotificationsV1(): NotificationListResponse

    @PATCH("api/v1/notifications/{id}/read")
    suspend fun markNotificationReadV1(@Path("id") notificationId: String): NotificationDto

    @PATCH("api/v1/notifications/read-all")
    suspend fun markAllNotificationsReadV1(): Map<String, Any>

    // ─── Payments & Finance v1 ───────────────────────────────────────────────
    @GET("api/v1/payments/config")
    suspend fun getPaymentConfigV1(): PaymentConfigDto

    @POST("api/v1/payments/razorpay/order")
    suspend fun createRazorpayOrderV1(@Body request: CreateRazorpayOrderRequest): RazorpayOrderResponse

    @POST("api/v1/payments/razorpay/verify")
    suspend fun verifyRazorpayPaymentV1(@Body request: VerifyRazorpayPaymentRequest): PaymentStatusDto

    @GET("api/v1/payments/orders/{orderId}")
    suspend fun getOrderPaymentStatusV1(@Path("orderId") orderId: String): PaymentStatusDto

    @POST("api/v1/payments/refunds")
    suspend fun initiateRefundV1(@Body request: RefundRequest): RefundDto

    @GET("api/v1/seller/finance/summary")
    suspend fun getSellerFinanceSummaryV1(@Query("restaurantId") restaurantId: String? = null): FinanceSummaryDto

    @GET("api/v1/seller/finance/settlements")
    suspend fun getSellerSettlementsV1(): List<SellerSettlementDto>

    @GET("api/v1/seller/finance/ledger")
    suspend fun getSellerFinanceLedgerV1(): List<FinancialLedgerEntryDto>

    @GET("api/v1/delivery/finance/payouts")
    suspend fun getDeliveryPayoutsV1(): List<DeliveryPayoutDto>

    @GET("api/v1/delivery/finance/ledger")
    suspend fun getDeliveryFinanceLedgerV1(): List<FinancialLedgerEntryDto>

    @GET("api/v1/admin/finance/summary")
    suspend fun adminGetFinanceSummaryV1(): FinanceSummaryDto

    @GET("api/v1/admin/finance/ledger")
    suspend fun adminGetFinanceLedgerV1(): List<FinancialLedgerEntryDto>

    @GET("api/v1/admin/finance/settlements")
    suspend fun adminListSettlementsV1(): List<SellerSettlementDto>

    @POST("api/v1/admin/finance/settlements/generate")
    suspend fun adminGenerateSettlementsV1(@Body request: SettlementRunRequest = SettlementRunRequest()): List<SellerSettlementDto>

    @POST("api/v1/admin/finance/settlements/{id}/settle")
    suspend fun adminMarkSettlementSettledV1(
        @Path("id") settlementId: String,
        @Body request: SettleActionRequest = SettleActionRequest()
    ): SellerSettlementDto

    @GET("api/v1/admin/finance/payouts")
    suspend fun adminListPayoutsV1(): List<DeliveryPayoutDto>

    @POST("api/v1/admin/finance/payouts/generate")
    suspend fun adminGeneratePayoutsV1(@Body request: SettlementRunRequest = SettlementRunRequest()): List<DeliveryPayoutDto>

    @POST("api/v1/admin/finance/payouts/{id}/pay")
    suspend fun adminMarkPayoutPaidV1(
        @Path("id") payoutId: String,
        @Body request: SettleActionRequest = SettleActionRequest()
    ): DeliveryPayoutDto

    // ─── Admin Cities, Support & Audit Logs v1 ───────────────────────────────
    @GET("api/v1/admin/cities")
    suspend fun adminListCitiesV1(): List<CityDto>

    @POST("api/v1/admin/cities")
    suspend fun adminCreateCityV1(@Body request: CreateCityRequest): CityDto

    @PATCH("api/v1/admin/cities/{cityId}/status")
    suspend fun adminToggleCityStatusV1(
        @Path("cityId") cityId: String,
        @Body request: CityStatusUpdateRequest
    ): CityDto

    @GET("api/v1/admin/audit-logs")
    suspend fun adminListAuditLogsV1(
        @Query("action") action: String? = null,
        @Query("targetType") targetType: String? = null
    ): List<AuditLogDto>

    @POST("api/v1/support/tickets")
    suspend fun createSupportTicketV1(@Body request: CreateSupportTicketRequest): SupportTicketDto

    @GET("api/v1/support/tickets/my")
    suspend fun getMySupportTicketsV1(): List<SupportTicketDto>

    @GET("api/v1/admin/support/tickets")
    suspend fun adminListSupportTicketsV1(@Query("status") status: String? = null): List<SupportTicketDto>

    @PATCH("api/v1/admin/support/tickets/{ticketId}/status")
    suspend fun adminUpdateSupportTicketStatusV1(
        @Path("ticketId") ticketId: String,
        @Body request: UpdateSupportTicketStatusRequest
    ): SupportTicketDto

    @POST("api/v1/reviews/orders/{orderId}")
    suspend fun submitOrderReviewV1(
        @Path("orderId") orderId: String,
        @Body request: CreateOrderReviewRequest
    ): OrderReviewDto

    @GET("api/v1/reviews/restaurants/{restaurantId}")
    suspend fun getRestaurantReviewsV1(@Path("restaurantId") restaurantId: String): RestaurantReviewsSummaryDto

    @GET("api/v1/reviews/orders/{orderId}")
    suspend fun getOrderReviewV1(@Path("orderId") orderId: String): Response<OrderReviewDto>

    // ─── Legacy Endpoints (preserved for backward compatibility) ─────────────
    @POST("api/auth/login")
    suspend fun login(@Body request: Map<String, String>): AuthResponse

    @POST("api/auth/signup")
    suspend fun signup(@Body request: Map<String, String>): AuthResponse

    @GET("api/auth/me")
    suspend fun getCurrentUser(): User

    @GET("api/menu")
    suspend fun getAllMenuItems(): List<FoodItem>

    @GET("api/menu/seller/{sellerId}")
    suspend fun getMenuItemsBySeller(@Path("sellerId") sellerId: String): List<FoodItem>

    @GET("api/menu/search")
    suspend fun searchMenuItems(@Query("q") query: String): List<FoodItem>

    @GET("api/menu/{id}")
    suspend fun getMenuItem(@Path("id") id: String): FoodItem

    @POST("api/menu")
    suspend fun addMenuItem(@Body foodItem: FoodItem): FoodItem

    @PUT("api/menu/{id}")
    suspend fun updateMenuItem(@Path("id") id: String, @Body foodItem: FoodItem): FoodItem

    @DELETE("api/menu/{id}")
    suspend fun deleteMenuItem(@Path("id") id: String)

    @GET("api/orders")
    suspend fun getAllOrders(): List<Order>

    @GET("api/orders/user/{userId}")
    suspend fun getOrdersByUser(@Path("userId") userId: String): List<Order>

    @GET("api/orders/seller/{sellerId}")
    suspend fun getOrdersBySeller(@Path("sellerId") sellerId: String): List<Order>

    @GET("api/orders/delivery/{driverId}")
    suspend fun getOrdersByDriver(@Path("driverId") driverId: String): List<Order>

    @GET("api/orders/status/{status}")
    suspend fun getOrdersByStatus(@Path("status") status: String): List<Order>

    @POST("api/orders")
    suspend fun placeOrder(@Body order: Order): Order

    @PUT("api/orders/{id}/status")
    suspend fun updateOrderStatus(
        @Path("id") id: String,
        @Body body: Map<String, String>
    ): Order

    @DELETE("api/orders/{id}")
    suspend fun deleteOrder(@Path("id") id: String)

    @GET("api/cart/{userId}")
    suspend fun getCart(@Path("userId") userId: String): List<CartItem>

    @POST("api/cart/{userId}")
    suspend fun addToCart(@Path("userId") userId: String, @Body cartItem: CartItem): CartItem

    @PUT("api/cart/{userId}/{itemId}")
    suspend fun updateCartQuantity(
        @Path("userId") userId: String,
        @Path("itemId") itemId: String,
        @Body body: Map<String, Int>
    ): CartItem

    @DELETE("api/cart/{userId}/{itemId}")
    suspend fun removeFromCart(@Path("userId") userId: String, @Path("itemId") itemId: String)

    @DELETE("api/cart/{userId}")
    suspend fun clearCart(@Path("userId") userId: String)

    @GET("api/users")
    suspend fun getAllUsers(): List<User>

    @GET("api/users/pending-sellers")
    suspend fun getPendingSellers(): List<User>

    @GET("api/users/delivery")
    suspend fun getDeliveryUsers(): List<User>

    @GET("api/users/{id}")
    suspend fun getUserById(@Path("id") id: String): User

    @PUT("api/users/{id}")
    suspend fun updateUser(@Path("id") id: String, @Body updates: Map<String, String>): User

    @PUT("api/users/{id}/role")
    suspend fun updateUserRole(@Path("id") id: String, @Body body: Map<String, String>): User

    @PUT("api/users/{id}/approve")
    suspend fun approveSeller(@Path("id") id: String): User

    @PUT("api/users/{id}/decline")
    suspend fun declineSeller(@Path("id") id: String): User

    @DELETE("api/users/{id}")
    suspend fun deleteUser(@Path("id") id: String)

    @GET("api/reviews/{foodItemId}")
    suspend fun getReviews(@Path("foodItemId") foodItemId: String): List<Review>

    @POST("api/reviews/{foodItemId}")
    suspend fun addReview(@Path("foodItemId") foodItemId: String, @Body review: Review): Review

    @GET("api/analytics")
    suspend fun getAnalytics(): Map<String, Any>
}
