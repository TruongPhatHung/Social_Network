package com.socialplatform.user.security;

import java.util.UUID;

public record AuthenticatedUser(
        UUID userId,
        String username,
        String role
) {}
