package com.socialplatform.social.api.dto;

import java.util.UUID;

public record RelationshipStatusResponse(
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
    public boolean isBlockedEitherWay() {
        return blockedByMe || blockedMe;
    }
}
