# Telecom Broadband Platform

> Production-grade prepaid broadband plan comparison, idempotent recharge, and network complaint triage platform for the fictional Noida Fibre Broadband Provider.

---

## Architecture Overview

```
  Browser (React 18 SPA)
         |
         v
  +--------------+   /api/*     +-----------------------------------+
  | Nginx / Vite | -----------> |        Spring Boot 3 API          |
  +--------------+              |-----------------------------------|
                                | Filters: RequestId -> JWT ->      |
                                |          RateLimit (Bucket4j)     |
                                | Controllers -> Services ->        |
                                | Normalizers / Dedupe -> JPA Repos |
                                +-----------------+-----------------+
                                                  |
                                          +-------v-------+
                                          | PostgreSQL 17 |
                                          +---------------+
```

### Key Capabilities
* **Role-Aware Web Portal:** Dedicated workflows for **Subscribers (`USER`)**, **NOC Support Staff (`STAFF`)**, and **Administrators (`ADMIN`)**.
* **Plan Catalog & Comparison:** Multi-facet filtering (`circle`, `maxPrice`, `validity`, `minDataGb`, `q`) and side-by-side matrix highlighting lowest tariff, fastest speed, cost/GB, and cost/day.
* **Idempotent Recharges:** `Idempotency-Key` enforcement (5-minute window) with circle-override pricing and mock gateway failure/retry testing.
* **Messy-Data Normalization & Deduplication:**
  * **Circle Fallback Cascade:** Raw circle -> Subscriber home circle -> Tower circle -> Sentinel `UNK` (`circle_inferred = true`).
  * **Unmatched Tower Aliasing:** Preserves unknown tower codes in `rawTowerCode` and supports transactional admin backfill mapping.
  * **30-Minute Complaint Deduplication:** SHA-256 `dedupeKey` links duplicate app, call-centre, and web complaints to one master ticket.
  * **CSV Importer:** `POST /api/v1/admin/imports` logs malformed rows to `import_rejection` without aborting the batch.
* **Security & Observability:** Stateless HS256 JWT (15m) + rotating `HttpOnly` refresh cookies (7d), `@PreAuthorize` RBAC, BOLA ownership checks (`@bola.*`), Bucket4j rate limiting (`429 Retry-After`), and `X-Request-Id` MDC correlation.

---

## Monorepo Structure

```
TelecomProject/
├── .github/workflows/ci.yml       # GitHub Actions (backend JaCoCo gate + frontend build/test)
├── backend/                       # Spring Boot 3.3.5 REST API (Java 17, Maven Wrapper)
│   ├── src/main/resources/db/migration/  # Flyway V1–V4 SQL migrations
│   └── Dockerfile                 # Multi-stage non-root JRE image
├── frontend/                      # React 18 + TypeScript + Vite + Tailwind CSS
│   ├── nginx.conf                 # Production SPA routing + /api proxy + CSP headers
│   └── Dockerfile                 # Multi-stage Node -> Nginx image
├── seed-data/
│   └── messy_telecom_seed.csv     # Sample CSV with deliberate anomalies
├── load-tests/
│   └── k6-ipl-spike.js            # k6 load test (300 VUs, 90% reads / 10% recharges)
├── docs/api/
│   └── postman_collection.json    # Postman collection with auto-token scripts
├── docker-compose.yml             # Full-stack Compose (postgres, optional redis, backend, frontend)
└── .env.example
```

---

## Quick Start

### Option A: Local Development (PostgreSQL + Maven Wrapper + Vite)

1. **Database:** Ensure PostgreSQL 16/17 is running on `localhost:5432` with database `telecom_broadband`.
2. **Backend API (`http://localhost:8080`):**
   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```
   * Swagger UI: `http://localhost:8080/swagger-ui.html`
   * Health Check: `http://localhost:8080/actuator/health`
3. **Frontend Web App (`http://localhost:3000`):**
   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

### Option B: Docker Compose (One-Command Stack)

```bash
cp .env.example .env
docker compose up --build
```
* Frontend: `http://localhost:3000`
* Backend API: `http://localhost:8080`
* Swagger UI: `http://localhost:8080/swagger-ui.html`

---

## Demo Credentials (Pre-seeded in `V3`)

| Username | Password | Role | Access Scope |
| :--- | :--- | :--- | :--- |
| `user` | `user123` | **USER** | Subscriber self-service (`SUB-NOIDA-10001`, circle `UPE`) |
| `staff` | `staff123` | **STAFF** | NOC triage, subscriber search, complaint merge, recharge CSV export |
| `admin` | `admin123` | **ADMIN** | Master plan/circle/tower CRUD, user management, CSV imports, data quality |

---

## Testing & Quality Verification

* **Backend (Unit + Integration + JaCoCo 75% Gate):**
  ```powershell
  cd backend
  .\mvnw.cmd verify
  ```
  * Verified: **28 tests passed**, **85.36% JaCoCo line coverage**.
* **Frontend (Vitest + TypeScript + Vite Build):**
  ```powershell
  cd frontend
  npm test
  npm run build
  ```
* **Load Testing (k6):**
  ```bash
  k6 run load-tests/k6-ipl-spike.js
  ```
