package com.socialplatform.user.infrastructure;

import java.util.UUID;

public record RelationshipStatus(
        UUID viewerId,
        UUID targetId,
        boolean self,
        boolean friend,
        boolean following,
        boolean followedBy,
        UUID pendingIncomingRequestId,
        UUID pendingOutgoingRequestId,
        boolean blockedByMe,
        boolean blockedMe
) {
    public static RelationshipStatus empty(UUID viewerId, UUID targetId) {
        return new RelationshipStatus(
                viewerId, targetId, false, false, false, false, null, null, false, false
        );
    }
}
