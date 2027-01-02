package com.socialplatform.moderation.api.dto;

import com.socialplatform.moderation.domain.*;

import java.time.Instant;
import java.util.UUID;

public record ReportResponse(
        UUID reportId,
        UUID caseId,
        ModerationTargetType targetType,
        UUID targetId,
        ReportReasonCode reasonCode,
        String description,
        CaseStatus caseStatus,
        CasePriority casePriority,
        int caseReportCount,
        Instant createdAt
) {
    public static ReportResponse from(ContentReport report) {
        ModerationCase mc = report.getModerationCase();
        return new ReportResponse(
                report.getId(),
                mc.getId(),
                mc.getTargetType(),
                mc.getTargetId(),
                report.getReasonCode(),
                report.getDescription(),
                mc.getStatus(),
                mc.getPriority(),
                mc.getReportCount(),
                report.getCreatedAt()
        );
    }
}
