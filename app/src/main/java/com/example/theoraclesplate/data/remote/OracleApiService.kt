package com.example.theoraclesplate.data.remote

import com.example.theoraclesplate.model.AuthResponse
import com.example.theoraclesplate.model.CartItem
import com.example.theoraclesplate.model.FoodItem
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.model.Review
import com.example.theoraclesplate.model.User
import retrofit2.http.*

interface OracleApiService {

    // ─── Auth ───────────────────────────────────────────────────────────────
    @POST("api/auth/login")
    suspend fun login(@Body request: Map<String, String>): AuthResponse

    @POST("api/auth/signup")
    suspend fun signup(@Body request: Map<String, String>): AuthResponse

    @GET("api/auth/me")
    suspend fun getCurrentUser(): User

    // ─── Menu ────────────────────────────────────────────────────────────────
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

    // ─── Orders ──────────────────────────────────────────────────────────────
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

    // ─── Cart ────────────────────────────────────────────────────────────────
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

    // ─── Users (Admin) ───────────────────────────────────────────────────────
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

    // ─── Reviews ─────────────────────────────────────────────────────────────
    @GET("api/reviews/{foodItemId}")
    suspend fun getReviews(@Path("foodItemId") foodItemId: String): List<Review>

    @POST("api/reviews/{foodItemId}")
    suspend fun addReview(@Path("foodItemId") foodItemId: String, @Body review: Review): Review

    // ─── Analytics ───────────────────────────────────────────────────────────
    @GET("api/analytics")
    suspend fun getAnalytics(): Map<String, Any>
}
