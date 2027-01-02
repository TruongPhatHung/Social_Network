package com.socialplatform.moderation.api;

import com.socialplatform.moderation.api.dto.*;
import com.socialplatform.moderation.application.AppealService;
import com.socialplatform.moderation.application.ModerationAdminService;
import com.socialplatform.moderation.domain.AppealStatus;
import com.socialplatform.moderation.domain.CasePriority;
import com.socialplatform.moderation.domain.CaseStatus;
import com.socialplatform.moderation.domain.ModerationTargetType;
import com.socialplatform.moderation.security.AuthenticatedUser;
import com.socialplatform.moderation.security.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/moderation")
public class ModerationAdminController {

    private final ModerationAdminService adminService;
    private final AppealService appealService;

    public ModerationAdminController(ModerationAdminService adminService, AppealService appealService) {
        this.adminService = adminService;
        this.appealService = appealService;
    }

    @GetMapping("/cases")
    public ResponseEntity<PagedResponse<ModerationCaseSummaryResponse>> listCases(
            @RequestParam(required = false) CaseStatus status,
            @RequestParam(required = false) CasePriority priority,
            @RequestParam(required = false) ModerationTargetType targetType,
            @RequestParam(required = false) UUID assignedTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.listCases(status, priority, targetType, assignedTo, page, size));
    }

    @GetMapping("/cases/{caseId}")
    public ResponseEntity<ModerationCaseDetailResponse> getCaseDetail(@PathVariable UUID caseId) {
        return ResponseEntity.ok(adminService.getCaseDetail(caseId));
    }

    @PostMapping("/cases/{caseId}/claim")
    public ResponseEntity<ModerationCaseSummaryResponse> claimCase(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID caseId) {
        return ResponseEntity.ok(adminService.claimCase(actor, caseId));
    }

    @PostMapping("/cases/{caseId}/release")
    public ResponseEntity<ModerationCaseSummaryResponse> releaseCase(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID caseId) {
        return ResponseEntity.ok(adminService.releaseCase(actor, caseId));
    }

    @PostMapping("/cases/{caseId}/resolve")
    public ResponseEntity<ModerationCaseDetailResponse> resolveCase(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID caseId,
            @Valid @RequestBody ResolveCaseRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(adminService.resolveCase(
                actor, caseId, request, authorizationHeader, extractRequestId(httpRequest), extractIp(httpRequest)));
    }

    @PostMapping("/targets/{targetType}/{targetId}/takedown")
    public ResponseEntity<ModerationActionResponse> proactiveTakedown(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable ModerationTargetType targetType,
            @PathVariable UUID targetId,
            @Valid @RequestBody ProactiveTakedownRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(adminService.proactiveTakedown(
                actor, targetType, targetId, request, extractRequestId(httpRequest), extractIp(httpRequest)));
    }

    @PostMapping("/targets/{targetType}/{targetId}/restore")
    public ResponseEntity<ModerationActionResponse> restoreTarget(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable ModerationTargetType targetType,
            @PathVariable UUID targetId,
            @Valid @RequestBody RestoreTargetRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(adminService.restoreTarget(
                actor, targetType, targetId, request, extractRequestId(httpRequest), extractIp(httpRequest)));
    }

    @GetMapping("/targets/{targetType}/{targetId}/actions")
    public ResponseEntity<List<ModerationActionResponse>> getTargetActions(
            @PathVariable ModerationTargetType targetType,
            @PathVariable UUID targetId) {
        return ResponseEntity.ok(adminService.getTargetActions(targetType, targetId));
    }

    @GetMapping("/appeals")
    public ResponseEntity<PagedResponse<AppealResponse>> listAppeals(
            @RequestParam(required = false) AppealStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(appealService.listAppeals(status, page, size));
    }

    @GetMapping("/appeals/{appealId}")
    public ResponseEntity<AppealDetailResponse> getAppealDetail(@PathVariable UUID appealId) {
        return ResponseEntity.ok(appealService.getAppealDetail(appealId));
    }

    @PostMapping("/appeals/{appealId}/review")
    public ResponseEntity<AppealDetailResponse> reviewAppeal(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID appealId,
            @Valid @RequestBody ReviewAppealRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(appealService.reviewAppeal(
                actor, appealId, request, authorizationHeader, extractRequestId(httpRequest), extractIp(httpRequest)));
    }

    private String extractRequestId(HttpServletRequest request) {
        return (String) request.getAttribute(RequestIdFilter.ATTR_NAME);
    }

    private String extractIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
