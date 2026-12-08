# THE ORACLE'S PLATE — SYSTEM ARCHITECTURE

---

## 1. HIGH-LEVEL PLATFORM TOPOLOGY

**THE ORACLE'S PLATE** operates as **four role-isolated Android applications** communicating with **one modular monolithic Java Spring Boot backend**, backed by **PostgreSQL (Supabase)** as the permanent source of truth, **Redis** for ephemeral operational cache & live GPS location, **WebSocket (STOMP)** for authenticated real-time updates, and **FCM** for push notifications.

```text
                    THE ORACLE'S PLATE
                             |
       +---------------------+---------------------+
       |           |             |                 |
     BUYER       SELLER        DELIVERY           ADMIN
  (.buyer)     (.seller)     (.delivery)       (.admin)
       |           |             |                 |
       +-----------+-------------+-----------------+
                             |
                   HTTPS REST API + WSS
                             |
                SPRING BOOT MODULAR MONOLITH
                        (Java 21)
                             |
              +--------------+--------------+
              |              |              |
          SECURITY       BUSINESS       INTEGRATIONS
         (JWT/RBAC)      MODULES       (Razorpay/FCM)
              |              |              |
              +--------------+--------------+
                             |
              +--------------+--------------+
              |                             |
         POSTGRESQL                       REDIS
    (Source of Truth +              (Live Driver GPS,
    Transactional Outbox)            Rate Limits, Cache)
              |
       OUTBOX PROCESSOR
              |
      +-------+-------+
      |               |
     FCM          WEBSOCKET
      |               |
      +-------+-------+
              |
        ALL FOUR APPS
```

---

## 2. ANDROID ARCHITECTURE (4-FLAVOR SINGLE `:app` MODULE)

Preserve the existing `:app` single-module architecture with four `appType` product flavors:
- `com.example.theoraclesplate.buyer` — Customer discovery, multi-restaurant browsing, single-restaurant cart, checkout (COD + Razorpay), live tracking, reviews.
- `com.example.theoraclesplate.seller` — Multi-restaurant onboarding & management, outlet-scoped menus, order acceptance & preparation, settlement reporting.
- `com.example.theoraclesplate.delivery` — Partner onboarding, timed assignment offers, `FusedLocationProviderClient` foreground GPS streaming, pickup/drop verification, COD collection & payout tracking.
- `com.example.theoraclesplate.admin` — Platform monitoring, seller/restaurant/partner approvals, city/zone activation, manual dispatch/reassignment, refunds, settlements/payouts, audit logs.

### Layering Per App
`Jetpack Compose Screen -> Hilt ViewModel (StateFlow / SharedFlow) -> UseCase (optional) -> Repository Interface / Impl -> Retrofit OracleApiService + OkHttp (AuthInterceptor + TokenAuthenticator) + StompWebSocketClient`

---

## 3. SPRING BOOT MODULAR MONOLITH STRUCTURE

Base package: `com.example.ORACLE.S_PLATE_BACKEND`

```text
com.example.ORACLE.S_PLATE_BACKEND/
├── common/          # BaseEntity, ApiError, GlobalExceptionHandler, Idempotency, PageResponse
├── security/        # SecurityConfig, JwtUtil, JwtAuthFilter, RefreshToken, RateLimitFilter, OwnershipEvaluator
├── identity/        # Users, UserRoles, Profiles (Buyer/Seller/Delivery/Admin), AuthController/Service
├── cities/          # Cities (Gangrar, Chittorgarh, Udaipur), ServiceZones, GeoUtils (Haversine)
├── restaurant/      # Restaurants, RestaurantDocuments, BusinessHours, Online/Approval status
├── catalog/         # MenuCategories, FoodItems (scoped to restaurant_id)
├── cart/            # Carts, CartItems (single-restaurant enforcement)
├── orders/          # Orders, OrderItems (price snapshots), OrderStatusHistory, OrderStateMachine
├── dispatch/        # DeliveryAssignments, Auto-dispatch 5KM->expand radius, concurrency locking, Admin override
├── delivery/        # DeliveryPartner profiles, document verification, active shift state
├── tracking/        # Redis live GPS store, DeliveryLocationHistory, ETA/route updates
├── payments/        # Payments, PaymentTransactions, Refunds, Razorpay client, Webhook verifier, COD tracking
├── finance/         # FinancialLedger (double-entry/immutable), SellerSettlements, DeliveryPayouts, Weekly jobs
├── notifications/   # FcmDeviceTokens, Notifications, Transactional Outbox table & poller/publisher
├── promotions/      # Coupons / Discounts (future-ready hook in pricing service)
├── reviews/         # Food & Restaurant Reviews, aggregate rating recalculation
├── support/         # SupportTickets & resolution workflow
├── analytics/       # Server-computed KPIs (orders, revenue, commission, city metrics)
├── admin/           # Admin approvals, manual dispatch, user/city/finance administration
├── audit/           # AuditLogs for privileged & financial actions
└── integrations/    # Razorpay SDK/HTTP, FCM Admin SDK, Cloudinary/S3 upload signing
```

Strict boundary rule: `Controller (DTO validation & Auth principal) -> Service (Transactions, state rules, ownership) -> Repository (Spring Data JPA) -> PostgreSQL`. Controllers never access JPA repositories directly and never return JPA entities.

---

## 4. CORE BUSINESS STATE MACHINES

### 4.1 Order State Machine (`orders.status`)

```text
   [PLACED]
      |
      v
[AWAITING_SELLER] ----> [REJECTED]   (Actor: SELLER | ADMIN)
      |            \--> [CANCELLED]  (Actor: BUYER before ACCEPTED | ADMIN)
      v
  [ACCEPTED] ---------> [CANCELLED]  (Actor: ADMIN only)
      |
      v
 [PREPARING]
      |
      v
[READY_FOR_PICKUP] ---> Triggers Dispatch Service
      |
      v
  [PICKED_UP]                        (Actor: ASSIGNED DELIVERY PARTNER)
      |
      v
[OUT_FOR_DELIVERY]                   (Actor: ASSIGNED DELIVERY PARTNER)
      |
      +---> [DELIVERED]              (Actor: ASSIGNED DELIVERY PARTNER + OTP/COD check)
      |
      +---> [DELIVERY_FAILED]        (Actor: ASSIGNED DELIVERY PARTNER | ADMIN)
```

**Actor Enforcement Rules:**
- **BUYER:** Can create (`PLACED` -> `AWAITING_SELLER`) and cancel only while `PLACED` or `AWAITING_SELLER`. Cannot modify accepted orders.
- **SELLER (Restaurant Owner):** Can transition `AWAITING_SELLER` -> `ACCEPTED` / `REJECTED`, `ACCEPTED` -> `PREPARING`, `PREPARING` -> `READY_FOR_PICKUP`. **Cannot** mark `PICKED_UP`, `OUT_FOR_DELIVERY`, or `DELIVERED`.
- **DELIVERY PARTNER (Active Accepted Assignee Only):** Can transition `READY_FOR_PICKUP` -> `PICKED_UP` -> `OUT_FOR_DELIVERY` -> `DELIVERED` / `DELIVERY_FAILED`. **Cannot** alter preparation states or items.
- **ADMIN:** Can cancel, mark `DELIVERY_FAILED`, or manually reassign delivery partner with mandatory audit reason.
- Every transition inserts an immutable row in `order_status_history(order_id, from_status, to_status, actor_user_id, actor_role, reason, created_at)`.

---

### 4.2 Delivery Assignment State Machine (`delivery_assignments.status`)

```text
  [CREATED]
      |
      v
  [OFFERED]  (expires_at = now + 45s; 1 active offer per attempt)
   /  |   \
  v   v    v
[REJECTED] [EXPIRED] [CANCELLED] ---> Dispatch picks next nearest partner / expands radius / alerts Admin
      |
      v (DB lock: SELECT ... FOR UPDATE SKIP LOCKED / unique partial index on accepted assignment per order)
  [ACCEPTED] --------> [REASSIGNED] (Actor: ADMIN manual override)
      |
      v
 [COMPLETED]           (When order reaches DELIVERED)
```

**Concurrency Guarantee:** A PostgreSQL partial unique index `UNIQUE (order_id) WHERE status = 'ACCEPTED'` guarantees at the database layer that two delivery partners can never hold an active `ACCEPTED` assignment for the same order simultaneously.

---

### 4.3 Payment State Machine (`payments.status`)

```text
  [PENDING]
      |
      v
 [PROCESSING] --------> [FAILED]
      |
      v
 [AUTHORIZED]
      |
      v
  [CAPTURED] ---------> [REFUND_PENDING] ---> [PARTIALLY_REFUNDED] / [REFUNDED]
```

**COD Tracking:** COD orders maintain `payment_method = 'COD'` and `cod_collection_status` (`PENDING_COLLECTION` -> `COLLECTED_BY_RIDER` -> `RECONCILED_IN_SETTLEMENT`) independently of `orders.status`.

---

## 5. MULTI-RESTAURANT & MULTI-CITY OWNERSHIP RULES

1. **Identity & Multi-Role:** One `users` row represents a person; `user_roles` grants one or more roles (`BUYER`, `SELLER`, `DELIVERY`, `ADMIN`), each paired with its own profile (`buyer_profiles`, `seller_profiles`, `delivery_profiles`, `admin_profiles`).
2. **Seller -> Restaurants (1:N):** `restaurants.owner_user_id` references `users.id`. A seller switches active outlet in the Seller App; all menu, order, and financial queries scope to `restaurant_id`.
3. **Restaurant -> Food Items (1:N):** `food_items.restaurant_id` references `restaurants.id` (never directly owned by `seller_id` alone).
4. **Cities & Service Zones:** Initial seeded cities are `Gangrar`, `Chittorgarh`, and `Udaipur`. Every `restaurant`, `delivery_profile`, `buyer_address`, and `order` links to `city_id`. Inactive cities are hidden from Buyer discovery.
