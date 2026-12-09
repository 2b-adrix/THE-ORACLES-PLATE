# THE ORACLE'S PLATE — Feature Status Matrix (Integration & Production Readiness)

**Date:** 2026-12-10  
**Android Branch:** `integration/production-readiness` (merged `origin/main` + `origin/security/p0-remediation`)  
**Backend Branch:** `integration/production-readiness` (merged `origin/main` + `origin/security/p0-remediation`)  
**Status Legend (Strict):** `VERIFIED` | `PARTIALLY IMPLEMENTED` | `UI ONLY` | `MOCK` | `BROKEN` | `NOT VERIFIED` | `MISSING`

---

## 1. Platform Core & Security

| Feature | Status | Evidence & Notes |
|---|---|---|
| Local Repo Reconciliation (`integration/production-readiness`) | `VERIFIED` | Created from `origin/main` and merged `origin/security/p0-remediation` (`--no-ff`) in both repos; remote `main` untouched. |
| Backend Production Fail-Fast Startup Guard | `VERIFIED` | `ProductionConfigValidator` + `ProductionConfigValidatorTest` (5/5 tests pass) + real PostgreSQL 16 Docker boot check failed fast on missing `JWT_SECRET` and succeeded (`{"status":"UP"}`) when configured. |
| Flyway Migrations (`V1`–`V8`, 37 PostgreSQL tables) | `VERIFIED` | Validated cleanly on empty PostgreSQL 16 (`FLYWAY_BASELINE_ON_MIGRATE=false`) via `oracle-e2e-pg` (`\dt` returned 37 tables) and 42/42 Maven tests (`clean package`). |
| JWT Auth & Refresh Tokens (`/api/v1/auth/*`) | `VERIFIED` | Real login executed across all 4 apps (`admin`, `seller`, `delivery`, `buyer`) + `Phase6AuthLifecycleIntegrationTest` + encrypted `TokenManager` unit tests (`TokenManagerSecurityTest`). |
| Encrypted Token Storage (`EncryptedSharedPreferences`) | `VERIFIED` | `TokenManager.kt` uses AES256-GCM/SIV with volatile in-memory fallback (no plaintext disk fallback); `TokenManagerSecurityTest` passes. |
| Release HTTPS Base URL Enforcement | `VERIFIED` | `AppModule.kt` fails fast if `!BuildConfig.DEBUG` and `API_BASE_URL` does not start with `https://`; release `network_security_config.xml` sets `cleartextTrafficPermitted="false"`. |
| Git History Secret Remediation | `PARTIALLY IMPLEMENTED` | `HEAD` is clean (`JWT_SECRET` fallback removed in `bd496d6`), but git history still contains old Cloudinary URL (Android, 13 commits) and old DB/JWT strings (Backend, `5cd158f`, `cf61112`, `35e186e`) requiring secret rotation + optional history scrub. |

---

## 2. End-to-End Application Workflows

| Feature | Status | Evidence & Notes |
|---|---|---|
| Seller & Delivery Self-Registration + Admin KYC Approval | `VERIFIED` | Executed on Pixel 6 Pro emulator + PG 16: `Spice Kitchen` (`seller-e2e@oraclesplate.com`) & `Rapid Rider` (`delivery-e2e@oraclesplate.com`) registered (`200 OK`, `PENDING`), approved in Admin UI (`02_admin_pending_seller.png`, `03_admin_delivery_kyc_approved.png`), and logged in. *UX quirk noted: after 200 OK signup, Buyer/Seller/Delivery screens remained on signup until user tapped Login link.* |
| Buyer Registration & City Menu Browsing | `VERIFIED` | Executed on Pixel 6 Pro + PG 16: `Buyer E2E` registered (`200 OK`, `approved`), logged in, viewed `Spice Oracle Bistro` & `Paneer Tikka Masala` (₹280.00) in `Chittorgarh` (`07_buyer_home_menu.png`). |
| Seller Restaurant Creation, Admin Approval, Online Toggle & Menu CRUD | `VERIFIED` | `Spice Oracle Bistro` created via Seller UI, approved in Admin UI, toggled `RESTAURANT IS ONLINE` (`04_seller_restaurant_online.png`), dish `Paneer Tikka Masala` added (`05_seller_menu_item.png`, persisted in `food_items`). |
| Cart & Cash on Delivery (COD) Order Placement | `VERIFIED` | Added `Paneer Tikka Masala`, entered address `Fort Road, Chittorgarh`, verified Razorpay disabled as `UNCONFIGURED`, placed COD order `OP-222726-FDE172` for `₹319.00` (`08_buyer_checkout_order.png`, `orders` row persisted). |
| Seller Order State Machine (`AWAITING_SELLER` → `ACCEPTED` → `PREPARING` → `READY_FOR_PICKUP`) | `VERIFIED` | Executed end-to-end in Seller UI (`10_seller_order_lifecycle.png`); 7 rows logged in `order_status_history`, dispatch offer `OFFER #1` created in `delivery_assignments`. |
| Delivery Dispatch Offer, Pickup & OTP + COD Handoff | `VERIFIED` | `Rapid Rider` set city `Chittorgarh`, went `ONLINE • LIVE GPS` (`06_delivery_online.png`), accepted `OFFER #1`, confirmed pickup (`OUT FOR DELIVERY`), verified Buyer OTP `112515` (`09b_buyer_live_tracking_otp.png`, `11a_delivery_otp_dialog.png`), marked `DELIVERED` (`11_delivery_complete.png`). |
| Financial Ledger & Outbox Events | `VERIFIED` | PG 16 verified 5 balanced `financial_ledger` rows (`319.00` collection/debit, `42.00` commission, `252.00` seller, `25.00` delivery), `payments.status=CAPTURED`, `8/8` `outbox_events` `PUBLISHED` (`retry_count=0`), Admin UI shows `₹319` sales / `₹42.00` commission (`12_admin_order_finance.png`, `12b_admin_finance_ledger.png`). |
| Real-Time WebSocket / Polling Order Tracking & OSM Map | `VERIFIED` | Buyer `OrderTrackingScreen` connected live (`Live tracking connected` / `Syncing via polling`), updated status from `AWAITING SELLER` to `OUT FOR DELIVERY` with live driver `Rapid Rider` and OTP (`09_buyer_order_tracking.png`, `09b_buyer_live_tracking_otp.png`). |

---

## 3. External Integrations, Deployment & Play Store Readiness

| Feature | Status | Evidence & Notes |
|---|---|---|
| Online Payments (Razorpay Checkout, Webhooks, Route, RazorpayX) | `PARTIALLY IMPLEMENTED` | Code & integration tests (`Phase5PaymentsAndFinanceIntegrationTest`) implemented; live gateway keys disabled in E2E/prod-without-keys (`Razorpay: OFF`, checkout radio honestly disabled as `UNCONFIGURED`). Real merchant credentials not yet tested. |
| Firebase Cloud Messaging (FCM) & Crashlytics | `PARTIALLY IMPLEMENTED` | Backend `FcmPushService` + Android `PushNotificationManager` implemented; `app/google-services.json` currently contains only `com.example.theoraclesplate` (missing `.buyer`, `.seller`, `.delivery`, `.admin` flavor clients so Gradle disables GMS/Crashlytics plugins and `FIREBASE_CONFIGURED=false`). |
| Supabase Storage Media Upload | `PARTIALLY IMPLEMENTED` | Backend `MediaStorageService` supports `local` and `supabase` (`render.yaml`); E2E verified `local` mode (`APP_MEDIA_PROVIDER=local`), live Supabase Storage bucket upload not run with live credentials. |
| Google Sign-In (`GOOGLE_SIGN_IN_ENABLED`) | `PARTIALLY IMPLEMENTED` | Backend `GoogleTokenVerifierService` + tests implemented; Android release builds default `GOOGLE_SIGN_IN_ENABLED=false` (hidden cleanly unless enabled with client ID). |
| Password Reset / Email Verification SMTP Delivery | `PARTIALLY IMPLEMENTED` | Backend tokens, rate limits, and endpoints tested (`Phase6AuthLifecycleIntegrationTest`); SMTP disabled in local E2E (`APP_MAIL_ENABLED=false`, logged dispatch skipped). |
| Privacy Policy, Terms & Public Account Deletion | `VERIFIED` | `PublicPagesController` serves `/legal/privacy-policy`, `/legal/terms`, `/account-deletion`; in-app deletion tested in `Phase6AuthLifecycleIntegrationTest`; Play Store `docs/play-store/` matrices & listings present. |
| Render Cloud Staging Deployment & Custom Domain (`api.oraclesplate.com`) | `NOT VERIFIED` | HTTP probe to `https://oracle-s-plate-backend.onrender.com/actuator/health` timed out (20s); `https://api.oraclesplate.com/actuator/health` failed DNS resolution. Render dashboard env vars and custom DNS must be configured/verified manually. |
| Play Store Release Bundles & Signing | `PARTIALLY IMPLEMENTED` | Unsigned release AABs built cleanly with R8 + `lintVital*` enabled for `buyer` (10.79 MB), `seller` (10.56 MB), and `delivery` (10.33 MB); upload keystore (`keystore.properties` / `ORACLE_KEYSTORE_*`) & Play Console graphic assets not yet supplied. |
