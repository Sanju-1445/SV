-- V2: Platform settings
CREATE TABLE IF NOT EXISTS platform_settings (
    key         VARCHAR(100) PRIMARY KEY,
    value       TEXT NOT NULL,
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Default settings
INSERT INTO platform_settings (key, value) VALUES
    ('platform.name', 'SV Logics'),
    ('platform.maintenance_mode', 'false'),
    ('platform.max_course_price', '50000.00'),
    ('platform.currency', 'INR')
ON CONFLICT (key) DO NOTHING;
