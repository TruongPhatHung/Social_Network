package com.socialplatform.identity.api.dto;

import java.time.Instant;
import java.util.UUID;

public record AccountMeResponse(
    UUID id,
    String email,
    String username,
    String role,
    String status,
    Instant createdAt
) {}
