CREATE TABLE user_profiles (
    user_id UUID PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    display_name VARCHAR(100) NOT NULL,
    bio VARCHAR(500),
    date_of_birth DATE,
    avatar_media_id UUID,
    cover_media_id UUID,
    location VARCHAR(120),
    website VARCHAR(255),
    onboarding_completed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE privacy_settings (
    user_id UUID PRIMARY KEY REFERENCES user_profiles(user_id) ON DELETE CASCADE,
    profile_visibility VARCHAR(30) NOT NULL,
    default_post_visibility VARCHAR(30) NOT NULL,
    birth_date_visibility VARCHAR(30) NOT NULL,
    friend_request_policy VARCHAR(30) NOT NULL,
    message_policy VARCHAR(30) NOT NULL,
    show_online_status BOOLEAN NOT NULL DEFAULT TRUE,
    searchable_by_username BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_user_profiles_display_name ON user_profiles(display_name);
