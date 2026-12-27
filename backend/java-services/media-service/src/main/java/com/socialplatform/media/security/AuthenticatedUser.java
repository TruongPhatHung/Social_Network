package com.socialplatform.media.security;

import java.util.UUID;

public record AuthenticatedUser(
        UUID accountId,
        String username,
        String role
) {
}
