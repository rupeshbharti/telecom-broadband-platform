-- V1: Core Domain Entities & Schema
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pg_trgm";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Telecom Circles
CREATE TABLE IF NOT EXISTS telecom_circle (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(10) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Towers
CREATE TABLE IF NOT EXISTS tower (
    id BIGSERIAL PRIMARY KEY,
    tower_code VARCHAR(50) NOT NULL UNIQUE,
    circle_id BIGINT REFERENCES telecom_circle(id) ON DELETE SET NULL,
    lat NUMERIC(9,6),
    lng NUMERIC(9,6),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. Plans
CREATE TABLE IF NOT EXISTS plan (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    price NUMERIC(10,2) NOT NULL,
    validity_days INT NOT NULL,
    data_quota_gb NUMERIC(8,2) NOT NULL,
    speed_mbps INT NOT NULL,
    fup_speed_mbps INT NOT NULL,
    ott_benefits TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 4. Plan Circle Availability & Price Override
CREATE TABLE IF NOT EXISTS plan_circle (
    id BIGSERIAL PRIMARY KEY,
    plan_id BIGINT NOT NULL REFERENCES plan(id) ON DELETE CASCADE,
    circle_id BIGINT NOT NULL REFERENCES telecom_circle(id) ON DELETE CASCADE,
    price_override NUMERIC(10,2),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_plan_circle UNIQUE (circle_id, plan_id)
);

-- 5. Subscribers
CREATE TABLE IF NOT EXISTS subscriber (
    id BIGSERIAL PRIMARY KEY,
    account_number VARCHAR(50) NOT NULL UNIQUE,
    full_name VARCHAR(100) NOT NULL,
    mobile VARCHAR(15) NOT NULL UNIQUE,
    email VARCHAR(100),
    circle_id BIGINT NOT NULL REFERENCES telecom_circle(id),
    active_plan_id BIGINT REFERENCES plan(id) ON DELETE SET NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 6. App Users (Authentication Identity)
CREATE TABLE IF NOT EXISTS app_user (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL, -- 'USER', 'STAFF', 'ADMIN'
    subscriber_id BIGINT REFERENCES subscriber(id) ON DELETE SET NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 7. Recharges
CREATE TABLE IF NOT EXISTS recharge (
    id BIGSERIAL PRIMARY KEY,
    subscriber_id BIGINT NOT NULL REFERENCES subscriber(id),
    plan_id BIGINT NOT NULL REFERENCES plan(id),
    circle_id BIGINT REFERENCES telecom_circle(id),
    circle_inferred BOOLEAN NOT NULL DEFAULT FALSE,
    amount NUMERIC(10,2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    payment_ref VARCHAR(100) NOT NULL UNIQUE,
    idempotency_key VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 8. Usage Records
CREATE TABLE IF NOT EXISTS usage_record (
    id BIGSERIAL PRIMARY KEY,
    subscriber_id BIGINT NOT NULL REFERENCES subscriber(id),
    tower_id BIGINT REFERENCES tower(id) ON DELETE SET NULL,
    raw_tower_code VARCHAR(50),
    usage_date DATE NOT NULL,
    data_used_mb NUMERIC(10,2) NOT NULL,
    session_count INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 9. Complaints
CREATE TABLE IF NOT EXISTS complaint (
    id BIGSERIAL PRIMARY KEY,
    subscriber_id BIGINT NOT NULL REFERENCES subscriber(id),
    tower_id BIGINT REFERENCES tower(id) ON DELETE SET NULL,
    raw_tower_code VARCHAR(50),
    category VARCHAR(50) NOT NULL,
    description TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN', -- OPEN, IN_PROGRESS, RESOLVED, CLOSED, DUPLICATE
    source VARCHAR(20) NOT NULL DEFAULT 'WEB', -- APP, CALL_CENTRE, WEB
    dedupe_key VARCHAR(64),
    parent_complaint_id BIGINT REFERENCES complaint(id) ON DELETE SET NULL,
    resolution_note TEXT,
    version BIGINT NOT NULL DEFAULT 0,
    deleted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 10. Plan Change History
CREATE TABLE IF NOT EXISTS plan_change (
    id BIGSERIAL PRIMARY KEY,
    subscriber_id BIGINT NOT NULL REFERENCES subscriber(id),
    from_plan_id BIGINT REFERENCES plan(id) ON DELETE SET NULL,
    to_plan_id BIGINT NOT NULL REFERENCES plan(id),
    changed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 11. Audit Logs
CREATE TABLE IF NOT EXISTS audit_log (
    id BIGSERIAL PRIMARY KEY,
    entity_type VARCHAR(50) NOT NULL,
    entity_id BIGINT,
    action VARCHAR(50) NOT NULL,
    actor VARCHAR(50) NOT NULL,
    detail TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 12. Import Rejections
CREATE TABLE IF NOT EXISTS import_rejection (
    id BIGSERIAL PRIMARY KEY,
    batch_id VARCHAR(100),
    row_number INT,
    raw_content TEXT,
    reason VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
