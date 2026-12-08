# THE ORACLE'S PLATE — FEATURE STATUS MATRIX

> **Classification Key (Strict Static & Build Audit — 2026-12-08):**
> - **VERIFIED**: Implementation and automated/runtime tests confirm it works end-to-end.
> - **PARTIALLY IMPLEMENTED**: Meaningful code exists, but critical validation, wiring, security, or persistence pieces are missing.
> - **UI ONLY**: Compose screen exists with no real business logic or backend integration.
> - **MOCK**: Relies on hardcoded/simulated data or local loops.
> - **BROKEN**: Exists across layers but fails due to bugs, flow collection errors, or DTO/entity mismatches.
> - **MISSING**: No implementation exists.
> - **NOT VERIFIED**: Code appears wired, but runtime verification against live DB/devices has not been executed.

---

## 1. END-TO-END TRACEABILITY MATRIX

| Feature Area | UI Screen | ViewModel | Repository | Retrofit API | Spring Controller | Service | JPA Repo | DB Table | Classification | Key Defect / Gap |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Buyer Registration** | `SignUpScreen` | `LoginViewModel` | `AuthRepositoryImpl` | `POST /api/auth/signup` | `AuthController#signup` | ❌ (Controller uses Repo directly) | `UserRepository` | `users` | **BROKEN** | `LoginViewModel` never collects cold `Flow` from `SignupUserUseCase`; signup never executes; backend lacks role validation (allows `admin`). |
| **Buyer Login** | `LoginScreen` | `LoginViewModel` | `AuthRepositoryImpl` | `POST /api/auth/login` | `AuthController#login` | ❌ | `UserRepository` | `users` | **PARTIALLY IMPLEMENTED** | Wired, but uses unencrypted `SharedPreferences`, hardcoded `10.0.2.2`, no refresh token; runtime against Supabase **NOT VERIFIED**. |
| **Google Sign-In** | `LoginScreen`, `SignUpScreen` | `LoginViewModel` | `AuthRepositoryImpl` | ❌ | ❌ | ❌ | ❌ | ❌ | **UI ONLY** | Shows Toast `"Google Sign-In not yet configured"`; repo returns `UnsupportedOperationException`. |
| **Multi-Role Identity** | `SignUpScreen` | `LoginViewModel` | `AuthRepositoryImpl` | `POST /api/auth/signup` | `AuthController` | ❌ | `UserRepository` | `users` | **MISSING** | Single `role` string on `users`; no `user_roles` or separate business profile tables. |
| **Restaurant Discovery & Cities** | `HomeScreen` | `HomeViewModel` | `HomeRepositoryImpl` | `GET /api/menu` (no restaurant/city API) | ❌ | ❌ | ❌ | ❌ | **MISSING** | No `restaurants` or `cities` entity/API; Buyer Home only lists flat `food_items` and hardcoded Unsplash banner URLs. |
| **Menu Search & Details** | `SearchScreen`, `DetailsScreen` | `SearchViewModel`, `DetailsViewModel` | `SearchRepositoryImpl`, `DetailsRepositoryImpl` | `GET /api/menu/search`, `/api/menu/{id}` | `MenuController` | ❌ | `FoodItemRepository` | `food_items` | **PARTIALLY IMPLEMENTED** | Wired to `food_items` (linked to `sellerId`, not `restaurantId`); errors swallowed in repos; runtime **NOT VERIFIED**. |
| **Cart Management** | `CartScreen` | `CartViewModel` | `CartRepositoryImpl` | `/api/cart/{userId}` | `CartController` | ❌ | `CartItemRepository` | `cart_items` | **BROKEN** | `CartItem.kt` lacks `foodItemId`; `DetailsViewModel` sets `CartItem.id = foodItem.id`; `CartController` lacks auth user & ownership checks. |
| **Single-Restaurant Cart Rule** | `CartScreen` / `DetailsScreen` | `CartViewModel` | `CartRepositoryImpl` | ❌ | `CartController` (no check) | ❌ | `CartItemRepository` | `cart_items` | **MISSING** | Neither client dialog nor backend enforcement exists. |
| **Checkout & COD Order** | `CheckoutScreen` | `CheckoutViewModel` | `OrderRepositoryImpl` | `POST /api/orders` | `OrderController#placeOrder` | ❌ | `OrderRepository` | `orders`, `order_items` | **BROKEN** | `CheckoutState` never loads cart items (`$0.00` summary); client sends `totalAmount` & `userId`; `Order.id` vs `orderId` mismatch; no idempotency. |
| **Buyer Order History & Cancel** | `HistoryScreen` | `HistoryViewModel` | `HistoryRepositoryImpl`, `OrderRepositoryImpl` | `/api/orders/user/{userId}`, `/{id}/status` | `OrderController` | ❌ | `OrderRepository` | `orders` | **BROKEN** | `Order.id` deserializes to empty `orderId`; `HistoryViewModel` cancel doesn't refresh list; backend lacks ownership/transition checks. |
| **Buyer Live Order Tracking** | `OrderTrackingScreen` | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | **MOCK** | Uses hardcoded Sydney coordinates (`-33.8650, 151.2050`) and a `while(true)` local simulation loop + hardcoded rider `"John Express Rider"`. |
| **Food Reviews** | `DetailsScreen` (partial) | ❌ | `ReviewRepositoryImpl` | `/api/reviews/{foodItemId}` | `ReviewController` | ❌ | `ReviewRepository` | `reviews` | **PARTIALLY IMPLEMENTED** | Backend endpoint exists, but `ReviewRepositoryImpl.getReviews()` returns `emptyList()` and has no UI/ViewModel wiring. |
| **Buyer Profile & Addresses** | `ProfileScreen`, `EditProfileScreen` | `ProfileViewModel`, `EditProfileViewModel` | `UserRepositoryImpl` / `AuthRepositoryImpl` | `/api/users/{id}` | `UserController` | ❌ | `UserRepository` | `users` | **PARTIALLY IMPLEMENTED** | No `buyer_addresses` entity/CRUD; `UserController` lacks ownership checks and exposes password hashes. |
| **Seller Login / Signup** | `SellerLoginScreen`, `SellerSignupScreen` | `SellerAuthViewModel` | `AuthRepositoryImpl` | `/api/auth/login`, `/signup` | `AuthController` | ❌ | `UserRepository` | `users` | **BROKEN** | `SellerNavGraph` starts on `seller_dashboard` (skips login); signup sends `"seller_pending"` role and emits `AuthSuccess` even on failure. |
| **Multi-Restaurant Management** | `SellerDashboardScreen` | `SellerDashboardViewModel` | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | **MOCK** | Hardcoded 3 `RestaurantBranch` items (`Italian Bistro` in Gangrar/Chittorgarh/Udaipur); no restaurant CRUD/API/table; online toggle is local-only. |
| **Seller Menu CRUD & Availability** | `SellerMenuScreen`, `AddMenuItemScreen`, `EditMenuItemScreen` | `SellerMenuViewModel`, `EditMenuItemViewModel` | `MenuRepositoryImpl` | `/api/menu` | `MenuController` | ❌ | `FoodItemRepository` | `food_items` | **BROKEN** | Linked to `sellerId` not `restaurantId`; `AddMenuItemScreen` passes local `content://` URI instead of uploaded URL; availability `Switch` is local-only; `DELETE` lacks ownership check. |
| **Seller Order Lifecycle** | `SellerOrdersScreen`, `SellerOrderDetailsScreen` | `SellerDashboardViewModel` | `OrderRepositoryImpl` | `/api/orders/seller/{id}`, `/{id}/status` | `OrderController` | ❌ | `OrderRepository` | `orders` | **BROKEN** | `SellerDashboardViewModel` queries by hardcoded `"rest-1"` instead of seller/restaurant UUID; `orderId` deserializes empty; no state machine validation. |
| **Seller Earnings & Settlements** | `SellerEarningsScreen`, `SellerAnalyticsScreen` | `SellerDashboardViewModel` | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | **MOCK** | All stats (`32450.0`, `27582.5`), bank details (`HDFC Bank •••• 8912`), and settlement rows (`STLN-8012`) are hardcoded. |
| **Delivery Login / Signup** | `DeliveryLoginScreen`, `DeliverySignupScreen` | `DeliveryAuthViewModel` | `AuthRepositoryImpl` | `/api/auth/login`, `/signup` | `AuthController` | ❌ | `UserRepository` | `users` | **BROKEN** | `DeliveryNavGraph` starts on `delivery_dashboard` (skips login); `DeliveryAuthViewModel` never collects cold `Flow` on signup. |
| **Auto Delivery Dispatch** | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | **MISSING** | No radius search (5 KM), distance sorting, timed offer, concurrency lock, or reassignment workflow. `DeliveryRepositoryImpl` fetches all `"Ready for Pickup"` orders globally. |
| **Delivery Order Execution** | `DeliveryDashboardScreen`, `DeliveryOrdersScreen`, `DeliveryOrderDetailsScreen` | `DeliveryDashboardViewModel` | `DeliveryRepositoryImpl` | `/api/orders/status/{status}`, `/delivery/{id}`, `/{id}/status` | `OrderController` | ❌ | `OrderRepository` | `orders` | **BROKEN** | `Order.orderId` empty; hardcoded `"Main Warehouse, Gangrar"`, `"4.5 KM"`, `"Rahul Kumar"`, `"+91 98210-38491"`; no OTP/POD; no concurrency protection on accept. |
| **Delivery Real GPS & Foreground Service** | `DeliveryMapScreen` | ❌ | `GeocodingRepositoryImpl` | ❌ | ❌ | ❌ | ❌ | ❌ | **MOCK** | `DeliveryMapScreen` hardcodes Sydney coords (`-33.8650, 151.2050`); no `FusedLocationProviderClient`, no foreground service, no backend GPS upload. |
| **Delivery Earnings & Payouts** | `DeliveryEarningsScreen` | `DeliveryDashboardViewModel` | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | **MOCK** | Hardcoded earnings (`12450.0`), COD (`1850.0`), transaction rows, and empty `WITHDRAW EARNINGS` button. |
| **Admin Auth** | `AdminLoginScreen` | `AdminAuthViewModel` | `AuthRepositoryImpl` | `POST /api/auth/login` | `AuthController` | ❌ | `UserRepository` | `users` | **BROKEN** | `AdminNavGraph` starts on `admin_dashboard` (skips login); backend allows anyone to sign up as `"admin"`. |
| **Admin Dashboard & Analytics** | `AdminDashboardScreen`, `AnalyticsScreen` | `AdminDashboardViewModel`, `AnalyticsViewModel` | `AdminRepositoryImpl` | `/api/users`, `/api/orders`, `/api/analytics` | `UserController`, `OrderController`, `AnalyticsController` | ❌ | JPA Repos | `users`, `orders`, `food_items` | **PARTIALLY IMPLEMENTED** | `AdminDashboardViewModel` coerces counts (`coerceAtLeast(12450)`), hardcodes `totalRevenue = 250000.0`; backend endpoints lack `ROLE_ADMIN` guard. |
| **Admin Seller / Restaurant Approval** | `PendingSellersScreen` | `PendingSellersViewModel` | `AdminRepositoryImpl` | `/api/users/pending-sellers`, `/{id}/approve`, `/{id}/decline` | `UserController` | ❌ | `UserRepository` | `users` | **BROKEN** | `User.id` vs `User.uid` mismatch leaves `user.uid` empty on approve/decline; no restaurant approval entity/workflow; lacks `ROLE_ADMIN` check. |
| **Admin City Management** | `AdminCityManagementScreen` | `AdminDashboardViewModel` | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | **MOCK** | Cities (`Gangrar`, `Chittorgarh`, `Udaipur`) and counts are hardcoded in `AdminDashboardViewModel`; FAB `onClick` is empty. |
| **Admin Live Ops & Manual Dispatch** | `AdminLiveOpsScreen`, `DeliveryManagementScreen` | `AdminDashboardViewModel`, `DeliveryManagementViewModel` | `AdminRepositoryImpl` | `/api/orders`, `/api/users/delivery` | `OrderController`, `UserController` | ❌ | `OrderRepository`, `UserRepository` | `orders`, `users` | **PARTIALLY IMPLEMENTED** | Lists orders & delivery users (without real-time updates, map, or manual dispatch/reassignment actions); lacks `ROLE_ADMIN` guard. |
| **Admin Finance & Settlements** | `AdminFinanceScreen` | `AdminDashboardViewModel` | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | **MOCK** | Hardcoded `₹2,50,000`, hardcoded payouts, and empty `PAY` button `onClick`. |
| **Razorpay Payments, Refunds & Ledger** | `CheckoutScreen` (COD only) | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | **MISSING** | No Razorpay backend integration, signature/webhook verification, refunds, ledger, Route/RazorpayX payouts. |
| **WebSockets & FCM Real-Time** | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | **MISSING** | No WebSocket broker/auth, no outbox pattern, no `FirebaseMessagingService`, no `fcm_device_tokens` table. |
| **Database Migrations & DevOps** | N/A | N/A | N/A | N/A | N/A | N/A | N/A | Hibernate `ddl-auto=update` | **MISSING** | No Flyway migrations, no Dockerfiles, no CI workflows, no secret management. |

---

## 2. SUMMARY COUNTS

- **VERIFIED:** 0
- **PARTIALLY IMPLEMENTED:** 6
- **BROKEN:** 9
- **MOCK:** 7
- **UI ONLY:** 1
- **MISSING:** 6
- **NOT VERIFIED (Live Runtime):** All network/DB endpoints pending live verification after fixes.
