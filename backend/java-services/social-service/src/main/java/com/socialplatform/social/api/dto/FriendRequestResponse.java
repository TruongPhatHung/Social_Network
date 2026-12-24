package com.socialplatform.social.api.dto;

import com.socialplatform.social.domain.FriendRequest;
import com.socialplatform.social.domain.FriendRequestStatus;

import java.time.Instant;
import java.util.UUID;

public record FriendRequestResponse(
        UUID id,
        UUID requesterId,
        UUID addresseeId,
        FriendRequestStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static FriendRequestResponse from(FriendRequest entity) {
        return new FriendRequestResponse(
                entity.getId(),
                entity.getRequesterId(),
                entity.getAddresseeId(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
