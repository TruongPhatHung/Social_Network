package com.socialplatform.moderation.api;

import com.socialplatform.moderation.api.dto.AppealResponse;
import com.socialplatform.moderation.api.dto.CreateAppealRequest;
import com.socialplatform.moderation.api.dto.ModerationActionResponse;
import com.socialplatform.moderation.api.dto.PagedResponse;
import com.socialplatform.moderation.application.AppealService;
import com.socialplatform.moderation.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/appeals")
public class AppealController {

    private final AppealService appealService;

    public AppealController(AppealService appealService) {
        this.appealService = appealService;
    }

    @PostMapping
    public ResponseEntity<AppealResponse> createAppeal(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateAppealRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appealService.submitAppeal(user, request));
    }

    @GetMapping("/me")
    public ResponseEntity<PagedResponse<AppealResponse>> getMyAppeals(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(appealService.getMyAppeals(user, page, size));
    }

    @GetMapping("/actions")
    public ResponseEntity<PagedResponse<ModerationActionResponse>> getMyAppealableActions(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(appealService.getMyAppealableActions(user, page, size));
    }
}
