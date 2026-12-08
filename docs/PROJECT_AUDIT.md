# THE ORACLE'S PLATE — PHASE 0: COMPLETE PROJECT AUDIT REPORT

> **Audit Date:** 2026-12-08  
> **Scope:** Full static code inspection and build/unit-test compilation verification across the Android workspace (`THE-ORACLES-PLATE`) and Spring Boot backend (`ORACLE-S_PLATE_BACKEND`).  
> **Note:** Runtime end-to-end execution against the live Supabase PostgreSQL instance was not performed during this static audit; runtime-dependent flows are explicitly classified as **NOT VERIFIED** or by their verified static defects.

---

## 1. EXECUTIVE SUMMARY

The workspace contains:
1. **Android Multi-Flavor Project:** `C:\Users\vadit\OneDrive\Desktop\Remote-Patient-Monitor\THE-ORACLES-PLATE` (single `:app` module with `buyer`, `seller`, `delivery`, and `admin` product flavors).
2. **Spring Boot Backend Project (outside the Android repo root):** `C:\Users\vadit\OneDrive\Desktop\ORACLE-S_PLATE_BACKEND` (Maven project, Java 21, Spring Boot `4.1.2`, Spring Security + JWT + Spring Data JPA + PostgreSQL).

**Critical Finding:** Previously committed audit documentation claimed features were "VERIFIED (LIVE)". Direct inspection of the source code disproves this:
- **Critical security vulnerabilities** exist in the backend (exposed Supabase DB password & JWT secret in git, public `admin` role self-registration, missing RBAC/ownership checks across almost all endpoints, password hashes returned in user endpoints).
- **Critical API contract mismatches** exist between Kotlin models and Java JPA entities (`uid` vs `id`, `orderId` vs `id`, missing `foodItemId` in `CartItem`/`OrderItem`), causing silent deserialization failures or broken mutations.
- **Broken client flows** exist (e.g., `LoginViewModel` & `DeliveryAuthViewModel` never collect the `Flow` returned by `SignupUserUseCase`; `SellerAuthViewModel` sends `"seller_pending"` instead of `"seller"`; `CheckoutState` never loads cart items for summary display; Seller, Delivery, and Admin `NavGraph`s bypass login by starting directly on their dashboards).
- **Extensive hardcoded/simulated data** exists across Seller, Delivery, Admin, and Buyer Tracking screens (hardcoded branches, minimum-coerced user/revenue stats, simulated Sydney GPS coordinates, hardcoded bank settlements, empty `onClick` handlers).
- **Missing core domain entities & infrastructure:** There are currently only 6 JPA entities (`users`, `food_items`, `cart_items`, `orders`, `order_items`, `reviews`). There are **no** `restaurants`, `cities`, `service_zones`, `delivery_assignments`, `payments`, `refunds`, `financial_ledger`, `seller_settlements`, `delivery_payouts`, `fcm_device_tokens`, `audit_logs`, Flyway migrations, WebSocket, FCM, or Razorpay integrations.

---

## 2. WORKSPACE & BUILD VERIFICATION

### 2.1 Android Project (`THE-ORACLES-PLATE`)
- **Gradle / AGP / Kotlin:** AGP `9.0.1`, Kotlin `2.2.21`, Compose BOM `2026.02.00`, Hilt `2.57.2`, Retrofit `2.11.0`, OkHttp `4.12.0`, osmdroid `6.1.18`, `play-services-location:21.0.1`.
- **Flavor Structure (`app/build.gradle.kts`):**
  - `buyer` (`com.example.theoraclesplate.buyer`) -> `BuyerNavGraph` (`startDestination = "login_screen"`)
  - `seller` (`com.example.theoraclesplate.seller`) -> `SellerNavGraph` (`startDestination = "seller_dashboard"` — **skips auth!**)
  - `delivery` (`com.example.theoraclesplate.delivery`) -> `DeliveryNavGraph` (`startDestination = "delivery_dashboard"` — **skips auth!**)
  - `admin` (`com.example.theoraclesplate.admin`) -> `AdminNavGraph` (`startDestination = "admin_dashboard"` — **skips auth!**)
- **Build & Test Check (Executed 2026-12-08):**
  - `:app:assembleBuyerDebug`, `:app:assembleSellerDebug`, `:app:assembleDeliveryDebug`, `:app:assembleAdminDebug` -> **PASSED**
  - `:app:testBuyerDebugUnitTest`, `:app:testSellerDebugUnitTest`, `:app:testDeliveryDebugUnitTest`, `:app:testAdminDebugUnitTest` -> **PASSED** (only `ExampleUnitTest` exists; 0 real business/ViewModel tests).

### 2.2 Spring Boot Backend (`ORACLE-S_PLATE_BACKEND`)
- **Location:** `C:\Users\vadit\OneDrive\Desktop\ORACLE-S_PLATE_BACKEND`
- **Build Check (Executed 2026-12-08):** `.\mvnw.cmd test-compile` -> **PASSED** (exit code 0). Only template `ApplicationTests.java` exists.
- **Database Config (`application.properties`):** Points to Supabase Sydney Session Pooler (`aws-1-ap-southeast-2.pooler.supabase.com:5432/postgres?sslmode=require`) with `spring.jpa.hibernate.ddl-auto=update`.
- **Deployment / DevOps:** No `Dockerfile`, no `docker-compose.yml`, no `.github/workflows`, no environment-based Spring profiles (`application-prod.properties`), no Flyway/Liquibase migrations, no Actuator health/monitoring endpoints.

---

## 3. WHAT EXISTS & WORKS VS. WHAT IS BROKEN / INCOMPLETE / MOCKED

### 3.1 Security Problems (CRITICAL — Immediate Blocker)
1. **Compromised Secrets in Git (`application.properties`):**
   - `spring.datasource.password` and `jwt.secret` are committed in plaintext in `ORACLE-S_PLATE_BACKEND/src/main/resources/application.properties` (commit `cf61112`). Both must be rotated and removed from tracked files and Git history.
2. **Public Admin Self-Registration (`AuthController.java`):**
   - `POST /api/auth/signup` accepts a raw `User` entity with no role allowlist. Any attacker can pass `{"role": "admin"}` and immediately receive an approved admin JWT (`status` is `"approved"` for anything other than `"seller"`).
3. **Missing Role-Based Access Control (`SecurityConfig.java` & Controllers):**
   - `SecurityConfig` only checks `.authenticated()` on non-auth routes. No `@EnableMethodSecurity` or role-based route matchers exist.
   - `UserController`: Any authenticated buyer can call `GET /api/users` (and receive BCrypt password hashes!), `PUT /api/users/{id}/role`, `PUT /api/users/{id}/approve`, `PUT /api/users/{id}/decline`, or `DELETE /api/users/{id}`.
   - `OrderController`: Any authenticated user can list all orders (`GET /api/orders`), view any buyer's orders (`GET /api/orders/user/{userId}`), mutate any order status (`PUT /api/orders/{id}/status`), or delete any order (`DELETE /api/orders/{id}`).
   - `CartController`: Any authenticated user can read, modify, or clear another user's cart (`/api/cart/{userId}`).
   - `MenuController`: `DELETE /api/menu/{id}` has no ownership or role check; `POST /api/menu` trusts client-supplied `sellerId` if non-empty and does not require `SELLER` role or `approved` status.
4. **Insecure Password Exposure:**
   - `UserController` returns raw `User` JPA entities (including `password` hash) on `GET /api/users`, `GET /api/users/{id}`, etc.
5. **Client-Trusted Pricing & Identity:**
   - `OrderController.placeOrder` trusts `totalAmount`, item `price`, and `userId` sent in the request body from the Android client instead of computing authoritative totals from database prices and extracting `userId` from `Authentication`.
6. **Android Transport & Token Security:**
   - `AppModule.kt` hardcodes `BASE_URL = "http://10.0.2.2:8080/"`.
   - `app/src/main/AndroidManifest.xml` enables `android:usesCleartextTraffic="true"` globally (including release builds).
   - `TokenManager.kt` stores JWTs and user metadata in unencrypted `SharedPreferences("oracle_prefs")`.
   - No refresh token, token revocation, or 401 expiry handling exists.
   - `CORS` allows `allowedOriginPatterns("*")` with `allowCredentials(true)`.

### 3.2 Kotlin <-> Spring Boot API Contract Mismatches (BROKEN)
| Area | Android Model / Call | Backend Entity / Controller | Impact |
| :--- | :--- | :--- | :--- |
| **User ID** | `User.uid` (`String`) | `User.id` (`String`) | `AuthController` returns `"uid"`, but `UserController` (`/api/users`, `/pending-sellers`, `/delivery`) returns `User` entity with `"id"`. Android `PendingSellersScreen`, `AllUsersScreen`, `AdminDashboardViewModel` read `user.uid` as `""` -> approve/decline/delete calls send empty ID! |
| **Order ID** | `Order.orderId` (`String`) | `Order.id` (`String`) | `OrderController` returns `Order` entity with JSON key `"id"`, so Android `Order.orderId` deserializes as `""` everywhere (Buyer history, Seller orders, Delivery orders, Admin orders). Updating status sends `/api/orders//status`! |
| **Order Seller Link** | `OrderItem.sellerId` | `Order` has no `restaurantId`/`sellerId`; `OrderItem` has `sellerId` | An order is not constrained to one restaurant/seller at DB level. `OrderRepository.findByItemsSellerId` can return duplicate `Order` rows if an order has multiple items. |
| **Cart Item IDs** | `CartItem(id, name, price, imageUrl, quantity, sellerId)` | `CartItem(id, userId, foodItemId, name, price, imageUrl, quantity, sellerId)` | Android never sends `foodItemId`. `CartController.addToCart` checks `item.getFoodItemId()`, which is `null`, so duplicate items never merge and `DetailsViewModel` passes `foodItem.id` into `CartItem.id`, which Hibernate `@GeneratedValue(UUID)` conflicts with or replaces! |
| **Order Item IDs** | `OrderItem(id, name, price, imageUrl, quantity, sellerId)` | `OrderItem(id, foodItemId, name, quantity, price, imageUrl, sellerId)` | Android omits `foodItemId` and passes `cartItem.id` as `OrderItem.id`, risking detached-entity persistence errors in Hibernate (`CascadeType.ALL`). |
| **Food Availability** | `SellerMenuScreen` has local `remember { mutableStateOf(true) }` switch | `FoodItem.java` has no `isAvailable` field, no `restaurantId` | Toggling dish availability does nothing and resets on recomposition. |
| **Seller Signup Role** | `SellerAuthViewModel` sends `"seller_pending"` | `AuthController` checks `"seller".equals(role)` | Seller signup via Seller app creates an `"approved"` user with role `"seller_pending"` instead of pending `"seller"`! |
| **Mock Residue** | `MockOracleApiService.kt` exists in `main` source set | N/A | Still compiled into release/debug APKs (currently unused by `AppModule`, but present in `main`). |

### 3.3 Broken / Incomplete / Mocked Application Workflows
1. **Authentication Flow Broken / Bypassed:**
   - `LoginViewModel` (`Buyer`) and `DeliveryAuthViewModel` (`Delivery`) invoke `authUseCases.signupUser(...)` which returns a cold `Flow<Result<Any>>` without `.collect {}` — **signup network request never executes**!
   - `SellerAuthViewModel` collects `signupUser` but emits `AuthSuccess` unconditionally (`result.let { ... }`) even when `Result.failure` is emitted.
   - `SellerNavGraph`, `DeliveryNavGraph`, and `AdminNavGraph` start directly on `*_dashboard` instead of `splash` / `*_login`, bypassing authentication completely.
   - `AuthViewModel.kt` contains stub `TODO` placeholders.
2. **Single-Restaurant Ownership & Multi-Outlet Model Missing:**
   - No `Restaurant` entity exists in backend or Android models. `FoodItem` links to `sellerId` directly, violating the requirement that a seller can own multiple restaurants and food items belong to `restaurantId`.
   - `SellerDashboardViewModel` hardcodes 3 fake `RestaurantBranch` entries (`Italian Bistro` in Gangrar, Chittorgarh, Udaipur). Switching branches calls `getOrdersBySeller("rest-1")` which mismatches the seller's real UUID.
   - `SellerDashboardViewModel` toggle `toggleOnlineStatus()` only flips local UI boolean; no backend API call exists.
3. **Single-Restaurant Cart Rule Missing:**
   - Neither `CartController` nor `CartViewModel` / `DetailsViewModel` enforces single-restaurant cart validation or shows the required confirmation dialog (`"Your cart already contains items from another restaurant. Clear your existing cart and add this item?"`).
4. **Checkout & Order State Machine Incomplete:**
   - `CheckoutViewModel` never loads `cartItems` or `totalAmount` into `CheckoutState` on init, so `CheckoutScreen` displays an empty Order Summary and `$0.00` (and mixes `$` in Buyer UI with `₹` in Seller/Delivery/Admin UIs).
   - No idempotency key, no server-side price/tax/delivery-fee calculation, no address book / city association.
   - Status strings are inconsistent across layers (`"Pending"`, `"Assigned"`, `"Accepted"`, `"Preparing"`, `"Ready"`, `"Ready for Pickup"`, `"Picked Up"`, `"In Transit"`, `"Out for Delivery"`, `"Arrived at Destination"`, `"Delivered"`, `"Cancelled"`), with zero backend state-transition validation or `order_status_history`.
5. **Delivery Dispatch & GPS Tracking Simulated:**
   - No automatic 5 KM radius dispatch, distance sorting, timed offer expiration, concurrency lock (`SELECT FOR UPDATE` / optimistic locking), or admin reassignment.
   - `DeliveryRepositoryImpl.getReadyForPickupOrders()` broadcasts all `"Ready for Pickup"` orders to every driver, and `acceptOrder` sends a plain `PUT /api/orders/{id}/status` with no concurrency guard against two drivers accepting simultaneously.
   - `DeliveryMapScreen` hardcodes Sydney coordinates (`-33.8650, 151.2050` -> `-33.8688, 151.2093`). No `FusedLocationProviderClient` or foreground location service is implemented anywhere despite dependencies being declared.
   - Buyer `OrderTrackingScreen` runs a local `while(true) { delay(3000) ... }` loop moving a marker in Sydney instead of reading real driver coordinates from the backend.
6. **Hardcoded Stats, Finance & Empty Callbacks:**
   - `SellerDashboardViewModel`: hardcodes `sellerName = "Aditya Mishra"`, `todayOrdersCount = 28`, `todayRevenue = 4250.0`, `grossOrderValue = 32450.0`, `platformCommission = 4867.5`, `netEarnings = 27582.5`, `pendingSettlement = 3450.0`.
   - `SellerEarningsScreen`: hardcodes `"HDFC Bank •••• 8912"` and fake settlement records (`STLN-8012`, etc.).
   - `DeliveryDashboardViewModel`: hardcodes `todayDeliveriesCount` (`.coerceAtLeast(12)`), `todayEarnings = 850.0`, `totalEarnings = 12450.0`, `pendingPayout = 1500.0`, `cashCollectedToday = 1850.0`.
   - `DeliveryEarningsScreen`: hardcodes `transactions` list and has empty `onClick = { /* Request Withdrawal */ }`.
   - `AdminDashboardViewModel`: coerces counts (`coerceAtLeast(12450)`, `850`, `125`), hardcodes `totalRevenue = 250000.0`, `cities`, `platformCommission = 37500.0`, `pendingSellerSettlements = 182500.0`.
   - `AdminFinanceScreen`: hardcodes `"₹2,50,000"`, payouts list, and empty `onClick = { /* Approve Payout */ }`.
   - `AdminCityManagementScreen`: FAB `onClick = { /* Add New City */ }` is empty; cities are hardcoded in ViewModel.
   - `AdminDashboardScreen`, `SellerDashboardScreen`, `DeliveryDashboardScreen`: Notification bell `onClick` handlers are empty.
7. **Error Swallowing in Repositories:**
   - `CartRepositoryImpl`, `OrderRepositoryImpl`, `DeliveryRepositoryImpl`, `HistoryRepositoryImpl`, `UserRepositoryImpl`, `DetailsRepositoryImpl`, and `ReviewRepositoryImpl` catch exceptions and emit `emptyList()` or `null`, hiding network/auth failures as empty states.
8. **Payments, Real-Time & Cities Missing:**
   - Razorpay checkout, signature verification, webhooks, refunds, seller settlements, RazorpayX payouts, and ledger tables do not exist.
   - WebSockets, transactional outbox, Redis, and FCM token registration/push notifications do not exist (`google-services.json` exists in `app/` without the `google-services` plugin applied in `app/build.gradle.kts`, and Firebase dependencies are not configured).

---

## 4. PRIORITIZED REMEDIATION ROADMAP

1. **Phase 1 — Final Architecture & Contracts:** Author `SYSTEM_ARCHITECTURE.md`, `DATABASE_ARCHITECTURE.md` (with ER diagram), `API_CONTRACT.md`, `SECURITY_ARCHITECTURE.md`, `REALTIME_ARCHITECTURE.md`, and `DEPLOYMENT_ARCHITECTURE.md`.
2. **Phase 2 — Security & Database Foundation:** Rotate exposed credentials, remove secrets from git, introduce Flyway migrations & new relational schema (`restaurants`, `cities`, `user_roles`, `delivery_assignments`, `payments`, `financial_ledger`, etc.) while preserving existing data, enforce RBAC/ownership in Spring Security, fix DTOs & `TokenManager`/`BuildConfig` URLs.
3. **Phase 3 — Core COD Business Workflow:** Fix auth flows & flavor start destinations, implement multi-restaurant seller ownership, single-restaurant cart rule, server-side checkout pricing + idempotency, strict order state machine, and concurrency-safe delivery assignment for end-to-end COD.
4. **Phase 4 — Real-Time & GPS:** Implement `FusedLocationProviderClient` foreground tracking, WebSocket authenticated topics, transactional outbox + FCM, and live tracking in Buyer & Admin apps.
5. **Phase 5 — Razorpay & Finance:** Server-controlled Razorpay orders/webhooks, refunds, COD reconciliation, financial ledger, and settlement/payout workflows.
6. **Phase 6 — Admin Operations & Analytics:** Real server-backed metrics, manual dispatch/reassignment, city/zone activation, support tickets, audit logs.
7. **Phase 7 — Production Hardening:** Unit/integration/concurrency tests, HTTPS deployment, Docker/CI workflows, and release verification.
