# Product Requirements Document: Telecom Broadband Platform

**Full-stack scope: Spring Boot REST API + React web frontend**

*Client: Fictional Noida Fibre Broadband Provider · Status: Ready for Development · Version 2.0*

## 1. Document Control and Overview

| Field | Value |
| --- | --- |
| Project name | Telecom Broadband Platform (API backend + web frontend) |
| Client | Fictional Noida Fibre Broadband Provider |
| Consumers | Web app (this PRD), mobile app teams (via the same API) |
| Backend | Java 21, Spring Boot 3.x |
| Frontend | React 18 + TypeScript + Vite |
| Status | Ready for development |

**Core objective.** Design, build, secure, test and containerize a production-grade prepaid broadband plan comparison and recharge platform. The backend exposes a documented REST API with JWT auth and RBAC. The frontend gives three kinds of users (Subscriber, Staff, Admin) a role-aware web application on top of that API.

**Problem statement.** Subscribers struggle to compare prepaid plans across telecom circles, recharge reliably, and raise network complaints. Staff lose time on duplicate complaints (the same fault logged via app and call centre). Operations data is messy: missing circle codes, unknown tower IDs, duplicates. The platform must ingest, normalize and expose this data safely.

**Goals**

- Deliver at least 15 REST endpoints (this PRD specifies about 45) with CRUD, search, filtering, pagination and sorting.
- Enforce stateless JWT auth with strict RBAC and object-level authorization.
- Handle messy data gracefully and transparently, with an audit trail.
- Provide a polished, accessible, responsive web UI covering every role's core workflows.
- Run the entire stack with one command: `docker compose up`.
- Achieve at least 75% automated test coverage; stretch: Redis caching and 200 RPS at under 300 ms.

**Non-goals**

- Real payment gateway integration (a mock payment provider is used).
- Native mobile apps (the API must support them, but they are out of scope).
- Real-time network telemetry ingestion; usage and tower data come from seed/CSV imports.
- Multi-tenant billing, invoicing and GST reporting.

## 2. Personas and User Stories

### 2.1 Personas

| Persona | Description | Primary needs |
| --- | --- | --- |
| **Subscriber (USER)** | Home broadband customer in a given circle | Compare plans, recharge, see usage, raise and track complaints |
| **Support Staff (STAFF)** | Call-centre / NOC agent | Manage subscribers, triage and merge duplicate complaints, view recharge logs |
| **Administrator (ADMIN)** | Product/ops owner | Manage plans, circles, towers, users and roles; override master data; view audit trail |

### 2.2 Key user stories

**Subscriber**

- As a subscriber, I can register, log in and see my profile and active plan.
- As a subscriber, I can filter plans for my circle by price, validity and data quota, and compare up to 3 side by side.
- As a subscriber, I can recharge with a chosen plan and see confirmation and history.
- As a subscriber, I can view my daily/monthly usage with charts.
- As a subscriber, I can log a complaint and track its status; I am told if it matches an existing open complaint.

**Staff**

- As staff, I can search subscribers by mobile number, account ID or name.
- As staff, I can see a complaint queue filtered by status and source (APP, CALL\_CENTRE, WEB), and merge duplicates.
- As staff, I can resolve complaints with notes and view recharge logs.

**Admin**

- As an admin, I can create, update, deactivate and delete plans and circles.
- As an admin, I can manage users and roles and override master data (e.g. tower registry).
- As an admin, I can review data-quality reports (rejected rows, unmatched towers) from imports.

## 3. Functional Requirements: Backend

### 3.1 Core domain entities

| Entity | Purpose | Key fields |
| --- | --- | --- |
| **Subscriber** | Customer account | id, accountNumber (unique), fullName, mobile (unique), email, circleId, activePlanId, status, createdAt |
| **Plan** | Prepaid broadband plan | id, code (unique), name, price, validityDays, dataQuotaGb, speedMbps, fupSpeedMbps, ottBenefits, active |
| **PlanCircle** | Plan availability and price per circle | planId, circleId, priceOverride |
| **TelecomCircle** | Service region | id, code (unique, e.g. UPE, DEL), name, state |
| **Tower** | Master tower registry | id, towerCode (unique), circleId, lat, lng, status |
| **Recharge** | Recharge transaction | id, subscriberId, planId, circleId (nullable, see 3.3), amount, status, paymentRef, createdAt |
| **UsageRecord** | Usage log | id, subscriberId, towerId (nullable), usageDate, dataUsedMb, sessionCount |
| **Complaint** | Network complaint | id, subscriberId, towerId (nullable), rawTowerCode, category, description, status, source, dedupeKey, parentComplaintId, createdAt |
| **PlanChange** | Plan-change history | id, subscriberId, fromPlanId, toPlanId, changedAt |
| **AppUser** | Login identity | id, username, passwordHash, role, subscriberId (nullable), enabled |
| **AuditLog / ImportRejection** | Trace of data overrides and rejected import rows | id, entityType, entityId, action, actor, detail, createdAt |

### 3.2 Schema and indexing

- Normalized (3NF) schema on PostgreSQL 16; migrations via Flyway.
- Unique indexes: subscriber.mobile, subscriber.accountNumber, plan.code, circle.code, tower.towerCode.
- Composite indexes: `plan_circle(circle_id, plan_id)`, `recharge(subscriber_id, created_at DESC)`, `usage(subscriber_id, usage_date)`, `complaint(status, source, created_at)`, `complaint(dedupe_key)`.
- Trigram (`pg_trgm`) or GIN indexes for keyword search on plan name, subscriber name and complaint description.
- Foreign keys with explicit ON DELETE behaviour; soft delete (`deleted_at`) for subscribers and complaints, hard delete for plans without recharge history.
- Optimistic locking (`@Version`) on Plan and Complaint to avoid lost updates.

### 3.3 Messy data handling

Seed data is derived from usage logs, recharge histories, network complaints and plan-change records (CSV). The import pipeline (`POST /api/v1/admin/imports`, plus a startup seeder) applies deterministic rules and logs every decision.

| Anomaly | Rule | Outcome |
| --- | --- | --- |
| **Recharge with missing/invalid circle code** | 1) Try to infer from the subscriber's home circle. 2) Else infer from the tower on the linked session, if any. 3) Else assign the sentinel circle `UNK` | Record is kept, `circle_inferred=true` or circle = UNK; flagged for staff review; never dropped |
| **Tower ID not in master registry** | Store `rawTowerCode`, set `tower_id = NULL`, set `tower_match_status = UNMATCHED`. Optional fuzzy match (case/whitespace/zero-padding normalization) before giving up | Record kept; appears in the "Unmatched towers" admin report; admin can map it to a real tower, which back-fills all rows with that raw code |
| **Duplicate complaint via app and call centre** | Compute `dedupeKey = hash(subscriberId + towerId-or-rawTowerCode + category + 30-minute time bucket)`. If an open complaint with the same key exists within the window, link the new one as `parentComplaintId` and mark `DUPLICATE` | Staff see one master complaint with N linked reports; the subscriber sees one status; no data is lost |
| **Malformed rows** (bad dates, negative amounts) | Reject row, write to `import_rejection` with reason | Import summary returns accepted/rejected counts |
| **Duplicate recharges** (same paymentRef) | Idempotency on `paymentRef` | Second insert is ignored and reported |

All rules live in dedicated, unit-tested normalizer classes (not in controllers or SQL scripts), so they are defensible and testable.

### 3.4 API surface

Base path `/api/v1`. All list endpoints support `page` (0-based), `size` (default 20, max 100) and `sort=field,asc|desc`. Responses for lists use a standard envelope:

```json
{ "content": [...], "page": 0, "size": 20, "totalElements": 134, "totalPages": 7, "sort": "price,asc" }
```

**Auth**

| Method | Path | Role | Description |
| --- | --- | --- | --- |
| POST | /auth/register | Public | Self-register a subscriber account (links by mobile/account number) |
| POST | /auth/login | Public | Returns access token (15 min) and refresh token (7 days) |
| POST | /auth/refresh | Public | Rotate tokens |
| POST | /auth/logout | Any | Revoke refresh token |
| GET | /auth/me | Any | Current user and role |

**Plans**

| Method | Path | Role | Description |
| --- | --- | --- | --- |
| GET | /plans | USER, STAFF, ADMIN | List with filters: `circle`, `minPrice`, `maxPrice`, `validity`, `minDataGb`, `q`; sort and pagination |
| GET | /plans/{id} | Any authenticated | Plan detail |
| GET | /plans/compare?ids=1,2,3&circle=UPE | Any authenticated | Side-by-side comparison (2 to 3 plans) |
| POST | /plans | ADMIN | Create plan |
| PUT | /plans/{id} | ADMIN | Update plan |
| DELETE | /plans/{id} | ADMIN | Delete or deactivate plan |

**Circles and towers**

| Method | Path | Role | Description |
| --- | --- | --- | --- |
| GET | /circles | Any authenticated | List circles |
| POST / PUT / DELETE | /circles, /circles/{id} | ADMIN | Circle management |
| GET | /towers | STAFF, ADMIN | Search and filter towers by circle/status |
| POST / PUT | /towers, /towers/{id} | ADMIN | Master tower registry overrides |
| GET | /admin/data-quality/unmatched-towers | ADMIN | Unmatched tower codes with row counts |
| POST | /admin/data-quality/unmatched-towers/{rawCode}/map | ADMIN | Map raw code to a tower and back-fill |

**Subscribers**

| Method | Path | Role | Description |
| --- | --- | --- | --- |
| GET | /subscribers | STAFF, ADMIN | Search (`q` by name, mobile, account), filter by circle/status |
| GET | /subscribers/{id} | STAFF, ADMIN, owner USER | Detail (BOLA-checked) |
| POST | /subscribers | STAFF, ADMIN | Create |
| PUT | /subscribers/{id} | STAFF, ADMIN, owner USER (limited fields) | Update |
| DELETE | /subscribers/{id} | ADMIN | Soft delete |
| GET | /subscribers/me | USER | Own profile shortcut |
| GET | /subscribers/{id}/plan-history | STAFF, ADMIN, owner | Plan-change history |

**Recharges**

| Method | Path | Role | Description |
| --- | --- | --- | --- |
| POST | /recharges | USER (own), STAFF | Initiate recharge (requires `Idempotency-Key` header) |
| GET | /recharges | STAFF, ADMIN | Recharge log with filters (status, circle, date range, subscriber) |
| GET | /recharges/me | USER | Own recharge history |
| GET | /recharges/{id} | STAFF, ADMIN, owner | Detail |

**Usage**

| Method | Path | Role | Description |
| --- | --- | --- | --- |
| GET | /usage/me | USER | Own usage, filter by date range, group by day/month |
| GET | /subscribers/{id}/usage | STAFF, ADMIN | Subscriber usage |
| POST | /usage | ADMIN | Ingest a usage record (bulk via import) |

**Complaints**

| Method | Path | Role | Description |
| --- | --- | --- | --- |
| POST | /complaints | USER, STAFF | Log complaint; returns `duplicateOf` if deduplicated |
| GET | /complaints | STAFF, ADMIN | Search (`q`) and filter (`status`, `source`, `circle`, `category`, date range) |
| GET | /complaints/me | USER | Own complaints |
| GET | /complaints/{id} | STAFF, ADMIN, owner | Detail with linked duplicates |
| PATCH | /complaints/{id}/status | STAFF, ADMIN | OPEN, IN\_PROGRESS, RESOLVED, CLOSED with resolution note |
| POST | /complaints/{id}/merge | STAFF, ADMIN | Manually merge duplicates into a parent |
| DELETE | /complaints/{id} | ADMIN | Soft delete |

**Admin**

| Method | Path | Role | Description |
| --- | --- | --- | --- |
| GET / POST / PUT / DELETE | /admin/users, /admin/users/{id} | ADMIN | User and role administration |
| POST | /admin/imports | ADMIN | Upload CSV seed/import; returns accepted/rejected summary |
| GET | /admin/audit-logs | ADMIN | Paginated audit trail |
| GET | /admin/stats | STAFF, ADMIN | Dashboard aggregates (recharges/day, open complaints, top plans) |

**Operational**

`GET /actuator/health` (public), `GET /actuator/info`, Swagger UI at `/swagger-ui.html`, OpenAPI JSON at `/v3/api-docs`.

## 4. Functional Requirements: Frontend

### 4.1 Frontend stack

| Concern | Choice |
| --- | --- |
| Framework | React 18, TypeScript, Vite |
| Routing | React Router v6 with role-guarded routes |
| Server state | TanStack Query (caching, pagination, retries) |
| Forms and validation | React Hook Form + Zod (mirrors backend Bean Validation rules) |
| UI | Tailwind CSS + a component library (shadcn/ui or MUI) |
| Charts | Recharts |
| HTTP | Axios with interceptors (auth header, 401 refresh, error normalization) |
| Testing | Vitest + React Testing Library; Playwright for E2E |
| Serving | Nginx container, reverse-proxying `/api` to the backend (avoids CORS in Docker) |

### 4.2 Information architecture and routes

| Route | Role | Screen |
| --- | --- | --- |
| `/login`, `/register` | Public | Auth screens |
| `/` | USER | Subscriber dashboard |
| `/plans` | USER | Plan catalog with filters |
| `/plans/compare` | USER | Side-by-side comparison |
| `/recharge` | USER | Recharge flow |
| `/usage` | USER | Usage analytics |
| `/complaints`, `/complaints/new` | USER | My complaints and new complaint form |
| `/staff` | STAFF, ADMIN | Staff dashboard |
| `/staff/subscribers`, `/staff/subscribers/:id` | STAFF, ADMIN | Subscriber search and detail |
| `/staff/complaints`, `/staff/complaints/:id` | STAFF, ADMIN | Complaint queue and detail with merge |
| `/staff/recharges` | STAFF, ADMIN | Recharge log |
| `/admin/plans`, `/admin/circles`, `/admin/towers` | ADMIN | Master data management |
| `/admin/users` | ADMIN | User and role management |
| `/admin/data-quality` | ADMIN | Import results, unmatched towers, audit log |
| `/403`, `/404` | Any | Error pages |

### 4.3 Screen requirements

**Login and registration.** Username/password; inline validation; clear error on 401; rate-limit (429) message with retry time. After login, redirect by role (USER to `/`, STAFF to `/staff`, ADMIN to `/admin/plans`).

**Subscriber dashboard.** Cards for active plan (name, validity left, data left), last recharge, open complaints count; quick actions (Recharge, Compare plans, Report issue); a 30-day usage sparkline.

**Plan catalog.** Filter sidebar (circle defaults to the subscriber's circle, price slider, validity, minimum data quota, keyword search); sort dropdown (price, validity, data, speed); paginated card grid; "Add to compare" checkbox (max 3, sticky compare tray); skeleton loaders; empty state with a "Clear filters" action. Filter state lives in the URL query string so views are shareable.

**Plan comparison.** Table of 2 to 3 plans with rows for price, validity, data, speed, post-FUP speed, OTT benefits, cost per GB and cost per day; best value per row is highlighted; "Recharge with this plan" button per column.

**Recharge flow.** 3 steps: select plan, review summary (amount, validity, circle), confirm via mock payment. Generates an `Idempotency-Key` per attempt to prevent double charge on double-click; success page shows receipt and reference; failure page offers retry.

**Usage analytics.** Date-range picker, daily/monthly toggle, area chart for data usage, session count, and a simple summary (total, average per day, peak day).

**Complaints (subscriber).** Form: category, tower code (optional, free text), description (min 10 chars). If the API returns `duplicateOf`, show a banner: "We already have an open report for this issue; yours has been linked to it" with the shared status. List view with status chips and a detail page with a status timeline.

**Staff: subscriber search.** Single search box (name, mobile, account), results table with pagination and sort, detail page with profile, plan history, recent recharges, usage and complaints.

**Staff: complaint queue.** Table with filters (status, source, circle, category, date), source badges (APP, CALL\_CENTRE, WEB), duplicate-count badge. Detail page: master complaint, linked duplicates, status change with required resolution note, "Merge into…" dialog with search for a parent complaint.

**Staff: recharge log.** Filterable, exportable (CSV, client-side from current filters) table; rows with inferred or UNK circle show a "needs review" badge.

**Admin: master data.** CRUD tables with create/edit modal forms, delete confirmation, optimistic UI with rollback on error. Plans: toggle active, per-circle availability and price override.

**Admin: users.** List, create, change role, enable/disable. An admin cannot demote or disable themselves.

**Admin: data quality.** Import upload (CSV) with accepted/rejected summary and a downloadable rejection report; unmatched towers table with a "Map to tower" action; audit log viewer.

### 4.4 Frontend auth and security

- Access token held in memory; refresh token in an `HttpOnly`, `Secure`, `SameSite=Strict` cookie (preferred) or, if the API returns it in the body, in memory only with silent refresh. No tokens in `localStorage`.
- Axios interceptor: attach `Authorization: Bearer`, on 401 attempt one refresh then retry, otherwise log out.
- Route guards by role; UI hides unauthorized actions, but the backend remains the source of truth for authorization.
- All user-generated text (complaint descriptions) rendered as text, never as raw HTML, to prevent XSS. Strict Content-Security-Policy set in Nginx.
- Global error boundary and a toast system mapping API error codes to friendly messages; the `requestId` from error responses is shown in a "copy for support" link.

### 4.5 UX, accessibility and responsiveness

- Responsive from 360 px mobile to desktop; mobile-first layouts, collapsible filter drawer on small screens.
- WCAG 2.1 AA: keyboard navigation, visible focus, labelled form controls, sufficient contrast, ARIA live region for toasts, chart data available as an accessible table.
- Light and dark theme (respect `prefers-color-scheme`).
- Loading skeletons, empty states and error states on every data view.
- Currency formatted as INR (en-IN); dates in IST.
- Frontend performance budget: Lighthouse Performance 85+ and Accessibility 90+; route-level code splitting.

## 5. Technical Architecture

### 5.1 Stack

| Component | Specification |
| --- | --- |
| Backend framework | Java 21, Spring Boot 3.x (Web, Data JPA, Security, Validation, Actuator) |
| Architecture | Strict layers: Controller to Service to Repository; DTOs (records) separate API contracts from JPA entities; MapStruct for mapping |
| Database | PostgreSQL 16, Flyway migrations |
| Cache (stretch) | Redis 7, Spring Cache on plan catalog/comparison by circle |
| API docs | springdoc-openapi (OpenAPI 3.0) with Swagger UI and JWT bearer scheme |
| Rate limiting | Bucket4j (Redis-backed if Redis is present, in-memory fallback) |
| Logging | Logback JSON encoder, MDC with `requestId`, `userId` |
| Frontend | React + Vite served by Nginx |
| Containers | Docker multi-stage builds; Docker Compose |

### 5.2 Architecture diagram

```
  Browser (React SPA)            Mobile apps (future)
         |                               |
         v                               v
  +--------------+   /api/*     +-------------------+
  |    Nginx     | -----------> |  Spring Boot API  |
  | (static SPA) |              |-------------------|
  +--------------+              | Filters: RequestId|
                                |  -> RateLimit     |
                                |  -> JWT Auth      |
                                | Controller (DTOs) |
                                | Service (rules,   |
                                |   dedupe, normalise)
                                | Repository (JPA)  |
                                +---------+---------+
                                          |        |
                                +---------v--+  +--v-------+
                                | PostgreSQL |  |  Redis   |
                                +------------+  | (cache,  |
                                                | buckets) |
                                                +----------+
```

### 5.3 Backend package layout

```
com.noidafibre.telecom
  config/        security, openapi, cache, rate-limit config
  controller/    REST controllers (thin)
  dto/           request/response records
  service/       business logic, dedupe + normalisation services
  repository/    Spring Data repositories, specifications
  entity/        JPA entities
  mapper/        MapStruct mappers
  exception/     custom exceptions + GlobalExceptionHandler
  security/      JwtService, filters, UserDetailsService
  importer/      CSV readers, row normalisers, seeders
```

## 6. Security, Reliability and Observability

### 6.1 Authentication and RBAC

- Stateless JWT (HS256 with a 256-bit secret from environment, or RS256 key pair); access token 15 minutes, rotating refresh token 7 days stored hashed in the database for revocation.
- Passwords hashed with BCrypt (cost 12); account lockout or throttling after repeated failures.
- Roles ADMIN, STAFF, USER enforced with `@PreAuthorize` and a central `SecurityFilterChain`; default deny.

| Capability | USER | STAFF | ADMIN |
| --- | --- | --- | --- |
| View/compare plans | Yes | Yes | Yes |
| Manage plans, circles, towers | No | No | Yes |
| Manage subscribers | Own profile (limited) | Yes | Yes |
| Initiate recharge | Own | On behalf of subscriber | Yes |
| View recharge logs | Own | All | All |
| Log complaint | Yes | Yes | Yes |
| Resolve and merge complaints | No | Yes | Yes |
| User and role administration, imports, audit | No | No | Yes |

### 6.2 OWASP API Top 10 mitigations

| Risk | Mitigation |
| --- | --- |
| API1 Broken Object Level Authorization | Service-layer ownership check (`resource.subscriberId == principal.subscriberId`) for USER on every `{id}` route; `/me` endpoints preferred; tests for cross-user access returning 403/404 |
| API2 Broken Authentication | Short-lived tokens, refresh rotation, BCrypt, login throttling |
| API3 Broken Object Property Level Authorization (mass assignment) | Request DTOs expose only permitted fields; role and status fields absent from user-facing DTOs |
| API4 Unrestricted Resource Consumption | Rate limiting, max page size 100, request-size limits, query timeouts |
| API5 Broken Function Level Authorization | Method-level RBAC, default deny, role matrix tests |
| API7 Server-Side Request Forgery | No user-supplied URL fetching |
| API8 Security Misconfiguration | No stack traces, secure headers, restricted CORS, Actuator limited to health/info, secrets via env |
| API9 Improper Inventory Management | Versioned `/api/v1`, single OpenAPI source of truth |
| Injection | Parameterized JPA/Specifications only; no string-concatenated SQL; sort fields allow-listed |

### 6.3 Rate limiting

- Per-IP for public endpoints (login: 5 requests/minute) and per-user for authenticated ones (default 100 requests/minute; configurable).
- Exceeded limits return HTTP 429 with `Retry-After` and the standard error body.
- Rate-limit headers (`X-RateLimit-Remaining`) on responses.

### 6.4 Validation and error handling

- `jakarta.validation` on all request bodies and query parameters (`@Valid`, `@Validated`, `@Min/@Max`, `@Pattern` for mobile and circle codes).
- A single `@RestControllerAdvice` maps every exception (validation, auth, not found, conflict, rate limit, unexpected) to a consistent body. **No raw stack traces or unhandled 500s**; unexpected errors return a generic message plus `requestId`.

```json
{
  "timestamp": "2026-11-19T10:15:30+05:30",
  "status": 400,
  "error": "VALIDATION_FAILED",
  "message": "One or more fields are invalid",
  "path": "/api/v1/complaints",
  "requestId": "7f3c9e2a",
  "details": [{ "field": "description", "message": "size must be between 10 and 1000" }]
}
```

| HTTP | Error code examples |
| --- | --- |
| 400 | VALIDATION\_FAILED, MALFORMED\_JSON |
| 401 | UNAUTHENTICATED, TOKEN\_EXPIRED |
| 403 | ACCESS\_DENIED |
| 404 | RESOURCE\_NOT\_FOUND |
| 409 | DUPLICATE\_RESOURCE, VERSION\_CONFLICT |
| 429 | RATE\_LIMIT\_EXCEEDED |
| 500 | INTERNAL\_ERROR (generic, logged server-side) |

### 6.5 Structured logging

- JSON logs with `timestamp`, `level`, `requestId`, `userId`, `method`, `path`, `status`, `durationMs`, `layer`.
- A servlet filter generates or accepts `X-Request-Id`, puts it in MDC, and echoes it in the response header and error bodies.
- Never log passwords, tokens or full PII (mask mobile numbers).

## 7. Quality Assurance

### 7.1 Backend testing

- **Unit tests** (JUnit 5, Mockito): service logic, circle inference, tower normalization, dedupe key and window rules, validators.
- **Integration tests** (SpringBootTest, MockMvc/RestAssured, Testcontainers PostgreSQL): every endpoint happy path plus unauthorized (401), forbidden (403), BOLA attempt, invalid input (400), missing circle code, unmatched tower, duplicate complaint, and rate-limit breach (429).
- **Coverage:** JaCoCo, build fails below 75% line coverage; HTML report published as a CI artifact.

### 7.2 Frontend testing

- Vitest and React Testing Library for components, hooks and form validation.
- MSW for API mocking.
- Playwright E2E for critical flows: login by role, plan filter and compare, recharge, complaint with duplicate banner, staff merge, admin plan CRUD.
- Target: 70% coverage on the frontend (informational, not a gate).

### 7.3 Performance and load testing (stretch)

- Tool: k6 (preferred) or JMeter.
- Scenario: IPL-season spike hitting `GET /plans?circle=...` and `GET /plans/compare` with a mix of 90% reads and 10% recharges; ramp to 300 virtual users.
- SLA: at least 200 RPS sustained for 5 minutes, p95 latency under 300 ms, error rate under 1%.
- Redis caches the plan catalog per circle (TTL 5 minutes, evicted on plan create/update/delete). Report before/after numbers.

## 8. Containerization and DevOps

- `backend/Dockerfile`: multi-stage (Maven build, then a slim JRE 21 runtime), non-root user, health check.
- `frontend/Dockerfile`: multi-stage (Node build, then Nginx serving `dist` and proxying `/api`).
- `docker-compose.yml` services: `postgres`, `redis` (optional profile), `backend`, `frontend`; health-check-based `depends_on`; named volume for Postgres; configuration through `.env` (`JWT_SECRET`, `DB_PASSWORD`, etc.), with `.env.example` committed.
- Startup runs Flyway migrations and the seed importer (idempotent).
- One-command start: `docker compose up --build`; frontend at `http://localhost:3000`, API at `http://localhost:8080`, Swagger at `http://localhost:8080/swagger-ui.html`.
- CI (GitHub Actions): build, test with JaCoCo gate, frontend lint/test/build, Docker build.

## 9. Deliverables and Acceptance Criteria

### 9.1 Required artifacts

- GitHub monorepo (`/backend`, `/frontend`, `/load-tests`, `/docs`, `docker-compose.yml`).
- `openapi.yaml` and `openapi.json` exported, plus live Swagger UI.
- Postman collection with environments (`local`) and pre-request scripts that log in and store tokens for ADMIN, STAFF and USER.
- JaCoCo coverage report (at least 75%).
- Dockerfiles and Compose file.
- `README.md`: setup, API overview, messy-data handling notes, architecture diagram, role/credential table for demo accounts, screenshots of the frontend.
- Seed data: demo users `admin`, `staff`, `user` and a sample CSV set containing deliberately messy rows.

### 9.2 Definition of Done

**Backend**

- [ ] Schema and seed handle missing circle codes, unmatched tower IDs and duplicate app/call-centre complaints.
- [ ] At least 15 endpoints (target about 45) with CRUD, search, filtering, pagination and sorting.
- [ ] JWT + RBAC enforced for ADMIN, STAFF, USER; BOLA tests pass.
- [ ] Rate limiting, validation, structured logging with request IDs, and global error handling active; no raw 500s.
- [ ] Test suite at 75% or more coverage across happy and failure paths.
- [ ] OpenAPI documents all endpoints, schemas, status codes and auth.

**Frontend**

- [ ] All routes in section 4.2 implemented with role guards.
- [ ] Plan filter, compare, recharge, usage, and complaint (with duplicate notice) flows work end to end.
- [ ] Staff complaint merge and admin master-data CRUD and data-quality screens work.
- [ ] Responsive, keyboard accessible, with loading, empty and error states.
- [ ] E2E tests pass for the critical flows.

**Platform**

- [ ] `docker compose up` starts the entire stack cleanly (DB, API, frontend, optional Redis).
- [ ] (Stretch) Redis caching enabled and k6 run proves 200 RPS or more at under 300 ms.
- [ ] Developer can defend schema design, indexing and security trade-offs.

## 10. Delivery Plan

| Phase | Scope | Duration |
| --- | --- | --- |
| 1. Foundation | Repo, Compose, Flyway schema, entities, seed importer with messy-data rules | Week 1 |
| 2. Core API | Plans, circles, subscribers, recharges, usage, complaints CRUD with search/filter/pagination | Week 2 |
| 3. Security and hardening | JWT, RBAC, BOLA checks, rate limiting, error handler, logging, OpenAPI | Week 3 |
| 4. Frontend | Auth, subscriber flows, then staff and admin screens | Weeks 3 to 5 |
| 5. Quality | Unit, integration, E2E tests; coverage gate; Postman collection | Week 5 |
| 6. Stretch | Redis caching, k6 load test, tuning and report | Week 6 |
| 7. Polish and defence prep | README, diagrams, screenshots, trade-off notes | Week 6 |

## 11. Risks and Mitigations

| Risk | Impact | Mitigation |
| --- | --- | --- |
| Messy-data rules are ambiguous | Wrong merges or lost records | Keep original raw values, log every decision, make rules configurable and fully unit-tested |
| Token handling weaknesses in the SPA | Account takeover via XSS | Memory-only access token, HttpOnly refresh cookie, CSP, no raw HTML rendering |
| Cache returns stale prices | Customer sees wrong price | Event-based eviction on plan changes, short TTL, price re-validated at recharge time |
| Rate limiting blocks shared NAT users | False positives | Per-user limits once authenticated; tune per-IP limits |
| Scope too large for the timeline | Missed deadline | Deliver in the phase order above; Redis, load testing and dark mode are cut-first items |

## 12. Open Questions and Assumptions

- **Assumption:** payment is mocked, with a configurable success/failure ratio for testing the failure UI.
- **Assumption:** one subscriber has exactly one active plan at a time; a recharge extends or switches the plan according to the plan-change rules.
- **Open:** should staff be allowed to recharge on behalf of subscribers (assumed yes, audited)?
- **Open:** is a Hindi UI required (assumed English only for v1; i18n-ready strings)?
- **Open:** CSV import size limit (assumed 10 MB per upload).

## Appendix A: Sample Demo Credentials (seed only)

| Username | Role | Notes |
| --- | --- | --- |
| admin | ADMIN | Full access |
| staff | STAFF | Operations access |
| user | USER | Linked to a seeded subscriber in circle UPE |

## Appendix B: Glossary

- **Circle:** a telecom service region with its own plan catalog and pricing.
- **Tower:** a network site referenced by usage and complaint records.
- **FUP:** Fair Usage Policy; reduced speed after the data quota is used.
- **BOLA:** Broken Object Level Authorization (OWASP API1).
- **IPL season:** high-traffic cricket period used as the load-test scenario.
