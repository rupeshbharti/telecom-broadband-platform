# Project Execution Plan: Telecom Broadband Platform

**Project:** Telecom Broadband Platform (Full-Stack Spring Boot 3 + React 18)  
**Client Context:** Fictional Noida Fibre Broadband Provider  
**Reference Document:** [Product Requirements Document Telecom Broadband Platform.md](file:///c:/Users/RUPESH/.vscode/Rupesh/TelecomProject/Product%20Requirements%20Document%20Telecom%20Broadband%20Platform.md)  
**Target Delivery Window:** 6 Weeks (Phased Delivery)  
**Baseline Stack:** Java 21, Spring Boot 3.x, PostgreSQL 16, Flyway, React 18 (TypeScript + Vite), Tailwind CSS, Docker Compose  

---

## 1. Executive Summary & Delivery Scope

### 1.1 Objective
Deliver a production-grade, secure, multi-role prepaid broadband comparison, recharge, and network complaint triage platform. The platform consists of a Spring Boot 3 REST API (~45 endpoints), a role-aware React 18 SPA (Subscriber, Support Staff, Admin), deterministic messy-data ingestion mechanisms, and a one-command containerized deployment (`docker compose up --build`).

```
+---------------------------------------------------------------------------------------+
|                                TELECOM BROADBAND PLATFORM                             |
+---------------------------------------------------------------------------------------+
|  Frontend: React 18 + TS + Vite + TanStack Query + Tailwind CSS + Recharts (Nginx)   |
|  Security: Stateless JWT (HS256/RS256) + HttpOnly Refresh Cookie + RBAC + BOLA Checks  |
|  Backend: Spring Boot 3 (Java 21) + Spring Data JPA + Bucket4j + MapStruct + Actuator |
|  Data & Engine: PostgreSQL 16 + Flyway + Normalizer/Dedupe Engine + (Stretch: Redis 7)|
+---------------------------------------------------------------------------------------+
```

### 1.2 Scope Boundaries & Constraints
* **In-Scope:**
  * Core entities: Subscriber, Plan, PlanCircle, TelecomCircle, Tower, Recharge, UsageRecord, Complaint, PlanChange, AppUser, AuditLog/ImportRejection.
  * Deterministic data normalization (circle inference, tower code matching/aliasing, 30-min window complaint deduplication, recharge idempotency).
  * Method-level RBAC (`@PreAuthorize`) and strict object-level authorization (BOLA prevention) across USER, STAFF, and ADMIN roles.
  * 3 distinct web portal workflows: Subscriber Self-Service, Staff Triage/Support, Admin Master Data & Data Quality.
  * Automated testing suite targeting $\ge 75\%$ backend code coverage (JaCoCo) and end-to-end critical flow tests with Playwright.
* **Explicit Non-Goals:**
  * Real payment gateway integration (mock payment gateway with configurable failure rates will be used).
  * Native iOS/Android clients (API designed contract-first to support future mobile clients).
  * Live streaming network telemetry (seed/CSV batch ingestion only).
  * Multi-tenant billing and GST taxation engines.

---

## 2. Target Monorepo Architecture & File Structure

The project will be organized as a clean monorepo:

```
TelecomProject/
├── .github/
│   └── workflows/
│       ├── backend-ci.yml              # Maven build, unit/integration tests, JaCoCo check
│       └── frontend-ci.yml             # Linting, Vitest, build check, Playwright E2E
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/noidafibre/telecom/
│   │   │   │   ├── config/             # SecurityConfig, OpenApiConfig, CacheConfig, WebMvcConfig
│   │   │   │   ├── controller/         # RestControllers (Auth, Plan, Circle, Subscriber, Recharge, etc.)
│   │   │   │   ├── dto/                # Request/Response Java Records (validation annotated)
│   │   │   │   ├── entity/             # JPA Entities (@Entity, @Version, Auditing)
│   │   │   │   ├── exception/          # GlobalExceptionHandler, CustomExceptions, ErrorResponse
│   │   │   │   ├── importer/           # CSV parsers, RowNormalizers, StartupSeeder
│   │   │   │   ├── mapper/             # MapStruct interface mappers
│   │   │   │   ├── repository/         # Spring Data JPA Repositories + JpaSpecificationExecutor
│   │   │   │   ├── security/           # JwtService, JwtFilter, RateLimitFilter, RequestIdFilter, RBAC
│   │   │   │   └── service/            # Core business logic, DeduplicationEngine, TowerMatcher
│   │   │   └── resources/
│   │   │       ├── db/migration/       # V1__initial_schema.sql, V2__seed_master_data.sql, etc.
│   │   │       ├── application.yml     # Spring configuration
│   │   │       └── application-docker.yml
│   │   └── test/
│   │       ├── java/com/noidafibre/telecom/
│   │       │   ├── unit/               # Service & Normalizer logic unit tests
│   │       │   └── integration/        # Testcontainers PostgreSQL, MockMvc, Security/BOLA tests
│   │       └── resources/
│   │           └── application-test.yml
│   ├── pom.xml
│   └── Dockerfile
├── frontend/
│   ├── src/
│   │   ├── api/                        # Axios instance, interceptors, API service modules
│   │   ├── assets/                     # Logos, icons
│   │   ├── components/                 # UI components (Button, Modal, Table, Skeletons, Drawer)
│   │   │   ├── common/
│   │   │   ├── subscriber/
│   │   │   ├── staff/
│   │   │   └── admin/
│   │   ├── context/                    # AuthContext, ThemeContext
│   │   ├── hooks/                      # useAuth, usePlans, useComplaints, useDebounce
│   │   ├── layouts/                    # RootLayout, SubscriberLayout, StaffLayout, AdminLayout
│   │   ├── pages/                      # Role-specific route pages
│   │   ├── routes/                     # ProtectedRoute, role guard configuration
│   │   ├── types/                      # TypeScript schemas mirroring backend DTOs
│   │   ├── utils/                      # Currency formatters, date/IST formatters, error parsers
│   │   ├── App.tsx
│   │   └── main.tsx
│   ├── e2e/                            # Playwright specs
│   ├── package.json
│   ├── vite.config.ts
│   ├── tailwind.config.js
│   ├── nginx.conf                      # Production SPA routing + /api reverse proxy + security headers
│   └── Dockerfile
├── seed-data/
│   ├── master_plans.csv
│   ├── master_circles.csv
│   ├── master_towers.csv
│   └── messy_telecom_seed.csv          # Deliberately anomalous rows for ingestion test
├── load-tests/
│   └── k6-ipl-spike.js                 # k6 load testing script (200 RPS target)
├── docs/
│   ├── api/                            # openapi.yaml, openapi.json, Postman collection
│   └── architecture/                   # Diagrams, sequence charts
├── docker-compose.yml
├── docker-compose.override.yml
├── .env.example
└── README.md
```

---

## 3. Database Schema & Migration Blueprint

PostgreSQL 16 managed via Flyway. Flyway migrations enforce clean evolution from initial baseline to seed injection.

```mermaid
erDiagram
    APP_USER ||--o| SUBSCRIBER : "links to"
    TELECOM_CIRCLE ||--o{ SUBSCRIBER : "home circle"
    TELECOM_CIRCLE ||--o{ TOWER : "contains"
    TELECOM_CIRCLE ||--o{ PLAN_CIRCLE : "allocates"
    PLAN ||--o{ PLAN_CIRCLE : "configured per circle"
    SUBSCRIBER ||--o| PLAN : "active plan"
    SUBSCRIBER ||--o{ RECHARGE : "executes"
    PLAN ||--o{ RECHARGE : "selected plan"
    SUBSCRIBER ||--o{ USAGE_RECORD : "generates"
    TOWER ||--o{ USAGE_RECORD : "routes (nullable)"
    SUBSCRIBER ||--o{ COMPLAINT : "files"
    TOWER ||--o{ COMPLAINT : "linked tower (nullable)"
    COMPLAINT ||--o{ COMPLAINT : "parent complaint (dedupe)"
    SUBSCRIBER ||--o{ PLAN_CHANGE : "history"
```

### 3.1 Migration Plan
* **`V1__init_schema.sql`**:
  * Enable extensions: `CREATE EXTENSION IF NOT EXISTS "uuid-ossp";` and `CREATE EXTENSION IF NOT EXISTS "pg_trgm";`.
  * Create tables: `app_user`, `telecom_circle`, `tower`, `plan`, `plan_circle`, `subscriber`, `recharge`, `usage_record`, `complaint`, `plan_change`, `audit_log`, `import_rejection`.
  * Establish Foreign Keys with explicit `ON DELETE RESTRICT` or `ON DELETE SET NULL`.
* **`V2__indexes_and_optimizations.sql`**:
  * Natural unique keys: `subscriber(mobile)`, `subscriber(account_number)`, `plan(code)`, `telecom_circle(code)`, `tower(tower_code)`.
  * High-traffic composite indexes:
    * `plan_circle(circle_id, plan_id)`
    * `recharge(subscriber_id, created_at DESC)`
    * `usage_record(subscriber_id, usage_date DESC)`
    * `complaint(status, source, created_at)`
    * `complaint(dedupe_key)`
  * Trigram indexes:
    * `CREATE INDEX idx_trgm_plan_name ON plan USING gin (name gin_trgm_ops);`
    * `CREATE INDEX idx_trgm_subscriber_name ON subscriber USING gin (full_name gin_trgm_ops);`
    * `CREATE INDEX idx_trgm_complaint_desc ON complaint USING gin (description gin_trgm_ops);`
* **`V3__seed_baseline_data.sql`**:
  * Default circles (`DEL`, `UPE`, `UPW`, `HR`, `UNK`).
  * Default accounts (BCrypt cost 12): `admin`, `staff`, `user`.

---

## 4. Ingestion Engine & Core Algorithms

The platform must ingest messy, legacy telecom CSV data safely without failing the batch or losing critical records.

### 4.1 Ingestion Flowchart

```mermaid
flowchart TD
    A["Raw Ingestion Record"] --> B{"Syntax / Format Valid?"}
    B -- "No (Bad dates, negative amount)" --> C["Write to import_rejection with reason"]
    B -- "Yes" --> D{"Circle Code Valid?"}
    
    D -- "Invalid / Missing" --> E{"Infer from Subscriber Home Circle?"}
    E -- "Found" --> F["Set circle_id, flag circle_inferred=true"]
    E -- "Not Found" --> G{"Infer from Tower Session?"}
    G -- "Found" --> F
    G -- "Not Found" --> H["Assign Sentinel Circle 'UNK' + flag for review"]
    
    D -- "Valid" --> I{"Tower Code in Registry?"}
    F --> I
    H --> I
    
    I -- "Found" --> J["Link tower_id"]
    I -- "Not Found" --> K["Run Fuzzy Normalizer (whitespace/casing/padding)"]
    K -- "Match Found" --> J
    K -- "No Match" --> L["raw_tower_code = code, tower_id = NULL, status = UNMATCHED"]
    
    J --> M{"Is Duplicate Transaction / Complaint?"}
    L --> M
    M -- "Recharge PaymentRef Exists" --> N["Skip duplicate insert (Idempotent OK)"]
    M -- "Complaint Dedupe Key Exists (30-min window)" --> O["Mark status = DUPLICATE, set parent_complaint_id"]
    M -- "Fresh Record" --> P["Persist Clean Record to Database"]
```

### 4.2 Algorithm Details
1. **Circle Inference Engine**:
   $$\text{Circle} = \text{Coalesce}(\text{RawCircle}, \text{SubscriberHomeCircle}, \text{SessionTowerCircle}, \text{"UNK"})$$
   Any row falling back to inference or `UNK` sets `circle_inferred = true` and generates an audit record for staff review.
2. **Tower Resolution & Admin Back-fill**:
   * Normalization regex: strip leading/trailing whitespace, uppercase, remove hyphens/spaces, trim redundant leading zeros.
   * If unresolvable: set `tower_match_status = 'UNMATCHED'`. Admin maps `rawTowerCode` via `POST /api/v1/admin/data-quality/unmatched-towers/{rawCode}/map?towerId=X`. A single transactional query updates all historical records referencing that `rawTowerCode`.
3. **Complaint Deduplication**:
   $$\text{dedupeKey} = \text{SHA-256}(\text{subscriberId} + \text{towerIdentifier} + \text{category} + \lfloor \text{epochMinutes} / 30 \rfloor)$$
   If an open complaint exists with the same `dedupeKey` within the 30-minute window, link as child (`parent_complaint_id`) and set status to `DUPLICATE`.
4. **Recharge Idempotency**:
   The client submits an `Idempotency-Key: <UUID>` header. The backend checks for duplicate attempts within a 5-minute sliding window or identical `paymentRef`, returning the existing transaction receipt rather than executing a duplicate charge.

---

## 5. Security & RBAC Architecture

### 5.1 OWASP API Top 10 Mitigation Matrix

| Vulnerability | Threat in Telecom Domain | Enforcement Mechanism |
| :--- | :--- | :--- |
| **API1: BOLA / IDOR** | Subscriber accessing another user's usage, complaints, or recharges via `/subscribers/{id}` | Custom ownership validator `@PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or @securityService.isOwner(principal, #id)")`. Automated cross-user negative tests asserting 403 Forbidden. |
| **API2: Broken Authentication** | Token theft, brute force | 15-minute access tokens (memory-only in SPA), 7-day refresh token in `HttpOnly, Secure, SameSite=Strict` cookie, rotating refresh tokens with database revocation list, BCrypt cost 12. |
| **API3: Mass Assignment** | Subscriber self-assigning STAFF/ADMIN role or altering account balance | Request DTOs are strict Java records excluding `role`, `status`, `accountNumber`. Entity mapping strictly via MapStruct with unmapped target properties ignored. |
| **API4: Unrestricted Resource Consumption** | Scraping plan comparisons or DDoS on login | Bucket4j: Public login rate-limited to 5 requests/minute per IP; authenticated endpoints limited to 100 requests/minute per user. Enforced pagination `size <= 100`. |
| **API5: Broken Function Level Auth** | User accessing admin master data or staff complaint triage | Central `SecurityFilterChain` default-deny policy + explicit `@PreAuthorize("hasRole('ADMIN')")` on all administrative endpoints. |
| **API8: Security Misconfiguration** | Stack trace leaks, open Actuator | `@RestControllerAdvice` sanitizes all exceptions to standardized JSON error envelope containing `requestId`. Actuator exposure restricted to `health` and `info`. |

### 5.2 Standardized JSON Error Envelope
```json
{
  "timestamp": "2026-11-21T12:00:00+05:30",
  "status": 400,
  "error": "VALIDATION_FAILED",
  "message": "One or more fields failed validation",
  "path": "/api/v1/complaints",
  "requestId": "a1b2c3d4-e5f6-7890",
  "details": [
    {
      "field": "description",
      "message": "size must be between 10 and 1000 characters"
    }
  ]
}
```

---

## 6. End-to-End Implementation Roadmap (6-Week Phased Schedule)

```mermaid
gantt
    title Telecom Broadband Platform Execution Timeline
    dateFormat  YYYY-MM-DD
    section Phase 1: Foundation
    Repository & Docker Scaffold       :2026-11-23, 3d
    Flyway Schema & Entities           :2026-11-25, 4d
    Seed Importer & Messy Data Engine  :2026-11-28, 4d
    section Phase 2: Core API
    Auth & JWT Security Subsystem      :2026-12-01, 3d
    Plan & Circle Endpoints            :2026-12-03, 3d
    Recharge & Idempotency Engine      :2026-12-06, 3d
    Usage & Complaint Triage Engine    :2026-12-08, 4d
    section Phase 3: Security & Polish
    BOLA Auditing & Rate Limiting      :2026-12-12, 3d
    OpenAPI Documentation & Actuator   :2026-12-14, 2d
    section Phase 4: Frontend Web App
    Vite + Tailwind + Layouts + Auth   :2026-12-08, 4d
    Subscriber Portal & Compare Matrix :2026-12-12, 5d
    Recharge Flow & Usage Charts       :2026-12-17, 4d
    Staff Portal & Dedupe Merge UI     :2026-12-21, 4d
    Admin Master Data & Data Quality   :2026-12-24, 4d
    section Phase 5: Testing & QA
    JaCoCo 75% Coverage Hardening      :2026-12-28, 4d
    Vitest & Playwright E2E Suite      :2026-12-30, 4d
    Postman Collection Generation      :2027-01-02, 2d
    section Phase 6 & 7: Stretch & Release
    Redis Caching & k6 Load Test       :2027-01-03, 3d
    Documentation, Runbooks & Handover :2027-01-05, 3d
```

### Phase 1: Architecture, Infrastructure & Ingestion Foundation (Week 1)
* **Deliverables:**
  1. Monorepo initialization with root Maven and Vite project scaffolds.
  2. Baseline `docker-compose.yml` supporting PostgreSQL 16 and optional Redis 7.
  3. Flyway migrations (`V1`, `V2`, `V3`) implementing 3NF schema, unique/composite indexes, trigram indexes, and optimistic locking (`@Version`).
  4. Core JPA entities and MapStruct mappers.
  5. Deterministic ingestion engine:
     * `RowNormalizer` implementations with unit test coverage.
     * Circle inference fallback logic.
     * Tower code fuzzy matching and unmatched tracking.
     * Startup seed runner that loads `messy_telecom_seed.csv` idempotently.
* **Exit Gate:** `mvn clean compile test` passes; database migrates cleanly and seed records populate with audit logs.

### Phase 2: Core REST API Surface (Week 2)
* **Deliverables:**
  1. Spring Data JPA Repositories with `JpaSpecificationExecutor` for dynamic filtering.
  2. Public & Authenticated Plan Catalog:
     * `GET /api/v1/plans` (filters: circle, price range, validity, quota, keyword, sort, pagination).
     * `GET /api/v1/plans/compare?ids=1,2,3&circle=UPE` (side-by-side comparison matrix calculation).
  3. Subscriber & Self-Service API:
     * `GET /api/v1/subscribers/me`, `GET /api/v1/subscribers/{id}/plan-history`.
     * `POST /api/v1/recharges` with `Idempotency-Key` validation and mock payment provider.
  4. Usage & Analytics API:
     * `GET /api/v1/usage/me` with daily/monthly aggregations.
  5. Complaint Management & Deduplication:
     * `POST /api/v1/complaints` with 30-minute deduplication hashing.
     * `PATCH /api/v1/complaints/{id}/status`, `POST /api/v1/complaints/{id}/merge`.
* **Exit Gate:** All core endpoints return standardized pagination envelopes; mock tests verify deduplication and recharge idempotency.

### Phase 3: Security Hardening, Observability & Documentation (Week 3)
* **Deliverables:**
  1. Stateless JWT authentication filter with token rotation and revocation check.
  2. Method-level security annotations (`@PreAuthorize`) and BOLA ownership service.
  3. Bucket4j rate-limiting filter with IP and user token buckets; HTTP 429 response formatting.
  4. Global exception handler (`@RestControllerAdvice`) emitting uniform error responses.
  5. `RequestIdFilter` inserting trace IDs into SLF4J MDC and echoing `X-Request-Id` headers.
  6. OpenAPI 3.0 configuration with springdoc-openapi, generating Swagger UI at `/swagger-ui.html` with Bearer auth support.
* **Exit Gate:** Security tests verify that unauthorized or cross-subscriber requests are blocked with 401/403.

### Phase 4: Full-Stack Frontend Development (Weeks 3 to 5)
* **Deliverables:**
  1. **Core Client Architecture:**
     * Axios client with request/response interceptors (Bearer token attachment, 401 silent token refresh loop, error normalization).
     * React Router v6 with `RoleGuard` wrapper components.
     * Global layout with light/dark theme toggle, user profile avatar, and responsive navigation drawer.
  2. **Subscriber Portal:**
     * Dashboard: active plan card, remaining quota gauge, 30-day usage sparkline, quick actions.
     * Plan Catalog: multi-facet filter sidebar synchronized with URL query params, card grid, sticky comparison tray (up to 3 plans).
     * Plan Comparison Matrix: tabular comparison with best-value badges and direct recharge triggers.
     * 3-Step Recharge Modal: plan review, mock payment execution, idempotent submission, receipt generator.
     * Usage Analytics: Recharts area chart for daily data volume and session counts.
     * Complaint Submission: form with instant feedback banner if `duplicateOf` parent is returned.
  3. **Support Staff Portal:**
     * Subscriber 360 search with instant autocomplete by mobile, account number, or name.
     * Complaint Triage Queue: multi-status filter, source badges (APP, CALL_CENTRE, WEB), duplicate indicators, merge modal.
     * Recharge Audit Log: filterable table with "needs review" badge for inferred circles and client-side CSV export.
  4. **Admin Portal:**
     * Master Data Management: CRUD tables for Plans (with circle-specific price overrides), Circles, and Towers.
     * User & Role Administration: role assignment and account deactivation (with self-demotion prevention).
     * Data Quality Dashboard: CSV import upload interface, rejection report download, and unmatched tower alias mapping tool.
* **Exit Gate:** Complete web application functioning across desktop and mobile viewports (360px+); WCAG 2.1 AA keyboard navigation verified.

### Phase 5: Verification, Quality Assurance & Test Coverage (Week 5)
* **Deliverables:**
  1. **Backend Integration Testing:** Testcontainers PostgreSQL test suite verifying happy paths, edge cases, messy data ingestion, and BOLA attack vectors.
  2. **Code Coverage Enforcement:** JaCoCo configuration failing Maven builds if line coverage is below 75%.
  3. **Frontend Component Testing:** Vitest and React Testing Library tests for form validations, filter sync, and auth state.
  4. **End-to-End Playwright Automation:** Automated test scripts covering:
     * User registration and login.
     * Plan comparison and recharge flow.
     * Complaint submission returning duplicate warning.
     * Staff merging two complaints.
     * Admin creating a plan and mapping an unmatched tower.
  5. **Postman Workspace:** Exported Postman Collection with pre-request auth scripts storing access tokens for demo personas (`admin`, `staff`, `user`).
* **Exit Gate:** JaCoCo report $\ge 75\%$; all Playwright E2E suites passing in headless CI mode.

### Phase 6 & 7: Stretch Goals, Performance Tuning & Project Polish (Week 6)
* **Deliverables:**
  1. **Redis Caching Integration (Stretch):**
     * Spring Cache configured on `GET /api/v1/plans` and `GET /api/v1/plans/compare` partitioned by circle.
     * Cache eviction via Spring event listeners on plan modification/deletion.
  2. **Load & Stress Testing:**
     * k6 script modeling an IPL-season spike (90% catalog reads, 10% recharges; ramp-up to 300 VUs).
     * Performance report validating $\ge 200\text{ RPS}$ sustained at $p95 < 300\text{ ms}$.
  3. **Packaging & Release Documentation:**
     * Multi-stage Docker builds optimized for minimal image footprint.
     * Root `README.md` containing architectural diagram, quick-start guide, demo credentials table, and troubleshooting tips.
     * Monorepo sanity check: `docker compose up --build` boots the full system from cold storage.
* **Exit Gate:** Final system demo ready, containerized environment validated, documentation complete.

---

## 7. Quality Assurance & Testing Matrix

```
+---------------------------------------------------------------------------------------+
|                                    TESTING PYRAMID                                    |
+---------------------------------------------------------------------------------------+
|  E2E Tests (Playwright): Critical user journeys across Subscriber, Staff, Admin      |
|  Integration Tests (SpringBootTest + Testcontainers): REST Endpoints, BOLA, DB Rules  |
|  Unit Tests (JUnit 5 + Mockito + Vitest): Business logic, Normalizers, Form validation |
+---------------------------------------------------------------------------------------+
```

### 7.1 Backend Test Coverage Criteria
* **JaCoCo Target:** $\ge 75\%$ instruction and branch coverage.
* **Mandatory Test Cases:**
  * `NormalizerTest`: Verification that missing circle defaults to home circle, then tower session, then `UNK`.
  * `DeduplicationTest`: Assertion that two complaints submitted within 29 minutes with matching parameters yield a single master record and one child marked `DUPLICATE`.
  * `IdempotencyTest`: Concurrency test firing duplicate recharge requests with identical `Idempotency-Key` resulting in exactly one persisted transaction.
  * `BolaSecurityTest`: Negative test asserting that `user` accessing `GET /api/v1/subscribers/2/usage` receives 403 Forbidden.
  * `RateLimitTest`: Rapid loop hitting `/api/v1/auth/login` receiving 429 Too Many Requests on the 6th call.

### 7.2 Frontend Testing Standards
* Form validation unit tests (React Hook Form + Zod) ensuring invalid mobile numbers or short complaint descriptions are blocked client-side.
* Error boundary and toast alert assertions during mock 500 or 401 scenarios.
* Visual and accessibility auditing via Axe Core in Playwright tests to guarantee WCAG 2.1 AA compliance.

---

## 8. DevOps, Containerization & CI/CD Strategy

### 8.1 Docker Composition

```
                    +--------------------+
                    |   User / Browser   |
                    +---------+----------+
                              | Port 3000
                              v
                    +--------------------+
                    |  frontend (Nginx)  |
                    +---------+----------+
                              | Proxy /api/ -> :8080
                              v
                    +--------------------+
                    |  backend (Spring)  |
                    +----+----------+----+
                         |          |
            Port 5432    |          |   Port 6379
                         v          v
                  +----------+  +---------+
                  | postgres |  |  redis  |
                  +----------+  +---------+
```

* **Backend Multi-Stage Build:**
  * Build stage: `maven:3.9-eclipse-temurin-21` compiling classes and running tests.
  * Runtime stage: `eclipse-temurin:21-jre-alpine` running as a non-root `appuser`.
* **Frontend Multi-Stage Build:**
  * Build stage: `node:20-alpine` compiling TypeScript and generating Vite bundle.
  * Runtime stage: `nginx:alpine` serving static assets and reverse-proxying `/api/` to `backend:8080`.
* **One-Command Boot:**
  ```bash
  docker compose up --build
  ```
  Health checks ensure PostgreSQL is ready before Spring Boot starts, and Spring Boot is responsive before Nginx routes traffic.

### 8.2 GitHub Actions Workflows
* **`backend-ci.yml`**: Runs on push/PR to `main`. Executes `mvn clean verify`, enforces JaCoCo coverage threshold, builds Docker image.
* **`frontend-ci.yml`**: Runs ESLint, Vitest, TypeScript type check, and compiles static assets.

---

## 9. Risk Management & Governance Matrix

| Risk Identified | Probability | Severity | Mitigation Strategy |
| :--- | :--- | :--- | :--- |
| **Ambiguity in messy data inference causes bad record linkage** | Medium | High | Maintain immutable raw values in `rawTowerCode` and log all decisions in `audit_log`. Normalizers must be pure functions with extensive unit tests. |
| **BOLA security vulnerability exposes subscriber PII** | Medium | Critical | Enforce service-layer ownership validations on all entity access paths. Implement automated integration tests testing cross-tenant ID access. |
| **Token leakage through XSS in React SPA** | Low | High | Refresh tokens stored strictly in `HttpOnly, Secure, SameSite=Strict` cookies. Never write tokens to `localStorage` or `sessionStorage`. Configure strict Content-Security-Policy headers in Nginx. |
| **Double charges caused by UI re-clicking or network retries** | Medium | High | Frontend enforces disabled button states during submission. Backend enforces strict `Idempotency-Key` headers stored in Redis/DB with unique constraint. |
| **Cache inconsistency leading to stale plan pricing** | Medium | Medium | Automated cache eviction triggered by Spring ApplicationEvents upon plan updates or circle price overrides. Short default TTL (5 minutes). |
| **Scope creep during 6-week timeframe** | High | Medium | Strict prioritization: Core CRUD, security, dedupe, and subscriber UI are mandatory; Redis caching, k6 load testing, and dark mode theme are designated stretch goals. |

---

## 10. Definition of Done (DoD) & Acceptance Criteria

Before any epic or phase is marked complete, it must meet the following criteria:

- [ ] **Functional Integrity:** All specified REST endpoints pass validation, business logic, and error handling criteria.
- [ ] **Messy Data Resilience:** Dirty data is ingested without unhandled exceptions; missing circle codes and unmatched towers are logged and reportable.
- [ ] **Security Compliance:** All endpoints enforce JWT authentication and RBAC; BOLA negative tests pass; rate limits trigger 429 errors when exceeded.
- [ ] **Quality Benchmark:** Backend JaCoCo coverage meets or exceeds 75%; critical frontend user journeys verified via Playwright E2E.
- [ ] **API Documentation:** OpenAPI specification is complete and accessible via Swagger UI at `/swagger-ui.html`.
- [ ] **Zero Unhandled 500s:** Global exception handler captures all exceptions and formats them into standard error envelopes with `requestId`.
- [ ] **Containerization:** The entire application stack builds and initializes cleanly via `docker compose up --build` with demo data pre-seeded.
- [ ] **Documentation:** Setup runbook, demo credentials table, and architecture diagrams documented in `README.md`.
