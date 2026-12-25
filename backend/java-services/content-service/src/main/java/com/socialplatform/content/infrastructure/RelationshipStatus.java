package com.socialplatform.content.infrastructure;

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
                viewerId, targetId, viewerId.equals(targetId),
                false, false, false, null, null, false, false
        );
    }

    public boolean blockedEitherWay() {
        return blockedByMe || blockedMe;
    }
}
