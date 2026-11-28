# Telecom Broadband Platform

> Production-grade prepaid broadband plan comparison, recharge, and network complaint management platform for the fictional Noida Fibre Broadband Provider.

---

## 🚀 Overview

The **Telecom Broadband Platform** is a full-stack, multi-role web platform designed to handle prepaid broadband operations across multiple telecom service circles (Delhi NCR, UP East, UP West, Haryana).

### Key Features
* **Role-Aware Portal:** Dedicated workflows for **Subscribers**, **Support Staff**, and **Administrators**.
* **Prepaid Plan Catalog & Comparison:** Multi-facet filtering (price, speed, validity, data quota) and side-by-side plan comparisons with value highlighting.
* **Idempotent Recharges:** Double-charge prevention using client idempotency keys and transactional payment logs.
* **Network Complaint Deduplication:** 30-minute window deduplication hashing to link duplicate app, call-centre, and web complaints.
* **Data Ingestion & Normalization:** Resilient ingestion pipeline with circle inference fallbacks and unmatched tower mapping with admin back-fill.
* **Stateless JWT Security:** RBAC with method-level authorization (`@PreAuthorize`) and strict object-level authorization (BOLA prevention).

---

## 🛠️ Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java 17 / 21, Spring Boot 3.3.5, Spring Data JPA, Spring Security, Flyway, Bucket4j, MapStruct, SpringDoc OpenAPI |
| **Frontend** | React 18, TypeScript, Vite, Tailwind CSS, TanStack Query, React Hook Form, Zod, Recharts, Lucide Icons |
| **Database** | PostgreSQL 17 (with `pg_trgm`, `uuid-ossp`, and `pgcrypto` extensions) |
| **Containerization** | Docker, Multi-stage Dockerfiles, Docker Compose |

---

## 📂 Monorepo Structure

```
TelecomProject/
├── backend/               # Spring Boot 3 REST API
│   ├── src/main/java/     # Controllers, Services, Entities, Repositories, Security
│   ├── src/main/resources/# application.yml, db/migration/ (Flyway SQL scripts)
│   └── pom.xml            # Maven build configuration & JaCoCo 75% gate
├── frontend/              # React 18 + Vite SPA
│   ├── src/               # Components, Hooks, API client, Pages, Layouts
│   ├── package.json       # Dependencies & npm scripts
│   └── vite.config.ts     # Vite configuration & /api reverse proxy
├── docs/                  # API specifications & architectural diagrams
├── .env.example           # Template environment configuration
├── .gitignore             # Git ignore definitions
├── Product Requirements Document Telecom Broadband Platform.md
├── Project Execution Plan.md
└── README.md
```

---

## ⚡ Quick Start (Local Development)

### 1. Prerequisites
* **Java 17+** (Eclipse Temurin recommended)
* **Node.js 20+** and **npm**
* **PostgreSQL 16+** running locally on port 5432

### 2. Configure Environment Variables
Copy `.env.example` to `.env`:
```bash
cp .env.example .env
```
Ensure database credentials in `.env` match your local PostgreSQL configuration.

### 3. Run Database Migrations
Migrations run automatically upon Spring Boot backend startup, or you can apply them directly via `psql`:
```bash
psql -h localhost -p 5432 -U postgres -d telecom_broadband -f backend/src/main/resources/db/migration/V1__init_schema.sql
psql -h localhost -p 5432 -U postgres -d telecom_broadband -f backend/src/main/resources/db/migration/V2__indexes_and_optimizations.sql
psql -h localhost -p 5432 -U postgres -d telecom_broadband -f backend/src/main/resources/db/migration/V3__seed_baseline_data.sql
```

### 4. Start Backend API
```bash
cd backend
mvn spring-boot:run
```
* **API Base:** `http://localhost:8080`
* **Swagger UI / OpenAPI Documentation:** `http://localhost:8080/swagger-ui.html`

### 5. Start Frontend
```bash
cd frontend
npm install
npm run dev
```
* **Frontend Web App:** `http://localhost:3000`

---

## 👥 Demo Credentials (Pre-seeded)

| Username | Password | Role | Description |
| :--- | :--- | :--- | :--- |
| `admin` | `admin123` | **ADMIN** | Full system access, master data CRUD, data quality reports |
| `staff` | `staff123` | **STAFF** | Support NOC access, complaint triage & merging, recharge audits |
| `user` | `user123` | **USER** | Subscriber self-service (Circle: UP East, Account: `SUB-NOIDA-10001`) |

---

## 🛡️ License & Acknowledgements
Built for Noida Fibre Broadband Provider as part of the full-stack telecom platform initiative.
