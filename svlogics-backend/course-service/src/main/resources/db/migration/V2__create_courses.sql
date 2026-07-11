-- V2: Courses
CREATE TABLE IF NOT EXISTS courses (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    instructor_id   UUID NOT NULL,
    title           VARCHAR(200) NOT NULL,
    description     TEXT,
    price           NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    status          VARCHAR(50) NOT NULL DEFAULT 'DRAFT',
    category_id     UUID REFERENCES categories(id),
    thumbnail_url   VARCHAR(500),
    total_lectures  INTEGER NOT NULL DEFAULT 0,
    total_duration_seconds BIGINT NOT NULL DEFAULT 0,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_courses_instructor_id ON courses(instructor_id);
CREATE INDEX IF NOT EXISTS idx_courses_status ON courses(status);
CREATE INDEX IF NOT EXISTS idx_courses_category_id ON courses(category_id);

COMMENT ON COLUMN courses.status IS 'DRAFT | PENDING_REVIEW | PUBLISHED | ARCHIVED';
