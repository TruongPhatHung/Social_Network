package com.socialplatform.moderation.api.dto;

import com.socialplatform.moderation.domain.*;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AppealDetailResponse(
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
        UUID restoreActionId,
        Map<String, Object> contentSnapshot,
        Instant createdAt
) {
    public static AppealDetailResponse from(
            ModerationAppeal appeal,
            Map<String, Object> contentSnapshot,
            UUID restoreActionId) {
        ModerationAction action = appeal.getModerationAction();
        return new AppealDetailResponse(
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
                restoreActionId,
                contentSnapshot,
                appeal.getCreatedAt()
        );
    }
}
