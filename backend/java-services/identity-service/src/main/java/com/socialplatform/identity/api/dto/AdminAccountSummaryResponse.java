package com.socialplatform.identity.api.dto;

import java.time.Instant;
import java.util.UUID;

public record AdminAccountSummaryResponse(
        UUID id,
        String email,
        String username,
        String role,
        String status,
        boolean totpEnabled,
        Instant suspendedUntil,
        Instant createdAt
) {
}