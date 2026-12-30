-- 1. Mo rong bang accounts cho quan tri, dinh chi, token_version va TOTP 2FA
ALTER TABLE accounts
    ADD COLUMN token_version BIGINT NOT NULL DEFAULT 1,
    ADD COLUMN suspended_at TIMESTAMPTZ NULL,
    ADD COLUMN suspended_until TIMESTAMPTZ NULL,
    ADD COLUMN suspended_by UUID NULL,
    ADD COLUMN suspension_reason VARCHAR(500) NULL,
    ADD COLUMN totp_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN totp_secret_encrypted VARCHAR(512) NULL,
    ADD COLUMN totp_enabled_at TIMESTAMPTZ NULL,
    ADD COLUMN totp_last_used_step BIGINT NULL;

ALTER TABLE accounts
    ADD CONSTRAINT chk_accounts_role
        CHECK (role IN ('MEMBER', 'MODERATOR', 'ADMIN', 'SUPER_ADMIN')),
    ADD CONSTRAINT chk_accounts_status
        CHECK (status IN ('ACTIVE', 'PENDING_VERIFICATION', 'SUSPENDED', 'DELETION_PENDING')),
    ADD CONSTRAINT chk_accounts_token_version
        CHECK (token_version >= 1);

CREATE INDEX idx_accounts_role_status ON accounts (role, status);
CREATE INDEX idx_accounts_suspended_until ON accounts (suspended_until)
    WHERE status = 'SUSPENDED' AND suspended_until IS NOT NULL;

-- 2. Ghi nhan trang thai da xac thuc 2FA tren tung phien refresh token
ALTER TABLE refresh_token_sessions
    ADD COLUMN mfa_verified BOOLEAN NOT NULL DEFAULT FALSE;

-- 3. Bang ma khoi phuc 2FA (luu SHA-256 hash, dung 1 lan)
CREATE TABLE mfa_recovery_codes (
                                    id UUID PRIMARY KEY,
                                    account_id UUID NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
                                    code_hash VARCHAR(64) NOT NULL,
                                    used_at TIMESTAMPTZ NULL,
                                    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                    CONSTRAINT uq_mfa_recovery_account_hash UNIQUE (account_id, code_hash)
);

CREATE INDEX idx_mfa_recovery_codes_account_active
    ON mfa_recovery_codes (account_id)
    WHERE used_at IS NULL;

-- 4. Bang audit_logs (chi append, ghi lai moi thao tac quan tri va bao mat)
CREATE TABLE audit_logs (
                            id UUID PRIMARY KEY,
                            actor_id UUID NULL,
                            actor_username VARCHAR(50) NULL,
                            actor_role VARCHAR(30) NULL,
                            action VARCHAR(80) NOT NULL,
                            target_type VARCHAR(50) NOT NULL,
                            target_id VARCHAR(100) NULL,
                            reason VARCHAR(500) NULL,
                            metadata TEXT NULL,
                            request_id VARCHAR(100) NULL,
                            ip_address VARCHAR(64) NULL,
                            created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_logs_created_at ON audit_logs (created_at DESC);
CREATE INDEX idx_audit_logs_actor_created ON audit_logs (actor_id, created_at DESC);
CREATE INDEX idx_audit_logs_target_created ON audit_logs (target_type, target_id, created_at DESC);
CREATE INDEX idx_audit_logs_action_created ON audit_logs (action, created_at DESC);