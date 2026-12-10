# THE ORACLE'S PLATE — Live Environment Verification & Defect Report

**Date:** 2026-12-10  
**Android Branch:** `integration/production-readiness` (base `df5f2d6` + uncommitted Signup & Auth reliability fixes)  
**Backend Branch:** `integration/production-readiness` (`1fc30d9`)  
**Live Render URL Probed:** `https://oracle-s-plate-backend.onrender.com`  

---

## 1. Executive Summary & Live Infrastructure Status

| Component | Status | Verified Findings & Evidence |
|---|---|---|
| Live Render Service (`https://oracle-s-plate-backend.onrender.com`) | `MISCONFIGURED` | Service IS deployed and reachable over HTTPS (Google Trust Services TLS `CN=onrender.com`), returning `200 OK` on `/actuator/health`, `/api/v1/cities/active`, `/api/v1/restaurants`, and `/api/menu`. However, it is currently running **`origin/main` (`35e186e`)** on the **Free plan** (`90.8s–110.7s+` cold starts) with **ephemeral H2 in-memory DB** instead of Supabase PostgreSQL. |
| Supabase PostgreSQL Persistence on Live Render | `MISCONFIGURED` | Read-only probe at `21:27:20Z` and again after spin-down at `21:51:40Z` showed `city-chittorgarh` `createdAt` reset to the container's fresh boot timestamp (`2026-12-09T21:27:20.194935Z` -> `2026-12-09T21:51:40.812623Z`), proving `origin/main` is falling back to `jdbc:h2:mem:devdb` because `SPRING_DATASOURCE_URL` / `SPRING_PROFILES_ACTIVE=prod` is unset on Render. |
| Hardened Backend Features on Live Render (`/legal/*`, `/account-deletion`, `V8`, `SupabaseMediaStorageProvider`, `ProductionConfigValidator`, `RateLimitInterceptor`) | `NOT DEPLOYED` | `/legal/privacy-policy`, `/account-deletion`, and `/api/v1/payments/config` all returned `401 Unauthorized` on live Render because `integration/production-readiness` (`1fc30d9`) has not been deployed to Render yet. |
| Custom Production Domain (`https://api.oraclesplate.com`) | `MISCONFIGURED` | DNS lookup (`Resolve-DnsName api.oraclesplate.com`) failed (`DNS name does not exist`). Android release builds default to `https://api.oraclesplate.com/` unless `-PORACLE_ENV=staging -PORACLE_API_BASE_URL_STAGING=https://oracle-s-plate-backend.onrender.com/` or `-PORACLE_API_BASE_URL_RELEASE=...` is supplied. |
| Android Staging BuildConfig Wiring (4 Flavors) | `VERIFIED` | Verified `generateBuyerDebugBuildConfig`, `generateSellerDebugBuildConfig`, `generateDeliveryDebugBuildConfig`, and `generateAdminDebugBuildConfig` with `-PORACLE_ENV=staging -PORACLE_API_BASE_URL_STAGING=https://oracle-s-plate-backend.onrender.com/` generate `BuildConfig.API_BASE_URL = "https://oracle-s-plate-backend.onrender.com/"`. |
| Android Signup & Auth Navigation Fix (4 Flavors) | `VERIFIED` (Unit Tests) | Fixed silent event loss (`MutableSharedFlow` -> `Channel(Channel.BUFFERED)`), `Dispatchers.IO` execution, nullable `AuthResponse` Gson safety, `TokenAuthenticator` null-safe getters, double-tap/validation guards, and post-signup back-stack clearing across `buyer`, `seller`, `delivery`, and `admin`. All 4 flavors passed (`83` total unit tests). |
| Supabase Storage (`menu-media`), Razorpay Live Keys, SMTP, Google Sign-In | `NOT VERIFIED` | Cannot test against live Render until `integration/production-readiness` is deployed on Render with an isolated staging Supabase DB/Storage bucket and service env vars. |
| Firebase FCM & Crashlytics | `MISCONFIGURED` | `app/google-services.json` (project `the-oracle-s-plate`) only contains `com.example.theoraclesplate`; missing `.buyer`, `.seller`, `.delivery`, and `.admin` flavor clients (`BuildConfig.FIREBASE_CONFIGURED == false`). |
| Live Staging E2E (Stages A–F on Render + Supabase) | `NOT VERIFIED` (Blocked) | Halted before mutating writes because Render currently runs `origin/main` (ephemeral H2) and DB/Storage isolation on Render has not been confirmed. |
| Physical Android Device QA | `NOT VERIFIED` | `adb devices -l` returned 0 connected physical devices or emulators. |

---

## 2. Critical Infrastructure Findings (Forensic Evidence)

See redacted raw probe output: [`docs/evidence/live-staging/render-readonly-probe.txt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/docs/evidence/live-staging/render-readonly-probe.txt).

1. **Why Earlier Health Check Timed Out (And Why Mobile Clients Would Time Out):**
   - The Render service hostname is `oracle-s-plate-backend.onrender.com` (not `oracles-plate-backend.onrender.com`, which returns `404`).
   - Because Render is on the Free tier, it spins down after ~15 minutes of inactivity and takes **~90–110+ seconds** to cold-start (`/actuator/health` took `92,142 ms` in Session 1 and timed out at `110,696 ms` in Session 2 before warming at `/api/v1/cities/active` in `90,830 ms`; once warm, responses take `399–988 ms`).
   - Android's `AppModule.kt` configures OkHttp timeouts at `30s` (and `TokenAuthenticator.kt` at `15s`). Any mobile request hitting a sleeping Free instance fails with `SocketTimeoutException`. Moving Render to `plan: starter` (always-on, already configured in backend `render.yaml`) eliminates spin-down.
2. **Proof of Ephemeral H2 Database on Live Render:**
   - `V2__identity_roles_and_cities.sql` inserts `city-chittorgarh` with `created_at DEFAULT CURRENT_TIMESTAMP` only when Flyway initializes an empty database.
   - In Session 1 (`21:27 UTC`), `city-chittorgarh` returned `"createdAt": "2026-12-09T21:27:20.194935Z"`.
   - After spin-down in Session 2 (`21:51 UTC`), `city-chittorgarh` returned `"createdAt": "2026-12-09T21:51:40.812623Z"`, and `/api/v1/restaurants` returned `[]`.
   - This proves `origin/main` on Render is running `jdbc:h2:mem:devdb` (`SPRING_DATASOURCE_URL` unset) and losing all data on every sleep/restart.
3. **Proof of Branch Mismatch (`origin/main` vs `integration/production-readiness`):**
   - `GET /legal/privacy-policy` and `GET /account-deletion` return `401 Unauthorized` on live Render because `PublicPagesController` and its `SecurityConfig` `permitAll()` rules exist only on `integration/production-readiness` (`1fc30d9`), not `origin/main` (`35e186e`).
   - Deploying `integration/production-readiness` with `SPRING_PROFILES_ACTIVE=prod` activates `ProductionConfigValidator`, which refuses to boot with H2, fallback JWT secret, wildcard CORS (`*`), or `APP_MEDIA_PROVIDER=local`.

---

## 3. Android Fixes Completed & Verified

### Root Causes of Signup / Auth Navigation Failures
1. **Dropped Navigation Events:** `LoginViewModel`, `SellerAuthViewModel`, `DeliveryAuthViewModel`, and `AdminAuthViewModel` used `MutableSharedFlow()` (zero replay/buffer) with `collectLatest`, allowing rapid coroutine emissions or recompositions to drop `SignupSuccess` / `AuthSuccess` events. Replaced with `Channel<UiEvent>(Channel.BUFFERED)` + `receiveAsFlow()` collected inside `LaunchedEffect(viewModel)`.
2. **Main-Thread Network & Incomplete Session Persistence:** `AuthRepositoryImpl` now runs `signup` and `loginWithGoogle` on `Dispatchers.IO`, uses unified `persistSession(...)`, and parses backend JSON `message` errors cleanly on `HttpException`.
3. **Buyer Post-Signup Dead-End & Back-Stack Bugs:** Buyer `SignUpScreen` previously navigated back to Login even though `AuthRepositoryImpl` already persisted the Buyer JWT session. Buyer `SignupSuccess` now navigates directly to `"home"` with `popUpTo(0) { inclusive = true }`. `SellerSignupScreen` and `DeliverySignupScreen` clear back to `<flavor>_login` on `PendingApproval` and clear the auth stack (`popUpTo(0)`) on `AuthSuccess`.
4. **Null-Safe `AuthResponse` & `TokenAuthenticator`:** Made `AuthResponse` Gson fields nullable with `safe*()` accessors and updated `TokenAuthenticator` to use `safeRefreshToken()` and `safeRoles()`.

### Modified / Added Files
- [`AuthResponse.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/main/java/com/example/theoraclesplate/model/AuthResponse.kt)
- [`TokenAuthenticator.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/main/java/com/example/theoraclesplate/data/remote/TokenAuthenticator.kt)
- [`AuthRepositoryImpl.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/main/java/com/example/theoraclesplate/data/repository/AuthRepositoryImpl.kt)
- [`LoginViewModel.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/main/java/com/example/theoraclesplate/ui/auth/viewmodel/LoginViewModel.kt), [`SellerAuthViewModel.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/seller/java/com/example/theoraclesplate/ui/auth/viewmodel/SellerAuthViewModel.kt), [`DeliveryAuthViewModel.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/delivery/java/com/example/theoraclesplate/ui/auth/viewmodel/DeliveryAuthViewModel.kt), [`AdminAuthViewModel.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/admin/java/com/example/theoraclesplate/ui/auth/viewmodel/AdminAuthViewModel.kt)
- [`SignUpScreen.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/buyer/java/com/example/theoraclesplate/ui/auth/SignUpScreen.kt), [`LoginScreen.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/buyer/java/com/example/theoraclesplate/ui/auth/LoginScreen.kt), [`SellerSignupScreen.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/seller/java/com/example/theoraclesplate/ui/auth/presentation/SellerSignupScreen.kt), [`SellerLoginScreen.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/seller/java/com/example/theoraclesplate/ui/auth/presentation/SellerLoginScreen.kt), [`DeliverySignupScreen.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/delivery/java/com/example/theoraclesplate/ui/auth/presentation/DeliverySignupScreen.kt), [`DeliveryLoginScreen.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/delivery/java/com/example/theoraclesplate/ui/auth/presentation/DeliveryLoginScreen.kt), [`AdminLoginScreen.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/admin/java/com/example/theoraclesplate/ui/auth/presentation/AdminLoginScreen.kt)
- Tests: [`AuthViewModelsTest.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/test/java/com/example/theoraclesplate/AuthViewModelsTest.kt), [`SellerAuthViewModelTest.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/testSeller/java/com/example/theoraclesplate/SellerAuthViewModelTest.kt), [`DeliveryAuthViewModelTest.kt`](file:///C:/Users/vadit/OneDrive/Desktop/Remote-Patient-Monitor/THE-ORACLES-PLATE/app/src/testDelivery/java/com/example/theoraclesplate/DeliveryAuthViewModelTest.kt)

### Regression Test Results (Android)
- Command: `.\gradlew.bat testBuyerDebugUnitTest testSellerDebugUnitTest testDeliveryDebugUnitTest testAdminDebugUnitTest --no-daemon`
- Result: **`BUILD SUCCESSFUL`** — **83 unit tests passed** (`buyer`: 23, `seller`: 21, `delivery`: 20, `admin`: 19).

---

## 4. Exact Manual Actions Required Before Live Staging E2E & Play Store Release

1. **Deploy Hardened Backend to Staging/Render (`integration/production-readiness`):**
   - Push `integration/production-readiness` to GitHub (or create a dedicated staging Render Web Service pointing to `integration/production-readiness`) and ensure `plan: starter` (always-on, no cold-start sleeps).
   - Set Render environment variables: `SPRING_PROFILES_ACTIVE=prod`, `SPRING_DATASOURCE_URL` (isolated **staging** Supabase PostgreSQL JDBC URL — **never** test E2E writes against production DB), `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET` (32+ bytes, rotated), `CORS_ALLOWED_ORIGINS` (explicit origins, no `*`), `APP_MEDIA_PROVIDER=supabase`, `APP_MEDIA_SUPABASE_URL`, `APP_MEDIA_SUPABASE_SERVICE_ROLE_KEY`, `APP_MEDIA_SUPABASE_BUCKET=menu-media`.
   - Ensure Supabase Storage bucket `menu-media` exists in the staging Supabase project (public read for menu images or signed URLs as configured in `SupabaseMediaStorageProvider`).
2. **Optional External Integrations (Needed for Full Feature Activation):**
   - **Firebase (`google-services.json` + Backend Service Account):** Register all 4 Android package IDs (`com.example.theoraclesplate.buyer`, `.seller`, `.delivery`, `.admin`) in Firebase project `the-oracle-s-plate`, download updated `app/google-services.json`, and set `FIREBASE_SERVICE_ACCOUNT_JSON` on Render.
   - **Razorpay:** Set `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET` on Render and point Razorpay webhook to `/api/v1/payments/webhook/razorpay`.
   - **SMTP Email:** Set `APP_MAIL_ENABLED=true`, `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT=587`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `APP_MAIL_FROM`.
   - **Custom API Domain:** Create DNS CNAME/A record for `api.oraclesplate.com` pointing to Render and enable TLS in Render Custom Domains (or pass `-PORACLE_API_BASE_URL_RELEASE=...` when building Play Store AABs).
3. **Physical Device QA Connection:**
   - Enable **Developer Options → USB Debugging** on an Android phone, connect via USB, accept the RSA fingerprint prompt, and verify `adb devices -l` lists the device before installing staging APKs built with `-PORACLE_ENV=staging -PORACLE_API_BASE_URL_STAGING=https://oracle-s-plate-backend.onrender.com/`.
