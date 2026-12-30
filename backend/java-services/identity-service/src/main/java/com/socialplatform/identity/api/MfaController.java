package com.socialplatform.identity.api;

import com.socialplatform.identity.api.dto.*;
import com.socialplatform.identity.application.AuthService;
import com.socialplatform.identity.application.MfaService;
import com.socialplatform.identity.security.IdentityPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth/mfa")
@Tag(name = "MFA / 2FA", description = "Thiet lap va xac thuc 2FA TOTP")
public class MfaController {

    private final MfaService mfaService;
    private final AuthService authService;

    public MfaController(MfaService mfaService, AuthService authService) {
        this.mfaService = mfaService;
        this.authService = authService;
    }

    @PostMapping("/verify-login")
    public ResponseEntity<AuthResponse> verifyLogin(
            @Valid @RequestBody MfaVerifyLoginRequest request,
            @RequestHeader(value = "User-Agent", required = false) String userAgent) {
        return ResponseEntity.ok(authService.verifyMfaLogin(request, userAgent));
    }

    @PostMapping("/setup")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<MfaSetupResponse> setup(Authentication authentication) {
        IdentityPrincipal principal = (IdentityPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(mfaService.initSetup(principal));
    }

    @PostMapping("/confirm")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<MfaRecoveryCodesResponse> confirm(
            Authentication authentication,
            @Valid @RequestBody MfaCodeRequest request) {
        IdentityPrincipal principal = (IdentityPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(mfaService.confirmEnable(principal, request.code()));
    }

    @PostMapping("/disable")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> disable(
            Authentication authentication,
            @Valid @RequestBody MfaCodeRequest request) {
        IdentityPrincipal principal = (IdentityPrincipal) authentication.getPrincipal();
        mfaService.disable(principal, request.code());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/recovery-codes/regenerate")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<MfaRecoveryCodesResponse> regenerateRecoveryCodes(
            Authentication authentication,
            @Valid @RequestBody MfaCodeRequest request) {
        IdentityPrincipal principal = (IdentityPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(mfaService.regenerateRecoveryCodes(principal, request.code()));
    }
}