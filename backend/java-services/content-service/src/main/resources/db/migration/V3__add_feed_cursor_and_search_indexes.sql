CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX IF NOT EXISTS idx_posts_active_created_id
    ON posts (created_at DESC, id DESC)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_posts_public_created_id
    ON posts (created_at DESC, id DESC)
    WHERE deleted_at IS NULL AND visibility = 'PUBLIC';

CREATE INDEX IF NOT EXISTS idx_posts_content_fts
    ON posts USING gin (to_tsvector('simple', content))
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_posts_content_trgm
    ON posts USING gin (content gin_trgm_ops)
    WHERE deleted_at IS NULL;
