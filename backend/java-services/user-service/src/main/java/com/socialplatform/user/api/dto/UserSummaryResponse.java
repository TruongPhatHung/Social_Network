package com.socialplatform.user.api.dto;

import java.util.UUID;

public record UserSummaryResponse(
        UUID userId,
        String username,
        String displayName,
        UUID avatarMediaId
) {}
