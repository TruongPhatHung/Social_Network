package com.socialplatform.content.infrastructure;

import java.util.List;
import java.util.UUID;

public record SocialGraphSnapshot(
        UUID userId,
        List<UUID> friendIds,
        List<UUID> followingIds,
        List<UUID> blockedIds
) {
    public static SocialGraphSnapshot empty(UUID userId) {
        return new SocialGraphSnapshot(userId, List.of(), List.of(), List.of());
    }
}
