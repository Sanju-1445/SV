-- V2: Lecture progress
CREATE TABLE IF NOT EXISTS lecture_progress (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    enrollment_id   UUID NOT NULL REFERENCES enrollments(id) ON DELETE CASCADE,
    lecture_id      UUID NOT NULL,
    watched_seconds INTEGER NOT NULL DEFAULT 0,
    completed       BOOLEAN NOT NULL DEFAULT FALSE,
    last_updated    TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE(enrollment_id, lecture_id)
);

CREATE INDEX IF NOT EXISTS idx_lecture_progress_enrollment_id ON lecture_progress(enrollment_id);
