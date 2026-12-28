CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX IF NOT EXISTS idx_user_profiles_username_trgm
    ON user_profiles USING gin (username gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_user_profiles_display_name_trgm
    ON user_profiles USING gin (display_name gin_trgm_ops);
