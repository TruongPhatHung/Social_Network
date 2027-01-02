package com.socialplatform.moderation.application;

import com.socialplatform.moderation.api.dto.CreateReportRequest;
import com.socialplatform.moderation.api.dto.PagedResponse;
import com.socialplatform.moderation.api.dto.ReportResponse;
import com.socialplatform.moderation.domain.*;
import com.socialplatform.moderation.infrastructure.ContentReportRepository;
import com.socialplatform.moderation.infrastructure.ContentServiceClient;
import com.socialplatform.moderation.infrastructure.ModerationCaseRepository;
import com.socialplatform.moderation.security.AuthenticatedUser;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class ReportService {

    private static final EnumSet<CaseStatus> ACTIVE_STATUSES = EnumSet.of(CaseStatus.OPEN, CaseStatus.IN_REVIEW);

    private final ModerationCaseRepository caseRepository;
    private final ContentReportRepository reportRepository;
    private final ContentServiceClient contentServiceClient;

    public ReportService(
            ModerationCaseRepository caseRepository,
            ContentReportRepository reportRepository,
            ContentServiceClient contentServiceClient) {
        this.caseRepository = caseRepository;
        this.reportRepository = reportRepository;
        this.contentServiceClient = contentServiceClient;
    }

    @Transactional
    public ReportResponse submitReport(AuthenticatedUser user, CreateReportRequest request) {
        if (request.targetType() == ModerationTargetType.USER && request.targetId().equals(user.userId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CANNOT_REPORT_OWN_CONTENT",
                    "Ban khong the tu bao cao tai khoan cua chinh minh");
        }

        Instant now = Instant.now();
        UUID resolvedOwnerId = request.targetType() == ModerationTargetType.USER ? request.targetId() : null;
        Map<String, Object> capturedSnapshot = null;

        if (request.targetType() == ModerationTargetType.POST || request.targetType() == ModerationTargetType.COMMENT) {
            capturedSnapshot = contentServiceClient.getSnapshot(request.targetType(), request.targetId());
            resolvedOwnerId = contentServiceClient.extractOwnerId(capturedSnapshot);
            if (resolvedOwnerId != null && resolvedOwnerId.equals(user.userId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "CANNOT_REPORT_OWN_CONTENT",
                        "Ban khong the tu bao cao noi dung cua chinh minh");
            }
        }

        ModerationCase moderationCase = caseRepository
                .findFirstByTargetTypeAndTargetIdAndStatusIn(request.targetType(), request.targetId(), ACTIVE_STATUSES)
                .orElse(null);

        if (moderationCase != null) {
            if (moderationCase.getTargetOwnerId() != null && moderationCase.getTargetOwnerId().equals(user.userId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "CANNOT_REPORT_OWN_CONTENT",
                        "Ban khong the tu bao cao noi dung cua chinh minh");
            }
            if (reportRepository.existsByModerationCaseIdAndReporterId(moderationCase.getId(), user.userId())) {
                throw new ApiException(HttpStatus.CONFLICT, "REPORT_ALREADY_SUBMITTED",
                        "Ban da bao cao noi dung nay trong ho so dang xu ly");
            }

            int nextCount = moderationCase.getReportCount() + 1;
            moderationCase.setReportCount(nextCount);
            moderationCase.setPriority(computeEscalatedPriority(moderationCase.getPriority(), request.reasonCode(), nextCount));
            if (moderationCase.getTargetOwnerId() == null && resolvedOwnerId != null) {
                moderationCase.setTargetOwnerId(resolvedOwnerId);
            }
            if (capturedSnapshot != null && (moderationCase.getContentSnapshot() == null
                    || !moderationCase.getContentSnapshot().containsKey("content"))) {
                moderationCase.setContentSnapshot(capturedSnapshot);
            }
            moderationCase.setUpdatedAt(now);
            caseRepository.save(moderationCase);
        } else {
            moderationCase = new ModerationCase();
            moderationCase.setId(UUID.randomUUID());
            moderationCase.setTargetType(request.targetType());
            moderationCase.setTargetId(request.targetId());
            moderationCase.setTargetOwnerId(resolvedOwnerId);
            moderationCase.setStatus(CaseStatus.OPEN);
            moderationCase.setPriority(request.reasonCode().defaultPriority());
            moderationCase.setReportCount(1);
            moderationCase.setResolutionAction(ResolutionAction.NONE);

            if (capturedSnapshot != null) {
                moderationCase.setContentSnapshot(capturedSnapshot);
            } else {
                Map<String, Object> fallback = new LinkedHashMap<>();
                fallback.put("targetType", request.targetType().name());
                fallback.put("targetId", request.targetId().toString());
                fallback.put("capturedAt", now.toString());
                moderationCase.setContentSnapshot(fallback);
            }

            moderationCase.setCreatedAt(now);
            moderationCase.setUpdatedAt(now);
            caseRepository.save(moderationCase);
        }

        ContentReport report = new ContentReport();
        report.setId(UUID.randomUUID());
        report.setModerationCase(moderationCase);
        report.setReporterId(user.userId());
        report.setReasonCode(request.reasonCode());
        report.setDescription(request.description() != null && !request.description().isBlank()
                ? request.description().trim()
                : null);
        report.setCreatedAt(now);

        try {
            reportRepository.saveAndFlush(report);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "REPORT_ALREADY_SUBMITTED",
                    "Ban da bao cao noi dung nay roi");
        }

        return ReportResponse.from(report);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ReportResponse> getMyReports(AuthenticatedUser user, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<ReportResponse> data = reportRepository
                .findByReporterIdOrderByCreatedAtDesc(user.userId(), PageRequest.of(safePage, safeSize))
                .map(ReportResponse::from);
        return PagedResponse.from(data);
    }

    private CasePriority computeEscalatedPriority(CasePriority current, ReportReasonCode newReason, int reportCount) {
        CasePriority result = CasePriority.max(current, newReason.defaultPriority());
        if (reportCount >= 15) {
            return CasePriority.CRITICAL;
        }
        if (reportCount >= 5) {
            return CasePriority.max(result, CasePriority.HIGH);
        }
        return result;
    }
}
