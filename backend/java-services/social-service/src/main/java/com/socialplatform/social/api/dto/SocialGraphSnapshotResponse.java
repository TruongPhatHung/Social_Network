package com.socialplatform.social.api.dto;

import java.util.List;
import java.util.UUID;

public record SocialGraphSnapshotResponse(
        UUID userId,
        List<UUID> friendIds,
        List<UUID> followingIds,
        List<UUID> blockedIds
) {
}
