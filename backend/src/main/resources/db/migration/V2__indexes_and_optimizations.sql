-- V2: Indexes and Optimizations

-- Composite and search indexes
CREATE INDEX IF NOT EXISTS idx_recharge_sub_created ON recharge(subscriber_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_recharge_payment_ref ON recharge(payment_ref);
CREATE INDEX IF NOT EXISTS idx_usage_sub_date ON usage_record(subscriber_id, usage_date DESC);
CREATE INDEX IF NOT EXISTS idx_complaint_status_source_created ON complaint(status, source, created_at);
CREATE INDEX IF NOT EXISTS idx_complaint_dedupe_key ON complaint(dedupe_key);
CREATE INDEX IF NOT EXISTS idx_complaint_parent ON complaint(parent_complaint_id);
CREATE INDEX IF NOT EXISTS idx_plan_circle_lookup ON plan_circle(circle_id, plan_id);

-- Trigram (GIN) full-text and fuzzy search indexes
CREATE INDEX IF NOT EXISTS idx_trgm_plan_name ON plan USING gin (name gin_trgm_ops);
CREATE INDEX IF NOT EXISTS idx_trgm_subscriber_name ON subscriber USING gin (full_name gin_trgm_ops);
CREATE INDEX IF NOT EXISTS idx_trgm_complaint_desc ON complaint USING gin (description gin_trgm_ops);
