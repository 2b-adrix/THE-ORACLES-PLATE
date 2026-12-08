# THE ORACLE'S PLATE — DATABASE ARCHITECTURE & MIGRATION PLAN

---

## 1. DATABASE STRATEGY

- **Engine:** PostgreSQL (Supabase `ap-southeast-2`), permanent source of truth.
- **Schema Governance:** Replace `spring.jpa.hibernate.ddl-auto=update` with **Flyway** versioned migrations (`src/main/resources/db/migration/V1__...sql`, `V2__...sql`, etc.) and enforce `spring.jpa.hibernate.ddl-auto=validate` in staging/production.
- **Existing Data Preservation:** Existing tables (`users`, `food_items`, `cart_items`, `orders`, `order_items`, `reviews`) MUST NOT be dropped. Baseline + additive migrations (`ALTER TABLE ... ADD COLUMN`, backfill scripts, nullable-then-constrained steps) preserve all existing rows.
- **Data Types:**
  - Monetary fields: `NUMERIC(12, 2)` mapped to `java.math.BigDecimal`.
  - Timestamps: `TIMESTAMPTZ` (`OffsetDateTime` / `Instant` in Java, ISO-8601 UTC strings in JSON).
  - Identifiers: UUID/String PKs consistent with existing `VARCHAR(36)`/`UUID` primary keys.

---

## 2. ENTITY-RELATIONSHIP DIAGRAM

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : "has roles"
    USERS ||--o| BUYER_PROFILES : "has"
    USERS ||--o| SELLER_PROFILES : "has"
    USERS ||--o| DELIVERY_PROFILES : "has"
    USERS ||--o| ADMIN_PROFILES : "has"
    USERS ||--o{ REFRESH_TOKENS : "owns"
    USERS ||--o{ FCM_DEVICE_TOKENS : "registers"

    CITIES ||--o{ SERVICE_ZONES : "contains"
    CITIES ||--o{ RESTAURANTS : "hosts"
    CITIES ||--o{ DELIVERY_PROFILES : "operates_in"
    CITIES ||--o{ BUYER_ADDRESSES : "located_in"

    SELLER_PROFILES ||--o{ RESTAURANTS : "owns"
    RESTAURANTS ||--o{ MENU_CATEGORIES : "organizes"
    RESTAURANTS ||--o{ FOOD_ITEMS : "offers"
    MENU_CATEGORIES ||--o{ FOOD_ITEMS : "groups"

    USERS ||--o{ BUYER_ADDRESSES : "saves"
    USERS ||--o| CARTS : "owns"
    RESTAURANTS ||--o{ CARTS : "locked_to"
    CARTS ||--o{ CART_ITEMS : "contains"
    FOOD_ITEMS ||--o{ CART_ITEMS : "references"

    USERS ||--o{ ORDERS : "places"
    RESTAURANTS ||--o{ ORDERS : "fulfills"
    CITIES ||--o{ ORDERS : "scoped_to"
    ORDERS ||--o{ ORDER_ITEMS : "snapshots"
    ORDERS ||--o{ ORDER_STATUS_HISTORY : "tracks"
    ORDERS ||--o{ DELIVERY_ASSIGNMENTS : "dispatches"
    USERS ||--o{ DELIVERY_ASSIGNMENTS : "assigned_to"
    DELIVERY_ASSIGNMENTS ||--o{ DELIVERY_LOCATION_HISTORY : "records"

    ORDERS ||--o{ PAYMENTS : "paid_via"
    PAYMENTS ||--o{ PAYMENT_TRANSACTIONS : "logs"
    PAYMENTS ||--o{ REFUNDS : "refunds"

    ORDERS ||--o{ FINANCIAL_LEDGER : "generates"
    RESTAURANTS ||--o{ SELLER_SETTLEMENTS : "receives"
    USERS ||--o{ DELIVERY_PAYOUTS : "receives"

    FOOD_ITEMS ||--o{ REVIEWS : "rated_by"
    USERS ||--o{ REVIEWS : "writes"
    USERS ||--o{ SUPPORT_TICKETS : "opens"
    USERS ||--o{ AUDIT_LOGS : "performs"
```

---

## 3. TABLE SPECIFICATIONS

### 3.1 Identity & Role Tables
- **`users`**: `id (PK)`, `name`, `email (UNIQUE)`, `phone`, `password_hash`, `profile_image`, `account_status` (`ACTIVE`, `SUSPENDED`, `DEACTIVATED`), `created_at`, `updated_at`.
  - *Legacy compatibility:* Preserves existing `role` and `status` columns during transition, then routes authorization through `user_roles`.
- **`user_roles`**: `id (PK)`, `user_id (FK -> users.id)`, `role` (`BUYER`, `SELLER`, `DELIVERY`, `ADMIN`), `approval_status` (`PENDING`, `APPROVED`, `REJECTED`), `approved_by`, `approved_at`, `UNIQUE(user_id, role)`.
- **`buyer_profiles`**: `user_id (PK/FK)`, `default_city_id`, `created_at`.
- **`seller_profiles`**: `user_id (PK/FK)`, `business_name`, `gst_number`, `pan_number`, `bank_account_masked`, `ifsc_code`, `razorpay_linked_account_id`, `kyc_status`, `created_at`.
- **`delivery_profiles`**: `user_id (PK/FK)`, `partner_code (UNIQUE)`, `city_id (FK)`, `vehicle_type`, `vehicle_number`, `license_number`, `kyc_status`, `is_online`, `current_lat`, `current_lng`, `last_location_at`, `razorpayx_fund_account_id`, `rating`, `total_deliveries`.
- **`admin_profiles`**: `user_id (PK/FK)`, `admin_level` (`SUPER_ADMIN`, `OPS_ADMIN`, `FINANCE_ADMIN`, `SUPPORT_ADMIN`), `permissions_json`.
- **`refresh_tokens`**: `id (PK)`, `user_id (FK)`, `token_hash (UNIQUE)`, `device_info`, `expires_at`, `revoked_at`, `created_at`.

### 3.2 Cities & Restaurants
- **`cities`**: `id (PK)`, `name (UNIQUE)`, `state`, `country`, `center_lat`, `center_lng`, `is_active`, `created_at`.
  - Seeded with `Gangrar` (active), `Chittorgarh` (active), `Udaipur` (active).
- **`service_zones`**: `id (PK)`, `city_id (FK)`, `name`, `center_lat`, `center_lng`, `radius_km`, `is_active`.
- **`restaurants`**: `id (PK)`, `owner_user_id (FK -> users.id)`, `city_id (FK -> cities.id)`, `name`, `description`, `address`, `lat`, `lng`, `phone`, `opening_time`, `closing_time`, `approval_status` (`PENDING`, `APPROVED`, `REJECTED`, `SUSPENDED`), `is_online`, `commission_rate NUMERIC(5,2)`, `document_url`, `created_at`, `updated_at`.
- **`menu_categories`**: `id (PK)`, `restaurant_id (FK -> restaurants.id)`, `name`, `display_order`, `is_active`.
- **`food_items`**: `id (PK)`, `restaurant_id (FK -> restaurants.id)`, `category_id (FK -> menu_categories.id nullable)`, `seller_id` (legacy kept indexed/backfilled), `name`, `description`, `price NUMERIC(12,2)`, `image_url`, `category`, `is_veg`, `is_available`, `rating`, `review_count`, `created_at`, `updated_at`.

### 3.3 Buyer Addresses & Single-Restaurant Cart
- **`buyer_addresses`**: `id (PK)`, `user_id (FK)`, `city_id (FK)`, `label`, `address_line`, `landmark`, `lat`, `lng`, `is_default`, `created_at`.
- **`carts`**: `id (PK)`, `user_id (UNIQUE FK -> users.id)`, `restaurant_id (FK -> restaurants.id)`, `updated_at`.
- **`cart_items`**: `id (PK)`, `cart_id (FK -> carts.id)`, `user_id (FK)`, `food_item_id (FK -> food_items.id)`, `restaurant_id (FK)`, `name`, `price NUMERIC(12,2)`, `image_url`, `quantity`, `UNIQUE(cart_id, food_item_id)`.

### 3.4 Orders, Status History & Dispatch
- **`orders`**: `id (PK)`, `order_number (UNIQUE)`, `user_id (FK -> users.id)`, `restaurant_id (FK -> restaurants.id)`, `city_id (FK -> cities.id)`, `delivery_person_id (FK -> users.id nullable)`, `idempotency_key (UNIQUE)`, `user_name`, `delivery_address`, `delivery_lat`, `delivery_lng`, `pickup_lat`, `pickup_lng`, `item_subtotal NUMERIC(12,2)`, `tax_amount NUMERIC(12,2)`, `discount_amount NUMERIC(12,2)`, `delivery_fee NUMERIC(12,2)`, `total_amount NUMERIC(12,2)`, `payment_method` (`COD`, `RAZORPAY`), `payment_status`, `cod_collection_status`, `status`, `delivery_otp_hash`, `estimated_prep_minutes`, `placed_at`, `delivered_at`, `timestamp` (legacy epoch ms).
- **`order_items`**: `id (PK)`, `order_id (FK -> orders.id)`, `food_item_id (FK -> food_items.id)`, `restaurant_id (FK)`, `name_snapshot`, `unit_price_snapshot NUMERIC(12,2)`, `quantity`, `line_total NUMERIC(12,2)`, `image_url`.
- **`order_status_history`**: `id (PK)`, `order_id (FK -> orders.id)`, `from_status`, `to_status`, `actor_user_id (FK -> users.id)`, `actor_role`, `note`, `created_at`.
- **`delivery_assignments`**: `id (PK)`, `order_id (FK -> orders.id)`, `delivery_partner_id (FK -> users.id)`, `attempt_number`, `distance_km NUMERIC(6,2)`, `search_radius_km`, `status` (`CREATED`, `OFFERED`, `ACCEPTED`, `REJECTED`, `EXPIRED`, `CANCELLED`, `REASSIGNED`, `COMPLETED`), `offered_at`, `expires_at`, `responded_at`, `completed_at`, `assigned_by_admin_id`, `version (BIGINT)`.
  - **Partial Unique Index:** `CREATE UNIQUE INDEX uq_active_accepted_assignment ON delivery_assignments(order_id) WHERE status = 'ACCEPTED';`
- **`delivery_location_history`**: `id (PK)`, `assignment_id (FK)`, `delivery_partner_id (FK)`, `lat`, `lng`, `speed`, `bearing`, `recorded_at`.

### 3.5 Payments, Refunds & Financial Ledger
- **`payments`**: `id (PK)`, `order_id (FK -> orders.id)`, `provider` (`RAZORPAY`, `COD`), `gateway_order_id (UNIQUE)`, `gateway_payment_id`, `amount NUMERIC(12,2)`, `currency`, `status`, `cod_collected_at`, `cod_collected_by`, `created_at`, `updated_at`.
- **`payment_transactions`**: `id (PK)`, `payment_id (FK)`, `event_type`, `gateway_event_id (UNIQUE)`, `signature_verified`, `payload_json`, `created_at`.
- **`refunds`**: `id (PK)`, `payment_id (FK)`, `order_id (FK)`, `gateway_refund_id`, `amount NUMERIC(12,2)`, `reason`, `status`, `initiated_by_user_id`, `created_at`.
- **`financial_ledger`**: `id (PK)`, `order_id (FK)`, `payment_id (FK nullable)`, `entry_type` (`CUSTOMER_COLLECTION`, `SELLER_EARNING`, `PLATFORM_COMMISSION`, `DELIVERY_EARNING`, `REFUND_DEBIT`, `COD_LIABILITY`, `SETTLEMENT_PAYOUT`), `beneficiary_type` (`PLATFORM`, `RESTAURANT`, `DELIVERY_PARTNER`), `beneficiary_id`, `direction` (`CREDIT`, `DEBIT`), `amount NUMERIC(12,2)`, `reference_id`, `created_at` (append-only, immutable).
- **`seller_settlements`**: `id (PK)`, `restaurant_id (FK)`, `seller_user_id (FK)`, `period_start`, `period_end`, `gross_amount NUMERIC(12,2)`, `commission_amount NUMERIC(12,2)`, `net_amount NUMERIC(12,2)`, `status` (`PENDING`, `PROCESSING`, `SETTLED`, `FAILED`), `gateway_transfer_id`, `settled_at`.
- **`delivery_payouts`**: `id (PK)`, `delivery_user_id (FK)`, `period_start`, `period_end`, `gross_earnings NUMERIC(12,2)`, `cod_deductions NUMERIC(12,2)`, `net_payout NUMERIC(12,2)`, `status`, `gateway_payout_id`, `paid_at`.

### 3.6 Real-Time, Outbox, Support & Audit
- **`outbox_events`**: `id (PK)`, `aggregate_type`, `aggregate_id`, `event_type`, `payload_json`, `status` (`PENDING`, `PUBLISHED`, `FAILED`), `retry_count`, `created_at`, `published_at`.
- **`fcm_device_tokens`**: `id (PK)`, `user_id (FK)`, `app_flavor` (`buyer`, `seller`, `delivery`, `admin`), `token (UNIQUE)`, `updated_at`.
- **`notifications`**: `id (PK)`, `user_id (FK)`, `event_type`, `title`, `body`, `data_json`, `is_read`, `created_at`.
- **`reviews`**: `id (PK)`, `food_item_id (FK)`, `restaurant_id (FK)`, `order_id (FK)`, `user_id (FK)`, `user_name`, `rating`, `comment`, `created_at`.
- **`support_tickets`**: `id (PK)`, `user_id (FK)`, `order_id (FK nullable)`, `category`, `subject`, `description`, `status` (`OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`), `assigned_admin_id`, `created_at`, `updated_at`.
- **`audit_logs`**: `id (PK)`, `actor_user_id`, `actor_role`, `action`, `target_type`, `target_id`, `details_json`, `ip_address`, `created_at`.

---

## 4. FLYWAY MIGRATION PLAN (NON-DESTRUCTIVE)

1. **`V1__baseline_schema.sql`**: Ensures legacy tables (`users`, `food_items`, `cart_items`, `orders`, `order_items`, `reviews`) exist with `CREATE TABLE IF NOT EXISTS` so existing Supabase environments can baseline cleanly (`spring.flyway.baseline-on-migrate=true`, `baseline-version=1`).
2. **`V2__identity_roles_and_cities.sql`**: Adds `user_roles`, `buyer_profiles`, `seller_profiles`, `delivery_profiles`, `admin_profiles`, `refresh_tokens`, `cities`, `service_zones`; seeds `Gangrar`, `Chittorgarh`, `Udaipur`; backfills `user_roles` from existing `users.role` and `users.status`.
3. **`V3__restaurants_and_catalog.sql`**: Adds `restaurants`, `menu_categories`, `buyer_addresses`; adds `restaurant_id`, `is_available`, `is_veg` to `food_items`; creates default approved restaurant per existing seller user and links existing `food_items`.
4. **`V4__cart_and_orders_lifecycle.sql`**: Adds `carts`, alters `cart_items` (`cart_id`, `restaurant_id`), alters `orders` (`restaurant_id`, `city_id`, `idempotency_key`, subtotal/tax/discount/fee columns, `payment_status`, `cod_collection_status`), adds `order_status_history`, `delivery_assignments` (with unique partial index), `delivery_location_history`.
5. **`V5__payments_ledger_and_outbox.sql`**: Adds `payments`, `payment_transactions`, `refunds`, `financial_ledger`, `seller_settlements`, `delivery_payouts`, `outbox_events`, `fcm_device_tokens`, `notifications`, `support_tickets`, `audit_logs`, and all foreign-key + query indexes.
