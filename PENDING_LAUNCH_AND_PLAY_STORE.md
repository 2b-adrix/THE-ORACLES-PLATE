# Pending Launch & Google Play Store Tasks

**Branch:** `integration/production-readiness`  
**Status:** Phases 1–5 Complete (Staging Verified End-to-End); Phase 6.1 Keystore Generated Locally; Play Store Submission & Production Cutover Intentionally Deferred for Future Release.

---

## 1. Completed & Verified on Staging
- **Backend (`ORACLE-S_PLATE_BACKEND`):** Spring Boot deployed on Render (`https://oracle-s-plate-backend.onrender.com`), connected to Supabase PostgreSQL (`ap-southeast-2`) with Flyway `V1`–`V8`, Hibernate `ddl-auto=validate`, Supabase Storage (`menu-media`), and Firebase Cloud Messaging (FCM).
- **Android Apps (`THE-ORACLES-PLATE`):** All 4 flavors (`com.oraclesplate.buyer`, `com.oraclesplate.seller`, `com.oraclesplate.delivery`, `com.oraclesplate.admin`) configured with `com.oraclesplate.*` package IDs, Firebase (`google-services.json`), and Crashlytics.
- **Full 4-App Live E2E Verified (Moto G64 5G):**
  - Admin approval of Seller, Restaurant, and Delivery KYC
  - Seller restaurant online toggle + Supabase Storage dish image upload + menu creation
  - Delivery live GPS foreground service + online dispatch flow + Admin manual driver assignment fallback
  - Buyer cart, authoritative checkout quote (`COD`), order creation, live order tracking + 6-digit handoff OTP
  - Delivery pickup confirmation + OTP handoff completion (`DELIVERED`)
  - 3-way immutable financial ledger reconciliation (Buyer total = Seller net + Platform commission + Delivery earning)
  - Buyer in-app `Profile → Delete Account` (`POST /api/v1/account/delete` → `200 OK`) & public `/account-deletion` web portal (`200 OK`)
  - Staging test data cleaned from Supabase PostgreSQL (seeded cities & admin account preserved).

---

## 2. Local Release Signing Keystore (Already Generated — Do Not Commit)
Generated locally and excluded via `.gitignore`:
- **Keystore file:** `upload-keystore.jks` (`PKCS12`, 2048-bit RSA, `SHA384withRSA`, alias `upload`, valid until Apr 27, 2054)
- **Signing properties:** `keystore.properties` (configured for `app/build.gradle.kts`)
- **Public Upload Certificate Fingerprints:**
  - **SHA-1:** `52:C1:A3:4A:9D:4D:BE:D8:94:EC:9C:F0:35:D5:4B:AE:88:91:3C:26`
  - **SHA-256:** `C2:D0:1B:A8:18:25:39:35:56:90:0C:3F:C4:02:D9:79:37:6F:DA:6E:A9:71:44:F5:7D:76:8E:24:F6:35:B2:DE`

> **Action before building in the future:** Back up `upload-keystore.jks` and `keystore.properties` safely offline. If switching machines, copy both files locally (or provide `ORACLE_KEYSTORE_PATH`, `ORACLE_KEYSTORE_PASSWORD`, `ORACLE_KEY_ALIAS`, `ORACLE_KEY_PASSWORD` env vars).

---

## 3. Pending Phase 6 — Google Play Store Preparation (Deferred)
When ready to publish `buyer`, `seller`, and `delivery` (`admin` stays internal-only):
1. **Replace Domain Placeholders in Store Docs:**
   - Replace `<PUBLIC_BACKEND_BASE_URL>` and `<YOUR_PROD_DOMAIN>` in:
     - `docs/play-store/PRIVACY_POLICY.md`
     - `docs/play-store/TERMS_AND_CONDITIONS.md`
     - `docs/play-store/DATA_SAFETY_MATRICES.md`
2. **Register Release Fingerprints in Firebase:**
   - Add the upload key SHA-1 / SHA-256 (and Play App Signing SHA-1 / SHA-256 after Play Console enrollment) to Firebase Project `the-oracle-s-plate`.
   - Re-download `app/google-services.json` if Google Sign-In (`ORACLE_GOOGLE_SIGN_IN_ENABLED=true`) is enabled for release.
3. **Build Signed Release Artifacts:**
   - Public Play Store bundles (`.aab`):
     ```powershell
     .\gradlew.bat bundleBuyerRelease bundleSellerRelease bundleDeliveryRelease -PORACLE_API_BASE_URL_RELEASE=https://api.oraclesplate.com/
     ```
   - Internal Admin APK:
     ```powershell
     .\gradlew.bat assembleAdminRelease -PORACLE_API_BASE_URL_RELEASE=https://api.oraclesplate.com/
     ```
   - *(Or pass `https://oracle-s-plate-backend.onrender.com/` if testing before custom DNS is configured.)*
4. **Play Console Store Assets & Declarations** (see `docs/play-store/PLAY_STORE_LISTINGS_AND_TESTING_GUIDE.md`):
   - `512 × 512 px` icon, `1024 × 500 px` feature graphic, and 2–8 phone screenshots per published app (`buyer`, `seller`, `delivery`).
   - Delivery `FOREGROUND_SERVICE_LOCATION` declaration + screencast video showing prominent disclosure, online toggle, persistent notification, and going offline.
   - App Access demo reviewer credentials + Data Safety form submission (`docs/play-store/DATA_SAFETY_MATRICES.md`).
   - Closed Testing track with >= 12 opted-in testers for 14 consecutive days (if using a personal Play Developer account).

---

## 4. Pending Phase 7 — Production Infrastructure & Cutover (Deferred)
1. **Render Upgrade & Custom Domain:**
   - Upgrade Render web service from `Free` to `Starter` (prevents 50s+ cold-start spin-downs).
   - Configure custom domain (`https://api.oraclesplate.com`), `APP_PUBLIC_BASE_URL`, and `CORS_ALLOWED_ORIGINS`.
2. **Database Backups:**
   - Enable Supabase scheduled daily backups / Point-in-Time Recovery (PITR).
3. **Optional Services Deferred During Staging:**
   - **Razorpay Live Payments & Payouts:** Configure `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`, `RAZORPAY_ENABLED=true` (and Route / RazorpayX keys if automated settlements/payouts are enabled).
   - **Transactional Email (SMTP):** Configure `SPRING_MAIL_*` variables for password-reset and email-verification emails.
4. **Final Branch Merge:**
   - Merge `integration/production-readiness` → `main` in both `ORACLE-S_PLATE_BACKEND` and `THE-ORACLES-PLATE` and run a final production smoke test.

---

## 5. Non-Blocking UX / Performance Polish Backlog (Optional Before Launch)
Findings observed during Phase 5 physical-device E2E testing:
1. **Background-Resume Stale State (Seller & Delivery):** Resuming after backend sleep briefly showed default/empty state until manual refresh.
2. **`DeliveryOrderDetailsScreen.kt` Isolated Refresh:** Briefly displays `"Assignment details not found."` while loading and keeps `READY FOR PICKUP` visible after pickup until navigating back.
3. **Admin Dashboard Request Storm:** Navigating tabs triggers repeated sequential `refreshAll()` API calls, causing transient `0` counts / loading spinners.
4. **Duplicate Foreground Network Calls:** Duplicate `/api/v1/notifications/fcm-token` and `GET` calls occur on app foreground resume.
5. **Compose `AlertDialog` + Open Keyboard:** Tapping dialog confirm actions while IME is open can be consumed by keyboard dismissal.
