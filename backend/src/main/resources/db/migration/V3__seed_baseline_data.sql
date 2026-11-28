-- V3: Seed Baseline Data (Circles, Towers, Plans, Subscribers, Users)

-- 1. Insert Circles
INSERT INTO telecom_circle (code, name, state) VALUES
('DEL', 'Delhi NCR', 'Delhi'),
('UPE', 'UP East', 'Uttar Pradesh'),
('UPW', 'UP West', 'Uttar Pradesh'),
('HR', 'Haryana', 'Haryana'),
('UNK', 'Unknown / Needs Review', 'Unspecified')
ON CONFLICT (code) DO NOTHING;

-- 2. Insert Master Towers
INSERT INTO tower (tower_code, circle_id, lat, lng, status)
SELECT 'NOIDA-SEC62-01', id, 28.6280, 77.3649, 'ACTIVE' FROM telecom_circle WHERE code = 'UPW'
ON CONFLICT (tower_code) DO NOTHING;

INSERT INTO tower (tower_code, circle_id, lat, lng, status)
SELECT 'NOIDA-SEC18-02', id, 28.5708, 77.3261, 'ACTIVE' FROM telecom_circle WHERE code = 'UPW'
ON CONFLICT (tower_code) DO NOTHING;

INSERT INTO tower (tower_code, circle_id, lat, lng, status)
SELECT 'DEL-CP-01', id, 28.6315, 77.2167, 'ACTIVE' FROM telecom_circle WHERE code = 'DEL'
ON CONFLICT (tower_code) DO NOTHING;

INSERT INTO tower (tower_code, circle_id, lat, lng, status)
SELECT 'LKO-HZ-01', id, 26.8467, 80.9462, 'ACTIVE' FROM telecom_circle WHERE code = 'UPE'
ON CONFLICT (tower_code) DO NOTHING;

-- 3. Insert Prepaid Broadband Plans
INSERT INTO plan (code, name, price, validity_days, data_quota_gb, speed_mbps, fup_speed_mbps, ott_benefits, active) VALUES
('FIBRE-100M-30D', 'Noida Fibre Starter 100M', 499.00, 30, 3300.0, 100, 2, 'None', true),
('FIBRE-200M-30D', 'Noida Fibre Ultra 200M', 799.00, 30, 3300.0, 200, 5, 'Disney+ Hotstar, SonyLIV', true),
('FIBRE-500M-30D', 'Noida Fibre GigaPro 500M', 1199.00, 30, 4000.0, 500, 10, 'Netflix Basic, Amazon Prime, Disney+ Hotstar', true),
('FIBRE-100M-90D', 'Noida Fibre Quarterly Saver', 1399.00, 90, 9900.0, 100, 2, 'SonyLIV', true),
('FIBRE-1G-30D', 'Noida Fibre Enterprise Giga 1G', 2499.00, 30, 6000.0, 1000, 25, 'Netflix Premium, Amazon Prime, Disney+ Hotstar, Zee5', true)
ON CONFLICT (code) DO NOTHING;

-- 4. Associate Plans with Circles in plan_circle
INSERT INTO plan_circle (plan_id, circle_id, price_override)
SELECT p.id, c.id, NULL FROM plan p CROSS JOIN telecom_circle c
WHERE c.code IN ('DEL', 'UPE', 'UPW', 'HR')
ON CONFLICT (circle_id, plan_id) DO NOTHING;

-- Special discount price override for UP East on 100M starter plan
UPDATE plan_circle
SET price_override = 449.00
WHERE plan_id = (SELECT id FROM plan WHERE code = 'FIBRE-100M-30D')
  AND circle_id = (SELECT id FROM telecom_circle WHERE code = 'UPE');

-- 5. Insert Sample Demo Subscriber
INSERT INTO subscriber (account_number, full_name, mobile, email, circle_id, active_plan_id, status)
SELECT 
    'SUB-NOIDA-10001',
    'Rupesh Sharma',
    '9876543210',
    'rupesh.sharma@example.com',
    c.id,
    p.id,
    'ACTIVE'
FROM telecom_circle c, plan p
WHERE c.code = 'UPE' AND p.code = 'FIBRE-200M-30D'
LIMIT 1
ON CONFLICT (account_number) DO NOTHING;

-- 6. Insert Baseline Authentication Users (BCrypt cost 12 hashed via pgcrypto crypt())
-- Passwords:
-- admin: admin123
-- staff: staff123
-- user:  user123
INSERT INTO app_user (username, password_hash, role, subscriber_id, enabled) VALUES
('admin', crypt('admin123', gen_salt('bf', 12)), 'ADMIN', NULL, true),
('staff', crypt('staff123', gen_salt('bf', 12)), 'STAFF', NULL, true)
ON CONFLICT (username) DO NOTHING;

INSERT INTO app_user (username, password_hash, role, subscriber_id, enabled)
SELECT 
    'user',
    crypt('user123', gen_salt('bf', 12)),
    'USER',
    id,
    true
FROM subscriber WHERE account_number = 'SUB-NOIDA-10001'
ON CONFLICT (username) DO NOTHING;
