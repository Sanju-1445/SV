-- V1: Create profiles table
CREATE TABLE IF NOT EXISTS profiles (
    user_id     UUID         PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    bio         TEXT,
    avatar_url  VARCHAR(500),
    phone       VARCHAR(20),
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

COMMENT ON TABLE profiles IS 'User profile data — user_id matches auth-service users.id';
