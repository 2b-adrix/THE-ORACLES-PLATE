package com.example.theoraclesplate.di

import com.example.theoraclesplate.BuildConfig
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.remote.AuthInterceptor
import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.data.remote.TokenAuthenticator
import com.example.theoraclesplate.data.repository.AdminRepositoryImpl
import com.example.theoraclesplate.data.repository.AuthRepositoryImpl
import com.example.theoraclesplate.data.repository.CartRepositoryImpl
import com.example.theoraclesplate.data.repository.DeliveryRepositoryImpl
import com.example.theoraclesplate.data.repository.DetailsRepositoryImpl
import com.example.theoraclesplate.data.repository.GeocodingRepositoryImpl
import com.example.theoraclesplate.data.repository.HistoryRepositoryImpl
import com.example.theoraclesplate.data.repository.HomeRepositoryImpl
import com.example.theoraclesplate.data.repository.MenuRepositoryImpl
import com.example.theoraclesplate.data.repository.OrderRepositoryImpl
import com.example.theoraclesplate.data.repository.ReviewRepositoryImpl
import com.example.theoraclesplate.data.repository.SearchRepositoryImpl
import com.example.theoraclesplate.data.repository.UserRepositoryImpl
import com.example.theoraclesplate.domain.repository.AdminRepository
import com.example.theoraclesplate.domain.repository.AuthRepository
import com.example.theoraclesplate.domain.repository.CartRepository
import com.example.theoraclesplate.domain.repository.DeliveryRepository
import com.example.theoraclesplate.domain.repository.DetailsRepository
import com.example.theoraclesplate.domain.repository.GeocodingRepository
import com.example.theoraclesplate.domain.repository.HistoryRepository
import com.example.theoraclesplate.domain.repository.HomeRepository
import com.example.theoraclesplate.domain.repository.MenuRepository
import com.example.theoraclesplate.domain.repository.OrderRepository
import com.example.theoraclesplate.domain.repository.SearchRepository
import com.example.theoraclesplate.domain.repository.UserRepository
import com.example.theoraclesplate.domain.repository.seller.ReviewRepository
import com.example.theoraclesplate.domain.use_case.*
import com.example.theoraclesplate.domain.use_case.admin.DeleteMenuItemUseCase as AdminDeleteMenuItemUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
        tokenAuthenticator: TokenAuthenticator
    ): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactHeader("Authorization")
        }

        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(loggingInterceptor)
            .authenticator(tokenAuthenticator)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        if (!BuildConfig.DEBUG) {
            require(BuildConfig.API_BASE_URL.startsWith("https://", ignoreCase = true)) {
                "Release builds must use an HTTPS API_BASE_URL"
            }
        }
        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideOracleApiService(retrofit: Retrofit): OracleApiService {
        // Connected directly to live Spring Boot REST API
        return retrofit.create(OracleApiService::class.java)
    }

    // ─── Repository Bindings ─────────────────────────────────────────────────

    @Provides @Singleton
    fun provideAuthRepository(impl: AuthRepositoryImpl): AuthRepository = impl

    @Provides @Singleton
    fun provideCartRepository(impl: CartRepositoryImpl): CartRepository = impl

    @Provides @Singleton
    fun provideMenuRepository(impl: MenuRepositoryImpl): MenuRepository = impl

    @Provides @Singleton
    fun provideOrderRepository(impl: OrderRepositoryImpl): OrderRepository = impl

    @Provides @Singleton
    fun provideHomeRepository(impl: HomeRepositoryImpl): HomeRepository = impl

    @Provides @Singleton
    fun provideSearchRepository(impl: SearchRepositoryImpl): SearchRepository = impl

    @Provides @Singleton
    fun provideDetailsRepository(impl: DetailsRepositoryImpl): DetailsRepository = impl

    @Provides @Singleton
    fun provideHistoryRepository(impl: HistoryRepositoryImpl): HistoryRepository = impl

    @Provides @Singleton
    fun provideAdminRepository(impl: AdminRepositoryImpl): AdminRepository = impl

    @Provides @Singleton
    fun provideDeliveryRepository(impl: DeliveryRepositoryImpl): DeliveryRepository = impl

    @Provides @Singleton
    fun provideUserRepository(impl: UserRepositoryImpl): UserRepository = impl

    @Provides @Singleton
    fun provideReviewRepository(impl: ReviewRepositoryImpl): ReviewRepository = impl

    @Provides @Singleton
    fun provideGeocodingRepository(impl: GeocodingRepositoryImpl): GeocodingRepository = impl

    // ─── Use Case Bundles ─────────────────────────────────────────────────────

    @Provides @Singleton
    fun provideAuthUseCases(repo: AuthRepository): AuthUseCases = AuthUseCases(
        loginUser = LoginUserUseCase(repo),
        signupUser = SignupUserUseCase(repo),
        logoutUser = LogoutUserUseCase(repo),
        getCurrentUser = GetCurrentUserUseCase(repo),
        loginWithGoogle = LoginWithGoogleUseCase(repo),
        createUser = CreateUserUseCase(repo),
        getUserRole = GetUserRoleUseCase(repo)
    )

    @Provides @Singleton
    fun provideCartUseCases(repo: CartRepository): CartUseCases = CartUseCases(
        getCartItems = GetCartItemsUseCase(repo),
        addToCart = AddToCartUseCase(repo),
        removeFromCart = RemoveFromCartUseCase(repo),
        updateQuantity = UpdateQuantityUseCase(repo),
        getCartItem = GetCartItemUseCase(repo),
        clearCart = ClearCartUseCase(repo)
    )

    @Provides @Singleton
    fun provideMenuUseCases(repo: MenuRepository): MenuUseCases = MenuUseCases(
        getMenuItems = GetMenuItemsUseCase(repo),
        getMenuItem = GetMenuItemUseCase(repo),
        addMenuItem = AddMenuItemUseCase(repo),
        deleteMenuItem = DeleteMenuItemUseCase(repo),
        updateMenuItem = UpdateMenuItemUseCase(repo)
    )

    @Provides @Singleton
    fun provideHomeUseCases(repo: HomeRepository): HomeUseCases = HomeUseCases(
        getBanners = GetBannersUseCase(repo),
        getPopularFood = GetPopularFoodUseCase(repo)
    )

    @Provides @Singleton
    fun provideSearchUseCases(repo: SearchRepository): SearchUseCases = SearchUseCases(
        searchMenuItems = SearchMenuItemsUseCase(repo)
    )

    @Provides @Singleton
    fun provideDetailsUseCases(repo: DetailsRepository): DetailsUseCases = DetailsUseCases(
        getFoodItemDetails = GetFoodItemDetailsUseCase(repo)
    )

    @Provides @Singleton
    fun provideHistoryUseCases(
        historyRepo: HistoryRepository,
        orderRepo: OrderRepository
    ): HistoryUseCases = HistoryUseCases(
        getOrderHistory = GetOrderHistoryUseCase(historyRepo),
        cancelOrder = CancelOrderUseCase(orderRepo)
    )

    @Provides @Singleton
    fun provideCheckoutUseCases(repo: OrderRepository): CheckoutUseCases = CheckoutUseCases(
        placeOrder = PlaceOrderUseCase(repo)
    )

    @Provides @Singleton
    fun provideOrderUseCases(repo: OrderRepository): OrderUseCases = OrderUseCases(
        getOrdersForSeller = GetOrdersForSellerUseCase(repo),
        updateOrderStatus = UpdateOrderStatusUseCase(repo)
    )

    @Provides @Singleton
    fun provideAdminUseCases(repo: AdminRepository): AdminUseCases = AdminUseCases(
        getPendingSellers = GetPendingSellersUseCase(repo),
        approveSeller = ApproveSellerUseCase(repo),
        declineSeller = DeclineSellerUseCase(repo),
        getAllUsers = GetAllUsersUseCase(repo),
        deleteUser = DeleteUserUseCase(repo),
        getAllOrders = GetAllOrdersUseCase(repo),
        deleteOrder = DeleteOrderUseCase(repo),
        getDeliveryUsers = GetDeliveryUsersUseCase(repo),
        getAnalyticsData = GetAnalyticsDataUseCase(repo),
        getAllMenuItems = GetAllMenuItemsUseCase(repo),
        deleteMenuItem = AdminDeleteMenuItemUseCase(repo),
        updateUserRole = UpdateUserRoleUseCase(repo)
    )

    @Provides @Singleton
    fun provideDeliveryUseCases(
        deliveryRepo: DeliveryRepository,
        orderRepo: OrderRepository,
        geocodingRepo: GeocodingRepository
    ): DeliveryUseCases = DeliveryUseCases(
        getReadyForPickupOrders = GetReadyForPickupOrdersUseCase(deliveryRepo),
        getOutForDeliveryOrders = GetOutForDeliveryOrdersUseCase(deliveryRepo),
        getDeliveredOrders = GetDeliveredOrdersUseCase(deliveryRepo),
        updateOrderStatus = UpdateOrderStatusUseCase(orderRepo),
        getCoordinatesFromAddress = GetCoordinatesFromAddressUseCase(geocodingRepo),
        acceptOrder = AcceptOrderUseCase(deliveryRepo)
    )
}
