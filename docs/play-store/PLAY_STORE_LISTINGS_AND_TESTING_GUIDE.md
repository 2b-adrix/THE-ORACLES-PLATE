# Google Play Listings, Policy Declarations & Closed Testing Guide

## 1. Public Store App Architecture
| Flavor | Application ID | Store Title | Publish to Play Store? |
|---|---|---|---|
| `buyer` | `com.example.theoraclesplate.buyer` | **THE ORACLE'S PLATE** | **Yes** |
| `seller` | `com.example.theoraclesplate.seller` | **Oracle's Plate Seller** | **Yes** |
| `delivery` | `com.example.theoraclesplate.delivery` | **Oracle's Plate Delivery** | **Yes** |
| `admin` | `com.example.theoraclesplate.admin` | Oracle's Plate Admin | **No** (Internal operations APK/AAB only) |

> **Package Name Note:** Current `applicationId` uses `com.example.theoraclesplate.*`. Before publishing permanently on Google Play (once a package name is uploaded to Play Console it **cannot** be changed), confirm whether you want a custom brand domain such as `com.oraclesplate.*` instead of `com.example.*`.

---

## 2. Store Listing Copy

### Buyer App — THE ORACLE'S PLATE
- **Short description (<=80 chars):**
  `Order fresh meals from local restaurants with live tracking & fast delivery.`
- **Full description:**
  `THE ORACLE'S PLATE lets you browse nearby restaurants, customize your cart, pay securely online with Razorpay or Cash on Delivery, and track your delivery partner live on an interactive map until handoff via secure delivery OTP.`

### Seller App — Oracle's Plate Seller
- **Short description (<=80 chars):**
  `Manage restaurant menus, live incoming orders, and payouts in real time.`
- **Full description:**
  `Oracle's Plate Seller is the official restaurant partner console for The Oracle's Plate marketplace. Manage menu categories and dish photos, accept or prepare incoming orders, monitor live order timelines, and track daily earnings and settlements.`

### Delivery App — Oracle's Plate Delivery
- **Short description (<=80 chars):**
  `Accept delivery offers, navigate pickups and drop-offs, and track earnings.`
- **Full description:**
  `Oracle's Plate Delivery enables verified courier partners to go online, receive nearby pickup offers, share live delivery progress with buyers via an ongoing foreground location service, verify buyer handoff OTPs, and monitor payouts.`

---

## 3. Graphic Asset Specifications (Required in Play Console)
For **each** of the 3 published apps:
- **App icon:** `512 × 512 px` PNG (32-bit, alpha allowed, max 1 MB).
- **Feature graphic:** `1024 × 500 px` PNG or JPEG (no alpha, max 15 MB).
- **Phone screenshots:** At least **2** (recommended 4–8) PNG/JPEG screenshots (`16:9` or `9:16`, min dimension 320 px, max 3840 px), captured from real staging builds for each role.
- **7-inch & 10-inch tablet screenshots:** Optional unless targeting tablet Play badge, recommended if layouts are tested on tablet.

---

## 4. Play Console Policy Declarations

### A. Foreground Service (`FOREGROUND_SERVICE_LOCATION`) — Delivery App Only
Play Console asks for **App Content → Foreground service permissions** when uploading the `delivery` AAB:
- **Selected type:** `Location` (`FOREGROUND_SERVICE_LOCATION`)
- **Core functionality justification:**
  > *"Oracle's Plate Delivery uses a user-initiated Foreground Service (`DeliveryLocationForegroundService`) with an ongoing visible notification (`Oracle's Plate Delivery Online`) while a courier partner toggles Online or completes an assigned food delivery. This ensures uninterrupted dispatch matching and accurate real-time delivery ETA tracking for the buyer even when the courier switches to a navigation app."*
- **Video demonstration requirement:** Play Console requires a short unlisted YouTube/screencast video showing:
  1. Opening the Delivery app and viewing the prominent in-app Location Disclosure dialog.
  2. Granting location permission and toggling **Go Online**.
  3. Switching to another app / screen-off while the persistent foreground notification remains visible and location updates continue.
  4. Toggling **Offline** and verifying the foreground notification disappears.

### B. Prominent Disclosure Verification
- Implemented in `DeliveryDashboardScreen.kt` before invoking the system `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` runtime prompt.
- Does **not** request `ACCESS_BACKGROUND_LOCATION`; relies strictly on `foregroundServiceType="location"` initiated explicitly by the user's online toggle / active order.

### C. App Access Instructions (Play Review Team)
In **Play Console → App Content → App Access**, select **"All or some functionality is restricted"** and provide dedicated **staging/demo reviewer credentials** (never production admin credentials):
- **Buyer Reviewer Account:** Demo buyer credentials seeded in staging (non-admin) + instructions to place a COD or Razorpay test-mode order.
- **Seller Reviewer Account:** Pre-approved staging seller account + sample restaurant so reviewers can inspect Menu, Orders, and Earnings without waiting for admin KYC approval.
- **Delivery Reviewer Account:** Pre-approved staging driver account + instructions to toggle Online and inspect an assigned test order.

### D. Financial Features Declaration
- **Buyer:** Food marketplace payments via Razorpay (select applicable payment aggregator / merchant marketplace options; not lending/crypto/investment).
- **Seller / Delivery:** Partner settlement & payout dashboard (no consumer credit/lending).

### E. Target API Level Compliance
- Current `compileSdk = 36`, `targetSdk = 36`, `minSdk = 24` — satisfies Google Play's **API 35+ (2025)** and **API 36+ (August 31, 2026)** target API requirements.

---

## 5. Closed Testing Requirement (Personal Developer Accounts Created After Nov 13, 2023)
If publishing under a **personal** Play Console developer account created after **November 13, 2023**:
1. Create a **Closed Testing** track for **each** published app (`buyer`, `seller`, `delivery`).
2. Enroll at least **12 testers** per app (Google Groups or email list) and share the opt-in link.
3. All 12 testers must **opt in and remain opted in continuously for at least 14 consecutive days** (if a tester opts out early, maintain >12 buffer testers e.g. 16–20 testers).
4. Collect tester feedback and iterate at least one build during the 14-day window before clicking **Apply for production** in Play Console.
5. *(Organization Play Console accounts with verified D-U-N-S are exempt from the 12-tester / 14-day closed test gate.)*
