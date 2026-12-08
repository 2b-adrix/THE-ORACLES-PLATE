# THE ORACLE'S PLATE — SECURITY ARCHITECTURE

---

## 1. IMMEDIATE CREDENTIAL REMEDIATION

The previously committed `ORACLE-S_PLATE_BACKEND/src/main/resources/application.properties` contained live Supabase PostgreSQL credentials and a static `jwt.secret`. Both values are treated as **compromised**:
1. Rotate the Supabase PostgreSQL password in the Supabase Dashboard.
2. Generate a new 256-bit+ cryptographically random `JWT_SECRET`.
3. Externalize all secrets via environment variables (`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET`, `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`, `FIREBASE_SERVICE_ACCOUNT_JSON`).
4. Never commit `.env` or secret-bearing `.properties` files; provide `application-dev.properties` / `application-prod.properties` referencing `${ENV_VAR}` placeholders only.

---

## 2. AUTHENTICATION & TOKEN LIFECYCLE

- **Password Hashing:** `BCryptPasswordEncoder` (strength >= 10). Password hashes are **never** included in any API DTO or log entry.
- **Access Tokens (JWT):**
  - Signed with HMAC-SHA256 using `>= 32` byte secret from `JWT_SECRET`.
  - Short-lived (`15m`–`60m` in production; configurable).
  - Claims: `sub` (`userId`), `roles` (array of approved roles), `accountStatus`, `jti`, `iat`, `exp`.
- **Refresh Tokens:**
  - Opaque random 256-bit token stored hashed (`SHA-256`) in `refresh_tokens` table with `expires_at` (`30d`), `revoked_at`, and `device_info`.
  - Rotated on every `/api/v1/auth/refresh`; reuse of a revoked token revokes the token family.
  - `/api/v1/auth/logout` revokes the refresh token in PostgreSQL.
- **Account & Role Status Checks:**
  - `JwtAuthFilter` verifies user `account_status == ACTIVE` before populating `SecurityContext`.
  - Sellers/Delivery partners with `PENDING` role approval cannot access operational endpoints (`@PreAuthorize` + service check).
- **Public Signup Protection:**
  - `/api/v1/auth/register` strictly permits `BUYER`, `SELLER`, or `DELIVERY`. Any request specifying `ADMIN` (or unknown role) returns `403 FORBIDDEN`.
  - Admin accounts are provisioned solely via controlled database seeding/CLI or super-admin action with audit logging.

---

## 3. AUTHORIZATION & RESOURCE OWNERSHIP

Spring Security enables `@EnableMethodSecurity` and enforces both **role-based** and **resource-ownership** checks:
- **Self-Scoped Principal:** Controllers extract `userId` from `Authentication.getName()` (`SecurityContextHolder`), never from path parameters or request payloads.
- **Buyer Ownership:** Buyer can only view/cancel their own orders, addresses, and cart.
- **Seller Ownership:** Every restaurant and menu write/read verifies `restaurant.ownerUserId == currentUserId`. A seller cannot mutate another seller's restaurant, menu, or order, and cannot set order status to `PICKED_UP`, `OUT_FOR_DELIVERY`, or `DELIVERED`.
- **Delivery Ownership:** A driver can only accept an `OFFERED` assignment addressed to `deliveryPartnerId == currentUserId` and can only update/deliver orders where they hold the active `ACCEPTED` assignment.
- **Admin Authorization:** `/api/v1/admin/**` requires `ROLE_ADMIN`; sensitive actions (refunds, payouts, manual dispatch, role/status changes) write immutable `audit_logs`.

---

## 4. API & TRANSPORT HARDENING

- **HTTPS:** Release Android builds (`BuildConfig.API_BASE_URL`) enforce HTTPS only (`usesCleartextTraffic="false"` via release manifest / `network_security_config.xml` allowing cleartext only for `10.0.2.2` / `localhost` in debug builds).
- **CORS:** Restrict `allowedOriginPatterns` via `CORS_ALLOWED_ORIGINS` environment variable instead of wildcard `*` with `allowCredentials(true)`.
- **Rate Limiting:** Token-bucket rate limiting (Redis-backed or Bucket4j) on `/api/v1/auth/**`, `/api/v1/orders`, and `/api/v1/payments/**`.
- **Input Validation:** Bean Validation (`@Valid`, `@NotBlank`, `@DecimalMin`, `@Size`) on all request DTOs with centralized `GlobalExceptionHandler` stripping internal stack traces from responses.
- **Log Masking:** Redact `Authorization`, `password`, `token`, `razorpaySignature`, bank account/PAN fields in HTTP/application logs.
- **Android Token Storage:** Upgrade `TokenManager` to `EncryptedSharedPreferences` (AndroidX Security Crypto / Keystore-backed AES-256 GCM) with safe fallback handling and OkHttp `Authenticator` for silent 401 refresh + forced logout on invalid refresh token.

---

## 5. PAYMENT & FINANCIAL SECURITY

- Razorpay `key_secret` and `webhook_secret` reside **exclusively** on the Spring Boot backend.
- Checkout totals (`itemSubtotal`, `taxAmount`, `deliveryFee`, `totalAmount`) are computed solely from PostgreSQL `food_items` prices.
- Payment confirmation requires server-side HMAC-SHA256 signature verification (`/api/v1/payments/razorpay/verify`) or verified webhook (`X-Razorpay-Signature`), never client-side callbacks.
- Idempotency keys prevent duplicate order creation, duplicate payment initiation, and duplicate refunds.
