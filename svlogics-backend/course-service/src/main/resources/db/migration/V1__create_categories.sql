-- V1: Categories
CREATE TABLE IF NOT EXISTS categories (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(100) NOT NULL UNIQUE,
    parent_id   UUID REFERENCES categories(id),
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Seed some categories
INSERT INTO categories (name) VALUES
    ('Development'),
    ('Business'),
    ('Design'),
    ('Marketing'),
    ('IT & Software'),
    ('Personal Development'),
    ('Photography'),
    ('Music')
ON CONFLICT (name) DO NOTHING;

INSERT INTO categories (name, parent_id)
SELECT 'Web Development', id FROM categories WHERE name = 'Development' LIMIT 1
ON CONFLICT DO NOTHING;

INSERT INTO categories (name, parent_id)
SELECT 'Mobile Development', id FROM categories WHERE name = 'Development' LIMIT 1
ON CONFLICT DO NOTHING;

INSERT INTO categories (name, parent_id)
SELECT 'Data Science', id FROM categories WHERE name = 'Development' LIMIT 1
ON CONFLICT DO NOTHING;
