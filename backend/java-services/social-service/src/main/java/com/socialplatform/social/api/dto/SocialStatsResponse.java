package com.socialplatform.social.api.dto;

import java.util.UUID;

public record SocialStatsResponse(
        UUID userId,
        long friendsCount,
        long followersCount,
        long followingCount
) {
}
