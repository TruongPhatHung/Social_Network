CREATE TABLE friend_requests (
    id UUID PRIMARY KEY,
    requester_id UUID NOT NULL,
    addressee_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_friend_requests_not_self CHECK (requester_id <> addressee_id)
);

CREATE INDEX idx_friend_requests_addressee_status
    ON friend_requests (addressee_id, status, created_at DESC);

CREATE INDEX idx_friend_requests_requester_status
    ON friend_requests (requester_id, status, created_at DESC);

CREATE UNIQUE INDEX uq_friend_requests_pending_directed
    ON friend_requests (requester_id, addressee_id)
    WHERE status = 'PENDING';

CREATE TABLE friendships (
    user_low_id UUID NOT NULL,
    user_high_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_low_id, user_high_id),
    CONSTRAINT chk_friendships_order CHECK (user_low_id < user_high_id)
);

CREATE INDEX idx_friendships_high_id ON friendships (user_high_id);

CREATE TABLE follows (
    follower_id UUID NOT NULL,
    following_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (follower_id, following_id),
    CONSTRAINT chk_follows_not_self CHECK (follower_id <> following_id)
);

CREATE INDEX idx_follows_following_id ON follows (following_id, created_at DESC);

CREATE TABLE user_blocks (
    blocker_id UUID NOT NULL,
    blocked_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (blocker_id, blocked_id),
    CONSTRAINT chk_blocks_not_self CHECK (blocker_id <> blocked_id)
);

CREATE INDEX idx_user_blocks_blocked_id ON user_blocks (blocked_id);
