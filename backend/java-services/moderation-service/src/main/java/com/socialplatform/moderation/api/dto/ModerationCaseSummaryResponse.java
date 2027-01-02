package com.socialplatform.moderation.api.dto;

import com.socialplatform.moderation.domain.*;

import java.time.Instant;
import java.util.UUID;

public record ModerationCaseSummaryResponse(
        UUID id,
        ModerationTargetType targetType,
        UUID targetId,
        UUID targetOwnerId,
        CaseStatus status,
        CasePriority priority,
        int reportCount,
        UUID assignedTo,
        ResolutionAction resolutionAction,
        UUID resolvedBy,
        Instant resolvedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static ModerationCaseSummaryResponse from(ModerationCase c) {
        return new ModerationCaseSummaryResponse(
                c.getId(),
                c.getTargetType(),
                c.getTargetId(),
                c.getTargetOwnerId(),
                c.getStatus(),
                c.getPriority(),
                c.getReportCount(),
                c.getAssignedTo(),
                c.getResolutionAction(),
                c.getResolvedBy(),
                c.getResolvedAt(),
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }
}
