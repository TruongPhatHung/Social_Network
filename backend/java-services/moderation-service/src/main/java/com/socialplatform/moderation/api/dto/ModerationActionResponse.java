package com.socialplatform.moderation.api.dto;

import com.socialplatform.moderation.domain.ModerationAction;
import com.socialplatform.moderation.domain.ModerationActionType;
import com.socialplatform.moderation.domain.ModerationTargetType;
import com.socialplatform.moderation.domain.ReportReasonCode;

import java.time.Instant;
import java.util.UUID;

public record ModerationActionResponse(
        UUID id,
        UUID caseId,
        ModerationTargetType targetType,
        UUID targetId,
        UUID targetOwnerId,
        ModerationActionType action,
        ReportReasonCode reasonCode,
        String reasonDetail,
        UUID actorId,
        String actorUsername,
        String actorRole,
        String requestId,
        String ipAddress,
        Instant createdAt
) {
    public static ModerationActionResponse from(ModerationAction a) {
        return new ModerationActionResponse(
                a.getId(),
                a.getCaseId(),
                a.getTargetType(),
                a.getTargetId(),
                a.getTargetOwnerId(),
                a.getAction(),
                a.getReasonCode(),
                a.getReasonDetail(),
                a.getActorId(),
                a.getActorUsername(),
                a.getActorRole(),
                a.getRequestId(),
                a.getIpAddress(),
                a.getCreatedAt()
        );
    }
}
