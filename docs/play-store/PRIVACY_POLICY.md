# Privacy Policy — The Oracle's Plate

**Effective Date:** December 2026  
**Controller / Developer:** The Oracle's Plate  
**Apps Covered:**
- **THE ORACLE'S PLATE** (`com.example.theoraclesplate.buyer`)
- **Oracle's Plate Seller** (`com.example.theoraclesplate.seller`)
- **Oracle's Plate Delivery** (`com.example.theoraclesplate.delivery`)

**Public Web Endpoints (served by the production backend):**
- Privacy Policy: `<PUBLIC_BACKEND_BASE_URL>/legal/privacy-policy`
- Terms & Conditions: `<PUBLIC_BACKEND_BASE_URL>/legal/terms`
- Account Deletion Portal: `<PUBLIC_BACKEND_BASE_URL>/account-deletion`

---

## 1. Information We Collect

### A. Account & Identity Information
- Name, email address, phone number, role selection (`BUYER`, `SELLER`, `DELIVERY`), and hashed password credentials.
- For **Seller** partners: restaurant/business name, restaurant address, operational city, and menu item media.
- For **Delivery** partners: vehicle type, vehicle number, driver license number, and administrator KYC approval status.

### B. Location Information
- **Buyer App (`buyer`):** Optional foreground GPS coordinates (`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`) collected only when the buyer taps **Use Current Location** during checkout to prefill delivery address coordinates.
- **Delivery Partner App (`delivery`):** Foreground GPS coordinates and active-shift foreground-service location (`FOREGROUND_SERVICE_LOCATION`) collected while the partner toggles **Online** or actively delivers an order, used to match nearby dispatch offers and display live ETA tracking to the buyer.
- **Seller App (`seller`):** Does **not** request or collect device GPS location.

### C. Orders, Payments & Financial Records
- Cart contents, restaurant selections, order status timeline, delivery OTP verification events, and customer support tickets.
- Online payment orders are processed via **Razorpay** (`checkout.razorpay.com` / Razorpay API). We store Razorpay order IDs, payment IDs, refund IDs, and settlement ledger entries. We **do not** store raw card numbers, CVV, bank PINs, or UPI MPIN credentials.

### D. Photos & Media
- **Seller App:** Food item images selected via the Android Photo Picker / gallery for menu item uploads, stored via configured cloud object storage (Cloudinary / Supabase Storage).

### E. Notifications & Crash Diagnostics
- **Firebase Cloud Messaging (FCM):** Device push tokens registered per authenticated session to deliver transactional order, dispatch, and account alerts.
- **Firebase Crashlytics (Release builds only when configured):** Non-PII crash stack traces, `app_flavor`, and `version_name` to diagnose production crashes.

---

## 2. How We Use Information
- Authenticate users via short-lived JWT access tokens and rotatable refresh tokens.
- Connect buyers, verified restaurants, and approved delivery partners.
- Compute checkout delivery fees, verify Razorpay webhook/payment signatures, and verify 4-digit delivery handoff OTPs.
- Prevent abuse, brute-force authentication attempts, and fraudulent OTP guessing via persistent server-side rate limiting.
- Process restaurant settlements, delivery partner payouts, and platform tax/ledger accounting.

---

## 3. Data Sharing & Subprocessors
We never sell user personal data. Data is shared strictly as needed to fulfill orders and operate the platform:
- **Order fulfillment participants:** Buyer delivery address/name/phone with the assigned Delivery Partner and Seller for active orders only.
- **Razorpay:** Payment capture and refunds.
- **Firebase (Google LLC):** Push notification delivery (FCM) and crash telemetry (Crashlytics).
- **Cloudinary / Supabase Storage:** Hosting restaurant and menu item images uploaded by Sellers.
- **Transactional SMTP Provider:** Password reset and email verification messages.

---

## 4. Data Security
- All production mobile-to-backend traffic requires HTTPS/TLS (`cleartextTrafficPermitted="false"`).
- Authentication tokens are stored locally using Android `EncryptedSharedPreferences` backed by Android Keystore.
- Passwords are hashed with BCrypt; password-reset tokens, email-verification tokens, refresh tokens, and delivery OTPs are hashed with SHA-256 in PostgreSQL.

---

## 5. Account Deletion & Data Retention
Users can delete their account at any time:
1. **In-App:** Open **Profile → Delete Account**, enter account password (or confirm for Google Sign-In accounts), and confirm permanent deletion.
2. **Web Portal:** Visit `<PUBLIC_BACKEND_BASE_URL>/account-deletion` without needing the app installed.

**What happens on deletion:**
- Requests are rejected (`409 ACTIVE_ORDERS_EXIST`) if the account currently has active in-progress orders; once active orders are completed or cancelled, deletion succeeds immediately.
- Personal identifiers (`name`, `email`, `phone`, `profileImage`), saved addresses, active carts, refresh tokens, FCM tokens, and partner KYC PII are immediately deleted or anonymized.
- Historical order invoices, Razorpay payment/refund references, and financial ledger entries are retained for statutory tax and accounting compliance.

---

## 6. Contact
For privacy or data requests, contact: `support@oraclesplate.com`.
