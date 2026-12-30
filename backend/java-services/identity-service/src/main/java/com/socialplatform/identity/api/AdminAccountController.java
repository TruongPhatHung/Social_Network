package com.socialplatform.identity.api;

import com.socialplatform.identity.api.dto.*;
import com.socialplatform.identity.application.AdminAccountService;
import com.socialplatform.identity.domain.AccountRole;
import com.socialplatform.identity.domain.AccountStatus;
import com.socialplatform.identity.security.IdentityPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/accounts")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin Accounts", description = "Quan ly tai khoan, vai tro, dinh chi va 2FA")
public class AdminAccountController {

    private final AdminAccountService adminAccountService;

    public AdminAccountController(AdminAccountService adminAccountService) {
        this.adminAccountService = adminAccountService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN','SUPER_ADMIN')")
    public ResponseEntity<PageResponse<AdminAccountSummaryResponse>> listAccounts(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) AccountRole role,
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminAccountService.searchAccounts(q, role, status, page, size));
    }

    @GetMapping("/{accountId}")
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN','SUPER_ADMIN')")
    public ResponseEntity<AdminAccountDetailResponse> getAccount(@PathVariable UUID accountId) {
        return ResponseEntity.ok(adminAccountService.getAccountDetail(accountId));
    }

    @PostMapping("/{accountId}/suspend")
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN','SUPER_ADMIN')")
    public ResponseEntity<AdminAccountDetailResponse> suspendAccount(
            Authentication authentication,
            @PathVariable UUID accountId,
            @Valid @RequestBody SuspendAccountRequest request) {
        IdentityPrincipal actor = (IdentityPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(adminAccountService.suspendAccount(actor, accountId, request));
    }

    @PostMapping("/{accountId}/unsuspend")
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN','SUPER_ADMIN')")
    public ResponseEntity<AdminAccountDetailResponse> unsuspendAccount(
            Authentication authentication,
            @PathVariable UUID accountId,
            @Valid @RequestBody ReasonRequest request) {
        IdentityPrincipal actor = (IdentityPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(adminAccountService.unsuspendAccount(actor, accountId, request));
    }

    @PatchMapping("/{accountId}/role")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<AdminAccountDetailResponse> updateRole(
            Authentication authentication,
            @PathVariable UUID accountId,
            @Valid @RequestBody UpdateRoleRequest request) {
        IdentityPrincipal actor = (IdentityPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(adminAccountService.updateRole(actor, accountId, request));
    }

    @PostMapping("/{accountId}/revoke-sessions")
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN','SUPER_ADMIN')")
    public ResponseEntity<Void> revokeSessions(
            Authentication authentication,
            @PathVariable UUID accountId,
            @Valid @RequestBody ReasonRequest request) {
        IdentityPrincipal actor = (IdentityPrincipal) authentication.getPrincipal();
        adminAccountService.revokeSessions(actor, accountId, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{accountId}/reset-mfa")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<AdminAccountDetailResponse> resetMfa(
            Authentication authentication,
            @PathVariable UUID accountId,
            @Valid @RequestBody ReasonRequest request) {
        IdentityPrincipal actor = (IdentityPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(adminAccountService.resetMfa(actor, accountId, request));
    }
}