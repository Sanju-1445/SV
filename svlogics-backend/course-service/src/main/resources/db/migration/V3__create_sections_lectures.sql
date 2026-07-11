-- V3: Sections and Lectures
CREATE TABLE IF NOT EXISTS sections (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    course_id   UUID NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    title       VARCHAR(200) NOT NULL,
    position    INTEGER NOT NULL DEFAULT 0,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_sections_course_id ON sections(course_id);

CREATE TABLE IF NOT EXISTS lectures (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    section_id      UUID NOT NULL REFERENCES sections(id) ON DELETE CASCADE,
    title           VARCHAR(200) NOT NULL,
    video_url       VARCHAR(1000),
    duration_seconds INTEGER NOT NULL DEFAULT 0,
    position        INTEGER NOT NULL DEFAULT 0,
    type            VARCHAR(50) NOT NULL DEFAULT 'VIDEO',
    is_preview      BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_lectures_section_id ON lectures(section_id);

COMMENT ON COLUMN lectures.type IS 'VIDEO | ARTICLE | QUIZ';
COMMENT ON COLUMN lectures.is_preview IS 'If true, accessible without enrollment (preview lecture)';
