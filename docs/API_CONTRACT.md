# THE ORACLE'S PLATE — CROSS-APP API CONTRACT (`/api/v1`)

---

## 1. DESIGN PRINCIPLES

1. **Identity from JWT Principal:** Clients NEVER pass `userId` in paths or request bodies for self-service endpoints (`/api/v1/users/me`, `/api/v1/cart`, `/api/v1/orders/my`).
2. **DTO Symmetry:** Spring Boot returns dedicated Request/Response DTOs (never raw JPA entities). Kotlin Retrofit models use `@SerializedName` matching exact JSON keys (`id`, `restaurantId`, `foodItemId`, etc.).
3. **Standard Error Envelope:**
   ```json
   {
     "timestamp": "2026-12-08T09:00:00Z",
     "status": 409,
     "error": "CART_RESTAURANT_CONFLICT",
     "message": "Your cart already contains items from another restaurant. Clear your existing cart and add this item?",
     "path": "/api/v1/cart/items",
     "details": { "existingRestaurantId": "...", "requestedRestaurantId": "..." }
   }
   ```
4. **Financial Precision:** Monetary fields in JSON are serialized as decimal numbers (`BigDecimal` on backend) with 2 decimal places (`INR`).

---

## 2. SHARED AUTHENTICATION & PROFILE ENDPOINTS (ALL 4 APPS)

| Method | Endpoint | Auth / Role | Purpose |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/register` | Public | Registers user with `BUYER`, `SELLER`, or `DELIVERY` role (strictly rejects `ADMIN`). Seller/Delivery roles start `PENDING` or require profile KYC. |
| `POST` | `/api/v1/auth/login` | Public | Authenticates email+password; returns `accessToken`, `refreshToken`, `roles[]`, `user`. |
| `POST` | `/api/v1/auth/refresh` | Public | Rotates refresh token and issues new short-lived JWT access token. |
| `POST` | `/api/v1/auth/logout` | Authenticated | Revokes refresh token and clears active session. |
| `POST` | `/api/v1/auth/roles/request` | Authenticated | Allows an existing user to add `BUYER`, `SELLER`, or `DELIVERY` role under the same identity. |
| `GET` | `/api/v1/users/me` | Authenticated | Returns current user + active roles + profiles (never password hash). |
| `PUT` | `/api/v1/users/me` | Authenticated | Updates current user name, phone, profileImage. |
| `PUT` | `/api/v1/users/me/fcm-token` | Authenticated | Registers/updates FCM device token + app flavor. |

---

## 3. BUYER APP ENDPOINTS (`ROLE_BUYER`)

### 3.1 Discovery & Catalog
| Method | Endpoint | Purpose |
| :--- | :--- | :--- |
| `GET` | `/api/v1/cities/active` | Lists active cities (`Gangrar`, `Chittorgarh`, `Udaipur`). |
| `GET` | `/api/v1/restaurants?cityId=&q=` | Lists `APPROVED` & `isOnline=true` restaurants in selected city. |
| `GET` | `/api/v1/restaurants/{restaurantId}` | Restaurant details + hours + categories + menu items. |
| `GET` | `/api/v1/menu/search?cityId=&q=&category=` | Searches available items across approved online restaurants in city. |
| `GET` | `/api/v1/menu/{foodItemId}` | Food item details + restaurant metadata + rating. |
| `GET` | `/api/v1/reviews/{foodItemId}` | Lists reviews for food item. |
| `POST` | `/api/v1/reviews/{foodItemId}` | Adds review (validates buyer purchased item). |

### 3.2 Addresses & Single-Restaurant Cart
| Method | Endpoint | Purpose |
| :--- | :--- | :--- |
| `GET` | `/api/v1/buyer/addresses` | Lists saved delivery addresses. |
| `POST` | `/api/v1/buyer/addresses` | Adds delivery address (with `cityId`, `lat`, `lng`). |
| `DELETE` | `/api/v1/buyer/addresses/{addressId}` | Deletes own address. |
| `GET` | `/api/v1/cart` | Returns current buyer's cart (`restaurantId`, `restaurantName`, `items[]`, server-computed subtotal). |
| `POST` | `/api/v1/cart/items` | Adds item (`foodItemId`, `quantity`, optional `replaceCart=true`). Returns `409 CART_RESTAURANT_CONFLICT` if item belongs to a different restaurant and `replaceCart=false`. |
| `PUT` | `/api/v1/cart/items/{cartItemId}` | Updates quantity (`<= 0` removes item). |
| `DELETE` | `/api/v1/cart/items/{cartItemId}` | Removes item from cart. |
| `DELETE` | `/api/v1/cart` | Clears cart. |

### 3.3 Checkout, Orders & Tracking
| Method | Endpoint | Purpose |
| :--- | :--- | :--- |
| `POST` | `/api/v1/checkout/quote` | Calculates authoritative `itemSubtotal`, `taxAmount`, `discountAmount`, `deliveryFee`, `totalAmount` from DB prices for current cart + addressId. |
| `POST` | `/api/v1/orders` | Places order with `Idempotency-Key` header (`addressId`, `paymentMethod`: `COD` \| `RAZORPAY`, optional `note`). Server computes all amounts and clears cart atomically. |
| `GET` | `/api/v1/orders/my` | Lists buyer's orders sorted newest-first. |
| `GET` | `/api/v1/orders/{orderId}` | Returns order details, status timeline, and live rider info/coordinates (if assigned & active). |
| `POST` | `/api/v1/orders/{orderId}/cancel` | Cancels order only if `PLACED` or `AWAITING_SELLER`. |
| `POST` | `/api/v1/payments/razorpay/order` | Creates Razorpay order ID for an existing unpaid order. |
| `POST` | `/api/v1/payments/razorpay/verify` | Verifies Razorpay signature (`orderId`, `razorpayOrderId`, `razorpayPaymentId`, `razorpaySignature`) server-side. |

---

## 4. SELLER APP ENDPOINTS (`ROLE_SELLER`)

| Method | Endpoint | Purpose |
| :--- | :--- | :--- |
| `GET` | `/api/v1/seller/restaurants` | Lists all restaurants owned by authenticated seller. |
| `POST` | `/api/v1/seller/restaurants` | Onboards a new restaurant (`name`, `cityId`, `address`, `lat`, `lng`, `openingTime`, `closingTime`, `documentUrl`) in `PENDING` status. |
| `PUT` | `/api/v1/seller/restaurants/{restaurantId}` | Updates restaurant profile/hours (verifies owner). |
| `PATCH` | `/api/v1/seller/restaurants/{restaurantId}/online` | Toggles `isOnline` (only allowed when `APPROVED`). |
| `GET` | `/api/v1/seller/restaurants/{restaurantId}/menu` | Lists categories & food items for owned restaurant. |
| `POST` | `/api/v1/seller/restaurants/{restaurantId}/menu` | Creates menu item under `restaurantId`. |
| `PUT` | `/api/v1/seller/menu/{foodItemId}` | Updates menu item (verifies restaurant ownership). |
| `PATCH` | `/api/v1/seller/menu/{foodItemId}/availability` | Persists `isAvailable` toggle. |
| `DELETE` | `/api/v1/seller/menu/{foodItemId}` | Deletes/archives menu item (verifies restaurant ownership). |
| `GET` | `/api/v1/seller/orders?restaurantId=&status=` | Lists orders for owned restaurant(s). |
| `POST` | `/api/v1/seller/orders/{orderId}/accept` | Transitions `AWAITING_SELLER` -> `ACCEPTED` / `PREPARING` with `estimatedPrepMinutes`. |
| `POST` | `/api/v1/seller/orders/{orderId}/reject` | Transitions `AWAITING_SELLER` -> `REJECTED` with reason (triggers refund if paid online). |
| `POST` | `/api/v1/seller/orders/{orderId}/preparing` | Transitions `ACCEPTED` -> `PREPARING`. |
| `POST` | `/api/v1/seller/orders/{orderId}/ready` | Transitions `PREPARING` -> `READY_FOR_PICKUP` and triggers Delivery Dispatch. |
| `GET` | `/api/v1/seller/finance/summary?restaurantId=` | Real server-computed gross sales, commission, net earnings, pending settlement, and settlement history. |

---

## 5. DELIVERY APP ENDPOINTS (`ROLE_DELIVERY`)

| Method | Endpoint | Purpose |
| :--- | :--- | :--- |
| `GET` | `/api/v1/delivery/profile` | Returns partner profile, KYC status, city, online state, vehicle details, rating. |
| `PATCH` | `/api/v1/delivery/status` | Updates `isOnline` (`true`/`false`) + current GPS coordinates. |
| `GET` | `/api/v1/delivery/assignments/offers` | Returns active `OFFERED` assignment(s) with countdown `expiresAt`, pickup/drop coords, distance, and payout. |
| `GET` | `/api/v1/delivery/assignments/active` | Returns currently `ACCEPTED` active assignment(s). |
| `GET` | `/api/v1/delivery/assignments/history` | Returns `COMPLETED` / past deliveries. |
| `POST` | `/api/v1/delivery/assignments/{assignmentId}/accept` | Atomically accepts assignment if still `OFFERED` and unexpired (DB lock + partial unique index). |
| `POST` | `/api/v1/delivery/assignments/{assignmentId}/reject` | Rejects offer; triggers dispatch to next eligible partner. |
| `POST` | `/api/v1/delivery/orders/{orderId}/pickup` | Confirms pickup (`READY_FOR_PICKUP` -> `PICKED_UP` -> `OUT_FOR_DELIVERY`). |
| `POST` | `/api/v1/delivery/location` | Receives real GPS (`lat`, `lng`, `speed`, `bearing`, `assignmentId`); stores in Redis & appends sampled history. |
| `POST` | `/api/v1/delivery/orders/{orderId}/deliver` | Verifies OTP (if enabled), records COD collection (`codCollectedAmount`), transitions to `DELIVERED`, credits ledger. |
| `GET` | `/api/v1/delivery/earnings` | Real server-computed earnings, COD liability collected, pending payout, and payout history. |

---

## 6. ADMIN APP ENDPOINTS (`ROLE_ADMIN`)

| Method | Endpoint | Purpose |
| :--- | :--- | :--- |
| `GET` | `/api/v1/admin/dashboard` | Server-computed platform totals (buyers, sellers, restaurants, partners, active orders, revenue, alerts). |
| `GET` | `/api/v1/admin/users?role=&status=&q=` | Paginated users list (DTO without password hash). |
| `PUT` | `/api/v1/admin/users/{userId}/status` | Activates/suspends user (writes `audit_logs`). |
| `GET` | `/api/v1/admin/restaurants?status=&cityId=` | Lists pending/approved/rejected restaurants. |
| `POST` | `/api/v1/admin/restaurants/{restaurantId}/approve` | Approves restaurant + activates seller role. |
| `POST` | `/api/v1/admin/restaurants/{restaurantId}/reject` | Rejects restaurant with reason. |
| `GET` | `/api/v1/admin/delivery-partners?status=&cityId=` | Lists delivery partners and live online/location status. |
| `POST` | `/api/v1/admin/delivery-partners/{userId}/approve` | Approves delivery partner KYC. |
| `GET` | `/api/v1/admin/orders?status=&cityId=` | Lists all orders / live operations orders. |
| `POST` | `/api/v1/admin/orders/{orderId}/assign-driver` | Manually assigns or reassigns a delivery partner (writes `audit_logs`). |
| `POST` | `/api/v1/admin/orders/{orderId}/cancel` | Admin cancellation + automatic refund initiation if online-paid. |
| `GET` | `/api/v1/admin/cities` | Lists all cities & service zones with live DB counts. |
| `POST` | `/api/v1/admin/cities` | Adds a new city / service zone. |
| `PATCH` | `/api/v1/admin/cities/{cityId}/active` | Activates/deactivates a city. |
| `GET` | `/api/v1/admin/finance/overview` | Real platform commission, seller payables, delivery payables, and pending settlements/payouts. |
| `POST` | `/api/v1/admin/payments/{paymentId}/refund` | Initiates Razorpay refund + updates ledger. |
| `POST` | `/api/v1/admin/settlements/{settlementId}/mark-settled` | Executes/records settlement payout. |
| `GET` | `/api/v1/admin/support/tickets` | Lists and updates support tickets. |
| `GET` | `/api/v1/admin/audit-logs` | Views immutable admin/financial audit trail. |

---

## 7. WEBHOOKS

| Method | Endpoint | Auth | Purpose |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/webhooks/razorpay` | `X-Razorpay-Signature` HMAC-SHA256 | Idempotently processes `payment.captured`, `payment.failed`, `refund.processed`. |
