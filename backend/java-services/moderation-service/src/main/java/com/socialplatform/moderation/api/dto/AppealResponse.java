package com.socialplatform.moderation.api.dto;

import com.socialplatform.moderation.domain.*;

import java.time.Instant;
import java.util.UUID;

public record AppealResponse(
        UUID id,
        UUID actionId,
        UUID caseId,
        ModerationTargetType targetType,
        UUID targetId,
        ModerationActionType originalAction,
        String originalReason,
        UUID appellantId,
        String reason,
        AppealStatus status,
        UUID reviewedBy,
        String reviewNote,
        Instant reviewedAt,
        Instant createdAt
) {
    public static AppealResponse from(ModerationAppeal appeal) {
        ModerationAction action = appeal.getModerationAction();
        return new AppealResponse(
                appeal.getId(),
                action.getId(),
                action.getCaseId(),
                action.getTargetType(),
                action.getTargetId(),
                action.getAction(),
                action.getReasonDetail(),
                appeal.getAppellantId(),
                appeal.getReason(),
                appeal.getStatus(),
                appeal.getReviewedBy(),
                appeal.getReviewNote(),
                appeal.getReviewedAt(),
                appeal.getCreatedAt()
        );
    }
}
