package com.socialplatform.identity.api.dto;

import java.util.UUID;

public record AuthResponse(
    String accessToken,
    String refreshToken,
    String tokenType,
    long expiresInSeconds,
    UUID accountId,
    String username,
    String role
) {}
