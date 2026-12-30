package com.socialplatform.identity.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "actor_id", updatable = false)
    private UUID actorId;

    @Column(name = "actor_username", updatable = false, length = 50)
    private String actorUsername;

    @Column(name = "actor_role", updatable = false, length = 30)
    private String actorRole;

    @Column(name = "action", nullable = false, updatable = false, length = 80)
    private String action;

    @Column(name = "target_type", nullable = false, updatable = false, length = 50)
    private String targetType;

    @Column(name = "target_id", updatable = false, length = 100)
    private String targetId;

    @Column(name = "reason", updatable = false, length = 500)
    private String reason;

    @Column(name = "metadata", updatable = false, columnDefinition = "TEXT")
    private String metadata;

    @Column(name = "request_id", updatable = false, length = 100)
    private String requestId;

    @Column(name = "ip_address", updatable = false, length = 64)
    private String ipAddress;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AuditLog() {
    }

    public AuditLog(
            UUID actorId,
            String actorUsername,
            String actorRole,
            String action,
            String targetType,
            String targetId,
            String reason,
            String metadata,
            String requestId,
            String ipAddress) {
        this.id = UUID.randomUUID();
        this.actorId = actorId;
        this.actorUsername = actorUsername;
        this.actorRole = actorRole;
        this.action = action;
        this.targetType = targetType;
        this.targetId = targetId;
        this.reason = reason;
        this.metadata = metadata;
        this.requestId = requestId;
        this.ipAddress = ipAddress;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getActorId() { return actorId; }
    public String getActorUsername() { return actorUsername; }
    public String getActorRole() { return actorRole; }
    public String getAction() { return action; }
    public String getTargetType() { return targetType; }
    public String getTargetId() { return targetId; }
    public String getReason() { return reason; }
    public String getMetadata() { return metadata; }
    public String getRequestId() { return requestId; }
    public String getIpAddress() { return ipAddress; }
    public Instant getCreatedAt() { return createdAt; }
}