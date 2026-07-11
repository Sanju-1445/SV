-- V3: Certificates (stub for MVP)
CREATE TABLE IF NOT EXISTS certificates (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    enrollment_id   UUID NOT NULL REFERENCES enrollments(id) ON DELETE CASCADE,
    issued_at       TIMESTAMP NOT NULL DEFAULT NOW(),
    certificate_url VARCHAR(1000)
);
