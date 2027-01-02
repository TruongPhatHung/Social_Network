package com.socialplatform.moderation.security;

import java.util.UUID;

public record AuthenticatedUser(
        UUID userId,
        String username,
        String role,
        boolean mfaVerified
) {
}
