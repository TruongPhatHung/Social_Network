CREATE TABLE moderation_cases (
    id UUID PRIMARY KEY,
    target_type VARCHAR(20) NOT NULL,
    target_id UUID NOT NULL,
    target_owner_id UUID NULL,
    status VARCHAR(20) NOT NULL,
    priority VARCHAR(20) NOT NULL,
    report_count INT NOT NULL DEFAULT 1,
    content_snapshot JSONB NULL,
    assigned_to UUID NULL,
    resolution_action VARCHAR(30) NOT NULL DEFAULT 'NONE',
    resolution_note TEXT NULL,
    resolved_by UUID NULL,
    resolved_at TIMESTAMPTZ NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uq_moderation_cases_open_target
    ON moderation_cases (target_type, target_id)
    WHERE status IN ('OPEN', 'IN_REVIEW');

CREATE INDEX idx_moderation_cases_queue
    ON moderation_cases (status, priority, report_count DESC, created_at ASC);

CREATE INDEX idx_moderation_cases_owner
    ON moderation_cases (target_owner_id, created_at DESC);

CREATE TABLE content_reports (
    id UUID PRIMARY KEY,
    case_id UUID NOT NULL REFERENCES moderation_cases(id) ON DELETE CASCADE,
    reporter_id UUID NOT NULL,
    reason_code VARCHAR(30) NOT NULL,
    description VARCHAR(500) NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_content_reports_case_reporter UNIQUE (case_id, reporter_id)
);

CREATE INDEX idx_content_reports_reporter
    ON content_reports (reporter_id, created_at DESC);

CREATE TABLE moderation_actions (
    id UUID PRIMARY KEY,
    case_id UUID NULL REFERENCES moderation_cases(id) ON DELETE SET NULL,
    target_type VARCHAR(20) NOT NULL,
    target_id UUID NOT NULL,
    target_owner_id UUID NULL,
    action VARCHAR(30) NOT NULL,
    reason_code VARCHAR(30) NULL,
    reason_detail TEXT NULL,
    actor_id UUID NOT NULL,
    actor_username VARCHAR(100) NULL,
    actor_role VARCHAR(20) NOT NULL,
    request_id VARCHAR(100) NULL,
    ip_address VARCHAR(64) NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_moderation_actions_target
    ON moderation_actions (target_type, target_id, created_at DESC);

CREATE INDEX idx_moderation_actions_owner
    ON moderation_actions (target_owner_id, created_at DESC);

CREATE TABLE moderation_appeals (
    id UUID PRIMARY KEY,
    action_id UUID NOT NULL UNIQUE REFERENCES moderation_actions(id) ON DELETE CASCADE,
    appellant_id UUID NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(20) NOT NULL,
    reviewed_by UUID NULL,
    review_note TEXT NULL,
    reviewed_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_moderation_appeals_status
    ON moderation_appeals (status, created_at ASC);

CREATE INDEX idx_moderation_appeals_appellant
    ON moderation_appeals (appellant_id, created_at DESC);
