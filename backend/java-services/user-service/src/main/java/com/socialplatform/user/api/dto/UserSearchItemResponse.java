package com.socialplatform.user.api.dto;

import java.util.UUID;

public record UserSearchItemResponse(
        UUID userId,
        String username,
        String displayName,
        UUID avatarMediaId,
        String bio,
        boolean friend,
        boolean following
) {}
