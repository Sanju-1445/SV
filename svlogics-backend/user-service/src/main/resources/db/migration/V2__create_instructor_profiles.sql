-- V2: Create instructor_profiles table
CREATE TABLE IF NOT EXISTS instructor_profiles (
    user_id             UUID         PRIMARY KEY REFERENCES profiles(user_id) ON DELETE CASCADE,
    headline            VARCHAR(200),
    expertise           TEXT,
    payout_details_json TEXT,
    created_at          TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP    NOT NULL DEFAULT NOW()
);

COMMENT ON TABLE instructor_profiles IS 'Extended profile for instructors';
COMMENT ON COLUMN instructor_profiles.payout_details_json IS 'Encrypted/obfuscated payout info — not full bank details';
