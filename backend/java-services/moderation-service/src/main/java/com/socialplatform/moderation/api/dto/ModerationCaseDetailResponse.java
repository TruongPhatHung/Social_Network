package com.socialplatform.moderation.api.dto;

import com.socialplatform.moderation.domain.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ModerationCaseDetailResponse(
        UUID id,
        ModerationTargetType targetType,
        UUID targetId,
        UUID targetOwnerId,
        CaseStatus status,
        CasePriority priority,
        int reportCount,
        Map<String, Object> contentSnapshot,
        UUID assignedTo,
        ResolutionAction resolutionAction,
        String resolutionNote,
        UUID resolvedBy,
        Instant resolvedAt,
        long ownerPriorViolations,
        List<CaseReportItem> reports,
        List<ModerationActionResponse> targetActions,
        Instant createdAt,
        Instant updatedAt
) {
    public record CaseReportItem(
            UUID id,
            UUID reporterId,
            ReportReasonCode reasonCode,
            String description,
            Instant createdAt
    ) {
        public static CaseReportItem from(ContentReport r) {
            return new CaseReportItem(
                    r.getId(),
                    r.getReporterId(),
                    r.getReasonCode(),
                    r.getDescription(),
                    r.getCreatedAt()
            );
        }
    }
}
