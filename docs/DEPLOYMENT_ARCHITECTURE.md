# THE ORACLE'S PLATE — DEPLOYMENT & DEVOPS ARCHITECTURE

---

## 1. ENVIRONMENT TOPOLOGY

| Environment | Purpose | Backend URL | Database | Redis | Payments |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Local Dev** | Developer machine + Emulator | `http://10.0.2.2:8080/` (`debug` BuildConfig) | Local PostgreSQL / Docker or Dev DB | Local Redis (`localhost:6379`) | Disabled / Razorpay Test Mode |
| **Staging** | Pre-release QA & E2E | `https://staging-api.oraclesplate.com/` | Staging Supabase / PostgreSQL | Managed Redis | Razorpay Sandbox |
| **Production** | Live 4-App Ecosystem | `https://api.oraclesplate.com/` (`release` BuildConfig) | Supabase PostgreSQL (Sydney `ap-southeast-2`) | Managed Redis (TLS) | Razorpay Live (after KYC & verification) |

---

## 2. BACKEND CONTAINERIZATION & RUNTIME

1. **Multi-Stage `Dockerfile` (`ORACLE-S_PLATE_BACKEND`):**
   - Build stage: `eclipse-temurin:21-jdk` running `./mvnw package -DskipTests`.
   - Runtime stage: `eclipse-temurin:21-jre-alpine`, non-root `appuser`, `JAVA_OPTS="-XX:MaxRAMPercentage=75.0"`.
2. **`docker-compose.yml` (Local Full Stack):**
   - `postgres:16-alpine` (dev/test database)
   - `redis:7-alpine`
   - `backend` service built from `Dockerfile` with environment variables from `.env` (gitignored).
3. **Observability & Health:**
   - `spring-boot-starter-actuator` exposing `/actuator/health` (liveness/readiness), `/actuator/metrics`, and structured JSON logs (SLF4J + Logback with sensitive field masking).
4. **HTTPS Termination:**
   - Reverse proxy / managed cloud ingress (Nginx, Caddy, Render, Railway, or AWS ALB) terminating TLS 1.3 and forwarding `X-Forwarded-*` headers (`server.forward-headers-strategy=framework`).

---

## 3. DATABASE BACKUPS & MIGRATION SAFETY

- **Automated Backups:** Supabase daily automated backups + pre-deployment `pg_dump` snapshot prior to applying new Flyway migrations.
- **Migration Discipline:**
  - Flyway runs automatically on startup in controlled order (`V1`..`Vn`).
  - `spring.jpa.hibernate.ddl-auto=validate` in `prod` profile so Hibernate never mutates production tables unexpectedly.
  - Zero destructive `DROP` migrations without explicit backup and rollback script.

---

## 4. ANDROID BUILD & RELEASE PIPELINE

1. **Flavor-Specific `BuildConfig` & Signing:**
   - `debug` buildType: `API_BASE_URL` defaults to `http://10.0.2.2:8080/` (overridable via `gradle.properties` / `local.properties` for physical-device LAN testing).
   - `release` buildType: `API_BASE_URL` points to `https://...`, `usesCleartextTraffic="false"` via `network_security_config.xml`, R8 minification (`isMinifyEnabled = true`) + resource shrinking enabled, release keystore loaded via CI secrets / `keystore.properties` (never committed).
2. **All 4 Independent Artifacts:**
   - `buyerRelease`, `sellerRelease`, `deliveryRelease`, `adminRelease` (APK & AAB).
3. **Crash Reporting:** Firebase Crashlytics integrated across all 4 flavors once Firebase project artifacts are configured.

---

## 5. GITHUB ACTIONS CI/CD

### Android CI (`.github/workflows/android-ci.yml`)
- Triggers on `push` / `pull_request` to `main`.
- Runs JDK 17 setup, Gradle cache, `./gradlew testBuyerDebugUnitTest testSellerDebugUnitTest testDeliveryDebugUnitTest testAdminDebugUnitTest`, `./gradlew assembleBuyerDebug assembleSellerDebug assembleDeliveryDebug assembleAdminDebug`, and `./gradlew lintBuyerDebug`.

### Backend CI (`.github/workflows/backend-ci.yml`)
- Triggers on `push` / `pull_request` to `main`.
- Runs JDK 21 setup, PostgreSQL + Redis service containers (or Testcontainers), `./mvnw test`, and basic dependency/secret scanning.
- **No automatic production deployment or live financial execution** without manual approval gates.
