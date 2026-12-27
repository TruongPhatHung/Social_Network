CREATE TABLE media_assets (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL,
    object_key VARCHAR(255) NOT NULL UNIQUE,
    bucket VARCHAR(100) NOT NULL,
    original_filename VARCHAR(255),
    content_type VARCHAR(100) NOT NULL,
    size_bytes BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at TIMESTAMPTZ NULL
);

CREATE INDEX idx_media_assets_owner_created
    ON media_assets (owner_id, created_at DESC)
    WHERE deleted_at IS NULL;
