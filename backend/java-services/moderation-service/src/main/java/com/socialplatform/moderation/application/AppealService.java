package com.socialplatform.moderation.application;

import com.socialplatform.moderation.api.dto.*;
import com.socialplatform.moderation.domain.*;
import com.socialplatform.moderation.infrastructure.*;
import com.socialplatform.moderation.security.AuthenticatedUser;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Map;
import java.util.UUID;

@Service
public class AppealService {

    private static final EnumSet<ModerationActionType> APPEALABLE_ACTIONS =
            EnumSet.of(ModerationActionType.TAKEDOWN, ModerationActionType.ESCALATE_SUSPEND);

    private final ModerationAppealRepository appealRepository;
    private final ModerationActionRepository actionRepository;
    private final ModerationCaseRepository caseRepository;
    private final ContentServiceClient contentServiceClient;
    private final IdentityServiceClient identityServiceClient;

    public AppealService(
            ModerationAppealRepository appealRepository,
            ModerationActionRepository actionRepository,
            ModerationCaseRepository caseRepository,
            ContentServiceClient contentServiceClient,
            IdentityServiceClient identityServiceClient) {
        this.appealRepository = appealRepository;
        this.actionRepository = actionRepository;
        this.caseRepository = caseRepository;
        this.contentServiceClient = contentServiceClient;
        this.identityServiceClient = identityServiceClient;
    }

    @Transactional
    public AppealResponse submitAppeal(AuthenticatedUser user, CreateAppealRequest request) {
        ModerationAction action = actionRepository.findById(request.actionId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACTION_NOT_FOUND",
                        "Khong tim thay quyet dinh kiem duyet can khang cao"));

        if (action.getTargetOwnerId() == null || !action.getTargetOwnerId().equals(user.userId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_TARGET_OWNER",
                    "Ban chi co the khang cao quyet dinh kiem duyet ap dung len noi dung hoac tai khoan cua chinh minh");
        }

        if (!APPEALABLE_ACTIONS.contains(action.getAction())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ACTION_NOT_APPEALABLE",
                    "Quyet dinh kiem duyet loai " + action.getAction() + " khong thuoc dien duoc khang cao");
        }

        if (appealRepository.existsByModerationActionId(action.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "APPEAL_ALREADY_EXISTS",
                    "Ban da gui khang cao cho quyet dinh kiem duyet nay roi");
        }

        ModerationAppeal appeal = new ModerationAppeal();
        appeal.setId(UUID.randomUUID());
        appeal.setModerationAction(action);
        appeal.setAppellantId(user.userId());
        appeal.setReason(request.reason().trim());
        appeal.setStatus(AppealStatus.PENDING);
        appeal.setCreatedAt(Instant.now());

        try {
            appealRepository.saveAndFlush(appeal);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "APPEAL_ALREADY_EXISTS",
                    "Ban da gui khang cao cho quyet dinh kiem duyet nay roi");
        }

        return AppealResponse.from(appeal);
    }

    @Transactional(readOnly = true)
    public PagedResponse<AppealResponse> getMyAppeals(AuthenticatedUser user, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<AppealResponse> data = appealRepository
                .findByAppellantIdOrderByCreatedAtDesc(user.userId(), PageRequest.of(safePage, safeSize))
                .map(AppealResponse::from);
        return PagedResponse.from(data);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ModerationActionResponse> getMyAppealableActions(AuthenticatedUser user, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<ModerationActionResponse> data = actionRepository
                .findByTargetOwnerIdAndActionInOrderByCreatedAtDesc(
                        user.userId(), APPEALABLE_ACTIONS, PageRequest.of(safePage, safeSize))
                .map(ModerationActionResponse::from);
        return PagedResponse.from(data);
    }

    @Transactional(readOnly = true)
    public PagedResponse<AppealResponse> listAppeals(AppealStatus status, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<AppealResponse> data = appealRepository
                .searchAppeals(status, PageRequest.of(safePage, safeSize))
                .map(AppealResponse::from);
        return PagedResponse.from(data);
    }

    @Transactional(readOnly = true)
    public AppealDetailResponse getAppealDetail(UUID appealId) {
        ModerationAppeal appeal = findAppealOrThrow(appealId);
        Map<String, Object> snapshot = loadCaseSnapshot(appeal.getModerationAction());
        return AppealDetailResponse.from(appeal, snapshot, null);
    }

    @Transactional
    public AppealDetailResponse reviewAppeal(
            AuthenticatedUser actor,
            UUID appealId,
            ReviewAppealRequest request,
            String authorizationHeader,
            String requestId,
            String ipAddress) {
        ModerationAppeal appeal = findAppealOrThrow(appealId);
        if (appeal.getStatus() != AppealStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "APPEAL_ALREADY_REVIEWED",
                    "Khang cao nay da duoc xet duyet truoc do");
        }

        Instant now = Instant.now();
        String note = request.reviewNote().trim();
        UUID restoreActionId = null;
        ModerationAction originalAction = appeal.getModerationAction();

        if (request.decision() == AppealDecision.APPROVED) {
            String restoreReason = "Appeal approved (" + appeal.getId() + "): " + note;

            if (originalAction.getAction() == ModerationActionType.TAKEDOWN
                    && (originalAction.getTargetType() == ModerationTargetType.POST
                    || originalAction.getTargetType() == ModerationTargetType.COMMENT)) {
                contentServiceClient.updateModerationStatus(
                        originalAction.getTargetType(),
                        originalAction.getTargetId(),
                        "ACTIVE",
                        actor.userId(),
                        restoreReason
                );
                restoreActionId = recordRestoreAction(originalAction, restoreReason, actor, requestId, ipAddress, now);
            } else if (originalAction.getAction() == ModerationActionType.ESCALATE_SUSPEND
                    && originalAction.getTargetType() == ModerationTargetType.USER) {
                identityServiceClient.unsuspendAccount(
                        authorizationHeader,
                        requestId,
                        originalAction.getTargetId(),
                        restoreReason
                );
                restoreActionId = recordRestoreAction(originalAction, restoreReason, actor, requestId, ipAddress, now);
            }

            appeal.setStatus(AppealStatus.APPROVED);
        } else {
            appeal.setStatus(AppealStatus.REJECTED);
        }

        appeal.setReviewedBy(actor.userId());
        appeal.setReviewNote(note);
        appeal.setReviewedAt(now);
        appealRepository.saveAndFlush(appeal);

        Map<String, Object> snapshot = loadCaseSnapshot(originalAction);
        return AppealDetailResponse.from(appeal, snapshot, restoreActionId);
    }

    private UUID recordRestoreAction(
            ModerationAction originalAction,
            String reasonDetail,
            AuthenticatedUser actor,
            String requestId,
            String ipAddress,
            Instant now) {
        ModerationAction restore = new ModerationAction();
        restore.setId(UUID.randomUUID());
        restore.setCaseId(originalAction.getCaseId());
        restore.setTargetType(originalAction.getTargetType());
        restore.setTargetId(originalAction.getTargetId());
        restore.setTargetOwnerId(originalAction.getTargetOwnerId());
        restore.setAction(ModerationActionType.RESTORE);
        restore.setReasonCode(null);
        restore.setReasonDetail(reasonDetail);
        restore.setActorId(actor.userId());
        restore.setActorUsername(actor.username());
        restore.setActorRole(actor.role());
        restore.setRequestId(requestId);
        restore.setIpAddress(ipAddress);
        restore.setCreatedAt(now);
        return actionRepository.save(restore).getId();
    }

    private Map<String, Object> loadCaseSnapshot(ModerationAction action) {
        if (action.getCaseId() == null) {
            return null;
        }
        return caseRepository.findById(action.getCaseId())
                .map(ModerationCase::getContentSnapshot)
                .orElse(null);
    }

    private ModerationAppeal findAppealOrThrow(UUID appealId) {
        return appealRepository.findWithActionById(appealId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "APPEAL_NOT_FOUND",
                        "Khong tim thay don khang cao"));
    }
}
