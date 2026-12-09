# Google Play Data Safety Matrices (Per Published App)

> **Important:** Complete separate Data Safety forms in Google Play Console for each of the three public apps (`buyer`, `seller`, `delivery`). The `admin` app is internal-only and not submitted to Google Play.

---

## Global Security & Deletion Answers (Applies to Buyer, Seller & Delivery)
- **Does your app collect or share any of the required user data types?** `Yes`
- **Is all of the user data collected by your app encrypted in transit?** `Yes` (HTTPS enforced via `network_security_config.xml`)
- **Do you provide a way for users to request that their data is deleted?** `Yes`
  - **Delete account URL:** `https://<YOUR_PROD_DOMAIN>/account-deletion`
  - **In-app deletion supported:** `Yes` (Profile → Delete Account)

---

## 1. Buyer App (`com.example.theoraclesplate.buyer`)

| Data Category | Data Type | Collected | Shared | Ephemeral | Required / Optional | Purpose |
|---|---|---:|---:|---:|---|---|
| **Personal info** | Name | Yes | Yes (with seller/driver on active order) | No | Required | App functionality, Account management |
| **Personal info** | Email address | Yes | No | No | Required | App functionality, Account management, Fraud prevention |
| **Personal info** | Phone number | Yes | Yes (with driver on active delivery) | No | Optional at signup / Required for checkout contact | App functionality |
| **Personal info** | Address (delivery addresses) | Yes | Yes (with seller/driver on active order) | No | Required for delivery | App functionality |
| **Location** | Approximate location | Yes | No | Yes (used to prefill checkout address) | Optional (permission prompt on Checkout) | App functionality |
| **Location** | Precise location | Yes | No | Yes (used to prefill checkout address) | Optional (permission prompt on Checkout) | App functionality |
| **Financial info** | Purchase history (orders, amounts, status) | Yes | No | No | Required for orders | App functionality, Fraud prevention |
| **Device or other IDs** | FCM registration token | Yes | No | No | Required for push alerts | App functionality (order updates) |
| **App info and performance** | Crash logs (Crashlytics, release builds) | Yes | No | No | Automatic when Crashlytics active | Analytics / Crash diagnostics |

> Note: Razorpay payment instruments are entered directly inside Razorpay's hosted checkout page (`checkout.razorpay.com`); the Android app does not collect or persist raw card/UPI credentials.

---

## 2. Seller App (`com.example.theoraclesplate.seller`)

| Data Category | Data Type | Collected | Shared | Ephemeral | Required / Optional | Purpose |
|---|---|---:|---:|---:|---|---|
| **Personal info** | Name | Yes | No | No | Required | Account management, Partner verification |
| **Personal info** | Email address | Yes | No | No | Required | Account management, Fraud prevention |
| **Personal info** | Phone number | Yes | No | No | Required | Account management, Order coordination |
| **Personal info** | Business name & store address | Yes | Yes (public storefront listing to Buyers) | No | Required | App functionality |
| **Location** | Device GPS Location | **No** | No | — | — | Not requested in `seller` manifest |
| **Photos and videos** | Menu item photos | Yes | Yes (displayed to Buyers in catalog) | No | Optional | App functionality |
| **Financial info** | Settlement & ledger records | Yes | No | No | Required for payouts | App functionality |
| **Device or other IDs** | FCM registration token | Yes | No | No | Required for new-order alerts | App functionality |
| **App info and performance** | Crash logs (Crashlytics, release builds) | Yes | No | No | Automatic when Crashlytics active | Analytics / Crash diagnostics |

---

## 3. Delivery App (`com.example.theoraclesplate.delivery`)

| Data Category | Data Type | Collected | Shared | Ephemeral | Required / Optional | Purpose |
|---|---|---:|---:|---:|---|---|
| **Personal info** | Name | Yes | Yes (with Buyer/Seller on assigned delivery) | No | Required | App functionality, Partner KYC |
| **Personal info** | Email address | Yes | No | No | Required | Account management, Fraud prevention |
| **Personal info** | Phone number | Yes | Yes (with Buyer/Seller on assigned delivery) | No | Required | App functionality |
| **Personal info** | Vehicle & driver license numbers | Yes | No | No | Required | Partner KYC / Fraud prevention |
| **Location** | Precise & Approximate location | Yes | Yes (live driver coordinates streamed to assigned Buyer tracking map & Admin dispatch) | No (latest coordinates stored for active dispatch) | Required while Online / Active Delivery | App functionality (dispatch matching & live tracking) |
| **Financial info** | Delivery payout & COD collection records | Yes | No | No | Required for payouts | App functionality |
| **Device or other IDs** | FCM registration token | Yes | No | No | Required for dispatch offer alerts | App functionality |
| **App info and performance** | Crash logs (Crashlytics, release builds) | Yes | No | No | Automatic when Crashlytics active | Analytics / Crash diagnostics |
