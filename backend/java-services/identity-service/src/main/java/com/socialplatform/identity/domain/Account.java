package com.socialplatform.identity.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private AccountRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private AccountStatus status;

    @Column(name = "token_version", nullable = false)
    private long tokenVersion = 1L;

    @Column(name = "suspended_at")
    private Instant suspendedAt;

    @Column(name = "suspended_until")
    private Instant suspendedUntil;

    @Column(name = "suspended_by")
    private UUID suspendedBy;

    @Column(name = "suspension_reason", length = 500)
    private String suspensionReason;

    @Column(name = "totp_enabled", nullable = false)
    private boolean totpEnabled = false;

    @Column(name = "totp_secret_encrypted", length = 512)
    private String totpSecretEncrypted;

    @Column(name = "totp_enabled_at")
    private Instant totpEnabledAt;

    @Column(name = "totp_last_used_step")
    private Long totpLastUsedStep;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Account() {
    }

    public Account(String email, String username, String passwordHash, AccountRole role, AccountStatus status) {
        Instant now = Instant.now();
        this.id = UUID.randomUUID();
        this.email = email;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.status = status;
        this.tokenVersion = 1L;
        this.totpEnabled = false;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public AccountRole getRole() { return role; }
    public AccountStatus getStatus() { return status; }
    public long getTokenVersion() { return tokenVersion; }
    public Instant getSuspendedAt() { return suspendedAt; }
    public Instant getSuspendedUntil() { return suspendedUntil; }
    public UUID getSuspendedBy() { return suspendedBy; }
    public String getSuspensionReason() { return suspensionReason; }
    public boolean isTotpEnabled() { return totpEnabled; }
    public String getTotpSecretEncrypted() { return totpSecretEncrypted; }
    public Instant getTotpEnabledAt() { return totpEnabledAt; }
    public Long getTotpLastUsedStep() { return totpLastUsedStep; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setStatus(AccountStatus status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public void setRole(AccountRole role) {
        this.role = role;
        this.updatedAt = Instant.now();
    }

    public long incrementTokenVersion() {
        this.tokenVersion += 1L;
        this.updatedAt = Instant.now();
        return this.tokenVersion;
    }

    public void suspend(UUID actorId, Instant until, String reason, Instant now) {
        this.status = AccountStatus.SUSPENDED;
        this.suspendedAt = now;
        this.suspendedUntil = until;
        this.suspendedBy = actorId;
        this.suspensionReason = reason;
        this.tokenVersion += 1L;
        this.updatedAt = now;
    }

    public void unsuspend(Instant now) {
        this.status = AccountStatus.ACTIVE;
        this.suspendedAt = null;
        this.suspendedUntil = null;
        this.suspendedBy = null;
        this.suspensionReason = null;
        this.updatedAt = now;
    }

    public boolean isSuspensionExpired(Instant now) {
        return this.status == AccountStatus.SUSPENDED
                && this.suspendedUntil != null
                && !this.suspendedUntil.isAfter(now);
    }

    public void stageTotpSecret(String encryptedSecret) {
        this.totpSecretEncrypted = encryptedSecret;
        this.totpEnabled = false;
        this.totpEnabledAt = null;
        this.totpLastUsedStep = null;
        this.updatedAt = Instant.now();
    }

    public void enableTotp(long verifiedStep, Instant now) {
        this.totpEnabled = true;
        this.totpEnabledAt = now;
        this.totpLastUsedStep = verifiedStep;
        this.updatedAt = now;
    }

    public void recordTotpUsedStep(long step) {
        this.totpLastUsedStep = step;
        this.updatedAt = Instant.now();
    }

    public void disableTotp(Instant now) {
        this.totpEnabled = false;
        this.totpSecretEncrypted = null;
        this.totpEnabledAt = null;
        this.totpLastUsedStep = null;
        this.updatedAt = now;
    }
}