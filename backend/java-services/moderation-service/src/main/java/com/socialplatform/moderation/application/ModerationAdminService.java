package com.socialplatform.moderation.application;

import com.socialplatform.moderation.api.dto.*;
import com.socialplatform.moderation.domain.*;
import com.socialplatform.moderation.infrastructure.ContentReportRepository;
import com.socialplatform.moderation.infrastructure.ContentServiceClient;
import com.socialplatform.moderation.infrastructure.IdentityServiceClient;
import com.socialplatform.moderation.infrastructure.ModerationActionRepository;
import com.socialplatform.moderation.infrastructure.ModerationCaseRepository;
import com.socialplatform.moderation.security.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ModerationAdminService {

    private static final EnumSet<CaseStatus> ACTIVE_STATUSES = EnumSet.of(CaseStatus.OPEN, CaseStatus.IN_REVIEW);
    private static final EnumSet<ModerationActionType> VIOLATION_ACTIONS =
            EnumSet.of(ModerationActionType.TAKEDOWN, ModerationActionType.ESCALATE_SUSPEND);

    private final ModerationCaseRepository caseRepository;
    private final ContentReportRepository reportRepository;
    private final ModerationActionRepository actionRepository;
    private final ContentServiceClient contentServiceClient;
    private final IdentityServiceClient identityServiceClient;

    public ModerationAdminService(
            ModerationCaseRepository caseRepository,
            ContentReportRepository reportRepository,
            ModerationActionRepository actionRepository,
            ContentServiceClient contentServiceClient,
            IdentityServiceClient identityServiceClient) {
        this.caseRepository = caseRepository;
        this.reportRepository = reportRepository;
        this.actionRepository = actionRepository;
        this.contentServiceClient = contentServiceClient;
        this.identityServiceClient = identityServiceClient;
    }

    @Transactional(readOnly = true)
    public PagedResponse<ModerationCaseSummaryResponse> listCases(
            CaseStatus status,
            CasePriority priority,
            ModerationTargetType targetType,
            UUID assignedTo,
            int page,
            int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<ModerationCaseSummaryResponse> result = caseRepository
                .searchQueue(status, priority, targetType, assignedTo, PageRequest.of(safePage, safeSize))
                .map(ModerationCaseSummaryResponse::from);
        return PagedResponse.from(result);
    }

    @Transactional(readOnly = true)
    public ModerationCaseDetailResponse getCaseDetail(UUID caseId) {
        ModerationCase c = findCaseOrThrow(caseId);
        List<ModerationCaseDetailResponse.CaseReportItem> reports = reportRepository
                .findByModerationCaseIdOrderByCreatedAtAsc(caseId)
                .stream()
                .map(ModerationCaseDetailResponse.CaseReportItem::from)
                .toList();

        List<ModerationActionResponse> actions = actionRepository
                .findByTargetTypeAndTargetIdOrderByCreatedAtDesc(c.getTargetType(), c.getTargetId())
                .stream()
                .map(ModerationActionResponse::from)
                .toList();

        long priorViolations = c.getTargetOwnerId() != null
                ? actionRepository.countByTargetOwnerIdAndActionIn(c.getTargetOwnerId(), VIOLATION_ACTIONS)
                : 0L;

        return new ModerationCaseDetailResponse(
                c.getId(),
                c.getTargetType(),
                c.getTargetId(),
                c.getTargetOwnerId(),
                c.getStatus(),
                c.getPriority(),
                c.getReportCount(),
                c.getContentSnapshot(),
                c.getAssignedTo(),
                c.getResolutionAction(),
                c.getResolutionNote(),
                c.getResolvedBy(),
                c.getResolvedAt(),
                priorViolations,
                reports,
                actions,
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }

    @Transactional
    public ModerationCaseSummaryResponse claimCase(AuthenticatedUser actor, UUID caseId) {
        ModerationCase c = findCaseOrThrow(caseId);
        if (c.getStatus() == CaseStatus.RESOLVED || c.getStatus() == CaseStatus.DISMISSED) {
            throw new ApiException(HttpStatus.CONFLICT, "CASE_ALREADY_CLOSED",
                    "Ho so nay da duoc dong, khong the nhan xu ly");
        }
        if (c.getStatus() == CaseStatus.IN_REVIEW) {
            throw new ApiException(HttpStatus.CONFLICT, "CASE_ALREADY_CLAIMED",
                    "Ho so nay da co kiem duyet vien nhan xu ly");
        }
        c.setStatus(CaseStatus.IN_REVIEW);
        c.setAssignedTo(actor.userId());
        c.setUpdatedAt(Instant.now());
        return ModerationCaseSummaryResponse.from(caseRepository.saveAndFlush(c));
    }

    @Transactional
    public ModerationCaseSummaryResponse releaseCase(AuthenticatedUser actor, UUID caseId) {
        ModerationCase c = findCaseOrThrow(caseId);
        if (c.getStatus() != CaseStatus.IN_REVIEW) {
            throw new ApiException(HttpStatus.CONFLICT, "CASE_NOT_IN_REVIEW",
                    "Chi co the nha ho so dang o trang thai IN_REVIEW");
        }
        boolean isAdminOrSuper = isAdminOrSuperAdmin(actor);
        if (!isAdminOrSuper && (c.getAssignedTo() == null || !c.getAssignedTo().equals(actor.userId()))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "CASE_ASSIGNED_TO_OTHER",
                    "Chi nguoi dang nhan ho so hoac ADMIN/SUPER_ADMIN moi duoc nha ho so nay");
        }
        c.setStatus(CaseStatus.OPEN);
        c.setAssignedTo(null);
        c.setUpdatedAt(Instant.now());
        return ModerationCaseSummaryResponse.from(caseRepository.saveAndFlush(c));
    }

    @Transactional
    public ModerationCaseDetailResponse resolveCase(
            AuthenticatedUser actor,
            UUID caseId,
            ResolveCaseRequest request,
            String authorizationHeader,
            String requestId,
            String ipAddress) {
        ModerationCase c = findCaseOrThrow(caseId);
        if (!ACTIVE_STATUSES.contains(c.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "CASE_ALREADY_CLOSED",
                    "Ho so nay da duoc xu ly truoc do");
        }
        boolean isAdminOrSuper = isAdminOrSuperAdmin(actor);
        if (c.getStatus() == CaseStatus.IN_REVIEW
                && c.getAssignedTo() != null
                && !c.getAssignedTo().equals(actor.userId())
                && !isAdminOrSuper) {
            throw new ApiException(HttpStatus.CONFLICT, "CASE_ASSIGNED_TO_OTHER",
                    "Ho so dang duoc kiem duyet vien khac xu ly");
        }

        Instant now = Instant.now();
        String note = request.note().trim();

        switch (request.decision()) {
            case DISMISS -> {
                c.setStatus(CaseStatus.DISMISSED);
                c.setResolutionAction(ResolutionAction.NONE);
                finalizeCase(c, actor, note, now);
                recordAction(c.getId(), c.getTargetType(), c.getTargetId(), c.getTargetOwnerId(),
                        ModerationActionType.DISMISS, request.reasonCode(), note, actor, requestId, ipAddress, now);
            }
            case HIDE -> {
                applyContentStatusIfSupported(c, "HIDDEN_BY_MOD", actor.userId(), note);
                c.setStatus(CaseStatus.RESOLVED);
                c.setResolutionAction(ResolutionAction.CONTENT_HIDDEN);
                finalizeCase(c, actor, note, now);
                recordAction(c.getId(), c.getTargetType(), c.getTargetId(), c.getTargetOwnerId(),
                        ModerationActionType.TAKEDOWN, request.reasonCode(), note, actor, requestId, ipAddress, now);
            }
            case TAKEDOWN -> {
                applyContentStatusIfSupported(c, "REMOVED_BY_MOD", actor.userId(), note);
                c.setStatus(CaseStatus.RESOLVED);
                c.setResolutionAction(ResolutionAction.CONTENT_REMOVED);
                finalizeCase(c, actor, note, now);
                recordAction(c.getId(), c.getTargetType(), c.getTargetId(), c.getTargetOwnerId(),
                        ModerationActionType.TAKEDOWN, request.reasonCode(), note, actor, requestId, ipAddress, now);
            }
            case TAKEDOWN_AND_SUSPEND -> {
                boolean isContentTarget = c.getTargetType() == ModerationTargetType.POST
                        || c.getTargetType() == ModerationTargetType.COMMENT;
                UUID ownerId = c.getTargetType() == ModerationTargetType.USER
                        ? c.getTargetId()
                        : c.getTargetOwnerId();

                if (isContentTarget) {
                    Map<String, Object> snapshot = contentServiceClient.getSnapshot(c.getTargetType(), c.getTargetId());
                    if (ownerId == null) {
                        ownerId = contentServiceClient.extractOwnerId(snapshot);
                    }
                    if (c.getContentSnapshot() == null || !c.getContentSnapshot().containsKey("content")) {
                        c.setContentSnapshot(snapshot);
                    }
                }
                if (ownerId == null) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "TARGET_OWNER_UNKNOWN",
                            "Khong xac dinh duoc chu so huu tai khoan de dinh chi");
                }
                c.setTargetOwnerId(ownerId);

                // Goi identity-service dinh chi truoc (kiem tra cap bac role, han muc 168h, Redis, AuditLog)
                identityServiceClient.suspendAccount(
                        authorizationHeader, requestId, ownerId, request.durationHours(), note);

                if (isContentTarget) {
                    contentServiceClient.updateModerationStatus(
                            c.getTargetType(), c.getTargetId(), "REMOVED_BY_MOD", actor.userId(), note);
                }

                c.setStatus(CaseStatus.RESOLVED);
                c.setResolutionAction(ResolutionAction.USER_SUSPENDED);
                finalizeCase(c, actor, note, now);

                if (isContentTarget) {
                    recordAction(c.getId(), c.getTargetType(), c.getTargetId(), ownerId,
                            ModerationActionType.TAKEDOWN, request.reasonCode(), note, actor, requestId, ipAddress, now);
                }

                String suspendDetail = note + (request.durationHours() != null
                        ? " [durationHours=" + request.durationHours() + "]"
                        : " [PERMANENT]");
                recordAction(c.getId(), ModerationTargetType.USER, ownerId, ownerId,
                        ModerationActionType.ESCALATE_SUSPEND, request.reasonCode(), suspendDetail,
                        actor, requestId, ipAddress, now);
            }
        }

        return getCaseDetail(caseId);
    }

    @Transactional
    public ModerationActionResponse proactiveTakedown(
            AuthenticatedUser actor,
            ModerationTargetType targetType,
            UUID targetId,
            ProactiveTakedownRequest request,
            String requestId,
            String ipAddress) {
        if (targetType == ModerationTargetType.USER) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_TARGET_TYPE",
                    "Voi tai khoan USER hay dung API suspend cua identity-service");
        }

        Instant now = Instant.now();
        String reason = request.reason().trim();
        boolean hideOnly = Boolean.TRUE.equals(request.hideOnly());
        String newStatus = hideOnly ? "HIDDEN_BY_MOD" : "REMOVED_BY_MOD";

        Map<String, Object> snapshot = contentServiceClient.getSnapshot(targetType, targetId);
        UUID ownerId = contentServiceClient.extractOwnerId(snapshot);

        contentServiceClient.updateModerationStatus(targetType, targetId, newStatus, actor.userId(), reason);

        UUID linkedCaseId = null;
        ModerationCase openCase = caseRepository
                .findFirstByTargetTypeAndTargetIdAndStatusIn(targetType, targetId, ACTIVE_STATUSES)
                .orElse(null);
        if (openCase != null) {
            linkedCaseId = openCase.getId();
            if (openCase.getTargetOwnerId() == null && ownerId != null) {
                openCase.setTargetOwnerId(ownerId);
            }
            if (openCase.getContentSnapshot() == null) {
                openCase.setContentSnapshot(snapshot);
            }
            openCase.setStatus(CaseStatus.RESOLVED);
            openCase.setAssignedTo(actor.userId());
            openCase.setResolutionAction(hideOnly ? ResolutionAction.CONTENT_HIDDEN : ResolutionAction.CONTENT_REMOVED);
            openCase.setResolutionNote(reason);
            openCase.setResolvedBy(actor.userId());
            openCase.setResolvedAt(now);
            openCase.setUpdatedAt(now);
            caseRepository.save(openCase);
        }

        ModerationAction saved = recordAction(linkedCaseId, targetType, targetId, ownerId,
                ModerationActionType.TAKEDOWN, request.reasonCode(), reason, actor, requestId, ipAddress, now);
        return ModerationActionResponse.from(saved);
    }

    @Transactional
    public ModerationActionResponse restoreTarget(
            AuthenticatedUser actor,
            ModerationTargetType targetType,
            UUID targetId,
            RestoreTargetRequest request,
            String requestId,
            String ipAddress) {
        if (targetType == ModerationTargetType.USER) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_TARGET_TYPE",
                    "Voi tai khoan USER hay dung API unsuspend cua identity-service");
        }

        Instant now = Instant.now();
        String reason = request.reason().trim();

        var updateResult = contentServiceClient.updateModerationStatus(
                targetType, targetId, "ACTIVE", actor.userId(), reason);

        ModerationAction saved = recordAction(null, targetType, targetId, updateResult.ownerId(),
                ModerationActionType.RESTORE, null, reason, actor, requestId, ipAddress, now);
        return ModerationActionResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ModerationActionResponse> getTargetActions(ModerationTargetType targetType, UUID targetId) {
        return actionRepository.findByTargetTypeAndTargetIdOrderByCreatedAtDesc(targetType, targetId)
                .stream()
                .map(ModerationActionResponse::from)
                .toList();
    }

    private void finalizeCase(ModerationCase c, AuthenticatedUser actor, String note, Instant now) {
        if (c.getAssignedTo() == null) {
            c.setAssignedTo(actor.userId());
        }
        c.setResolutionNote(note);
        c.setResolvedBy(actor.userId());
        c.setResolvedAt(now);
        c.setUpdatedAt(now);
        caseRepository.saveAndFlush(c);
    }

    private boolean isAdminOrSuperAdmin(AuthenticatedUser actor) {
        return "ADMIN".equalsIgnoreCase(actor.role()) || "SUPER_ADMIN".equalsIgnoreCase(actor.role());
    }

    private void applyContentStatusIfSupported(ModerationCase c, String status, UUID moderatorId, String reason) {
        if (c.getTargetType() == ModerationTargetType.POST || c.getTargetType() == ModerationTargetType.COMMENT) {
            var res = contentServiceClient.updateModerationStatus(
                    c.getTargetType(), c.getTargetId(), status, moderatorId, reason);
            if (c.getTargetOwnerId() == null && res.ownerId() != null) {
                c.setTargetOwnerId(res.ownerId());
            }
        }
    }

    private ModerationAction recordAction(
            UUID caseId,
            ModerationTargetType targetType,
            UUID targetId,
            UUID targetOwnerId,
            ModerationActionType actionType,
            ReportReasonCode reasonCode,
            String reasonDetail,
            AuthenticatedUser actor,
            String requestId,
            String ipAddress,
            Instant now) {
        ModerationAction action = new ModerationAction();
        action.setId(UUID.randomUUID());
        action.setCaseId(caseId);
        action.setTargetType(targetType);
        action.setTargetId(targetId);
        action.setTargetOwnerId(targetOwnerId);
        action.setAction(actionType);
        action.setReasonCode(reasonCode);
        action.setReasonDetail(reasonDetail);
        action.setActorId(actor.userId());
        action.setActorUsername(actor.username());
        action.setActorRole(actor.role());
        action.setRequestId(requestId);
        action.setIpAddress(ipAddress);
        action.setCreatedAt(now);
        return actionRepository.save(action);
    }

    private ModerationCase findCaseOrThrow(UUID caseId) {
        return caseRepository.findById(caseId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CASE_NOT_FOUND",
                        "Khong tim thay ho so kiem duyet"));
    }
}
