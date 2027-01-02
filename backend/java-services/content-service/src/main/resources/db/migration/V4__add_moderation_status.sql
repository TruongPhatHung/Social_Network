ALTER TABLE posts
    ADD COLUMN IF NOT EXISTS moderation_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN IF NOT EXISTS moderated_at TIMESTAMPTZ NULL,
    ADD COLUMN IF NOT EXISTS moderated_by UUID NULL,
    ADD COLUMN IF NOT EXISTS moderation_reason TEXT NULL;

CREATE INDEX IF NOT EXISTS idx_posts_moderation_active
    ON posts (moderation_status, created_at DESC)
    WHERE deleted_at IS NULL;

ALTER TABLE post_comments
    ADD COLUMN IF NOT EXISTS moderation_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN IF NOT EXISTS moderated_at TIMESTAMPTZ NULL,
    ADD COLUMN IF NOT EXISTS moderated_by UUID NULL,
    ADD COLUMN IF NOT EXISTS moderation_reason TEXT NULL;

CREATE INDEX IF NOT EXISTS idx_post_comments_moderation_active
    ON post_comments (post_id, moderation_status, created_at ASC)
    WHERE deleted_at IS NULL;
