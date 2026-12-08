# THE ORACLE'S PLATE — REAL-TIME & TRACKING ARCHITECTURE

---

## 1. DESIGN PRINCIPLES

1. **PostgreSQL + Outbox Reliability:** Domain state transitions commit to PostgreSQL in the same ACID transaction as an `outbox_events` row. A transactional outbox processor dispatches WebSocket frames and FCM pushes asynchronously with retry, guaranteeing database and notification consistency.
2. **Authoritative State Sync:** FCM/WebSocket messages are hints/live updates; every screen supports pull/on-resume authoritative fetch from REST endpoints so missed messages never leave stale state.
3. **Privacy & Topic Scoping:** Every WebSocket subscription is authenticated via JWT during STOMP `CONNECT` and authorized on `SUBSCRIBE`.

---

## 2. REAL-TIME EVENT CATALOG

| Event Type | Trigger | Recipients | Channels |
| :--- | :--- | :--- | :--- |
| `ORDER_CREATED` | Buyer places order | Restaurant Owner, Admin Ops | WebSocket + FCM |
| `ORDER_ACCEPTED` | Seller accepts order | Buyer, Admin Ops | WebSocket + FCM |
| `ORDER_REJECTED` | Seller rejects order | Buyer (triggers refund notice) | WebSocket + FCM |
| `ORDER_PREPARING` | Seller marks preparing | Buyer | WebSocket |
| `ORDER_READY` | Seller marks `READY_FOR_PICKUP` | Buyer, Dispatch Service, Admin Ops | WebSocket + FCM |
| `DELIVERY_ASSIGNMENT_OFFERED` | Dispatch offers order to nearest partner | Target Delivery Partner | WebSocket + High-Priority FCM |
| `DELIVERY_ASSIGNMENT_ACCEPTED` | Partner accepts assignment | Buyer, Seller, Admin Ops | WebSocket + FCM |
| `DELIVERY_PARTNER_PICKED_UP` | Partner confirms pickup | Buyer, Seller, Admin Ops | WebSocket + FCM |
| `DELIVERY_LOCATION_UPDATED` | Partner streams GPS while active | Buyer (for order), Admin Live Ops | WebSocket (throttled) + Redis |
| `DELIVERY_COMPLETED` | Partner delivers order | Buyer, Seller, Admin Ops | WebSocket + FCM |
| `PAYMENT_CONFIRMED` | Razorpay signature/webhook verified | Buyer, Seller, Admin Finance | WebSocket + FCM |
| `REFUND_UPDATED` | Refund processed/failed | Buyer, Admin Finance | WebSocket + FCM |
| `RESTAURANT_STATUS_CHANGED` | Online/offline or Admin approval change | Seller, City Discovery cache | WebSocket + FCM |

---

## 3. AUTHENTICATED WEBSOCKET (STOMP OVER WSS)

- **Endpoint:** `wss://<host>/ws` (with SockJS fallback if needed).
- **Handshake / Connect Interceptor:** Extracts `Authorization: Bearer <jwt>` from STOMP `CONNECT` headers, validates JWT, and attaches `Principal`.
- **Authorized Destinations:**
  - `/topic/orders/{orderId}` — Authorized only if caller is `order.userId`, `order.restaurant.ownerUserId`, `order.deliveryPersonId`, or `ROLE_ADMIN`.
  - `/topic/restaurants/{restaurantId}/orders` — Authorized only if `restaurant.ownerUserId == caller` or `ROLE_ADMIN`.
  - `/user/queue/assignments` — User-scoped queue for timed delivery assignment offers.
  - `/topic/admin/live-ops` — Restricted to `ROLE_ADMIN`.

---

## 4. LIVE GPS TRACKING & REDIS STORAGE

1. **Delivery App Collection Rules:**
   - Uses Android `FusedLocationProviderClient` inside an explicit `FOREGROUND_SERVICE_LOCATION` service **only** when the partner is `ONLINE` and/or has an `ACCEPTED` active delivery.
   - Displays a persistent Android foreground notification (`"Sharing live delivery location for Order #..."`).
   - Automatically stops location updates when the delivery completes and the partner goes offline.
2. **Backend Ingestion (`POST /api/v1/delivery/location` or STOMP `/app/delivery.location`):**
   - Stores current partner coordinates in **Redis** (`driver:loc:{partnerId}` hash with `lat`, `lng`, `bearing`, `speed`, `updatedAt`, TTL `5m`) and Redis GEO index (`geo:drivers:{cityId}`) for fast 5 KM radius dispatch queries.
   - Persists sampled points (`>= 10s` or `>= 50m`) to PostgreSQL `delivery_location_history` for audit/dispute resolution.
   - Publishes `DELIVERY_LOCATION_UPDATED` to `/topic/orders/{orderId}` and `/topic/admin/live-ops` (throttled to <= 1 event per 3s per order).

---

## 5. FCM PUSH NOTIFICATIONS

- Android apps register `fcm_device_tokens` with `(user_id, app_flavor, token)` on login/token refresh.
- Requires `com.google.gms.google-services` plugin + `firebase-messaging` dependency in `app/build.gradle.kts` and flavor-aware `google-services.json` entries for `.buyer`, `.seller`, `.delivery`, `.admin`.
- Backend uses `firebase-admin` SDK initialized via `FIREBASE_SERVICE_ACCOUNT_JSON` env var to send notifications from the outbox processor and records user-visible notifications in `notifications` table.
