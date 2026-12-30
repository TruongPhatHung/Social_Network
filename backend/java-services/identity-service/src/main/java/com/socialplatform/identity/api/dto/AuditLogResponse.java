package com.socialplatform.identity.api.dto;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(
        UUID id,
        UUID actorId,
        String actorUsername,
        String actorRole,
        String action,
        String targetType,
        String targetId,
        String reason,
        String metadata,
        String requestId,
        String ipAddress,
        Instant createdAt
) {
}