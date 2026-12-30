package com.socialplatform.identity.api.dto;

import java.util.UUID;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        UUID accountId,
        String username,
        String role,
        boolean mfaRequired,
        boolean mfaVerified,
        String mfaChallengeToken
) {
    public static AuthResponse authenticated(
            String accessToken,
            String refreshToken,
            long expiresInSeconds,
            UUID accountId,
            String username,
            String role,
            boolean mfaVerified) {
        return new AuthResponse(
                accessToken, refreshToken, "Bearer", expiresInSeconds,
                accountId, username, role, false, mfaVerified, null);
    }

    public static AuthResponse mfaChallenge(
            UUID accountId,
            String username,
            String role,
            String challengeToken) {
        return new AuthResponse(
                null, null, null, 0L,
                accountId, username, role, true, false, challengeToken);
    }
}