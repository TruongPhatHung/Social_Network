package com.socialplatform.identity.api.dto;

import java.time.Instant;
import java.util.UUID;

public record AdminAccountDetailResponse(
        UUID id,
        String email,
        String username,
        String role,
        String status,
        long tokenVersion,
        boolean totpEnabled,
        Instant totpEnabledAt,
        long activeSessionCount,
        long remainingRecoveryCodes,
        Instant suspendedAt,
        Instant suspendedUntil,
        UUID suspendedBy,
        String suspensionReason,
        Instant createdAt,
        Instant updatedAt
) {
}