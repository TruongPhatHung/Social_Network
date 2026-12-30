package com.socialplatform.identity.api;

import com.socialplatform.identity.api.dto.*;
import com.socialplatform.identity.application.AuthService;
import com.socialplatform.identity.security.IdentityPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Dang ky, dang nhap, refresh token va phien")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request,
            @RequestHeader(value = "User-Agent", required = false) String userAgent) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request, userAgent));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            @RequestHeader(value = "User-Agent", required = false) String userAgent) {
        return ResponseEntity.ok(authService.login(request, userAgent));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @Valid @RequestBody RefreshRequest request,
            @RequestHeader(value = "User-Agent", required = false) String userAgent) {
        return ResponseEntity.ok(authService.refresh(request, userAgent));
    }

    @PostMapping("/logout")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> logout(
            Authentication authentication,
            @Valid @RequestBody RefreshRequest request) {
        IdentityPrincipal principal = (IdentityPrincipal) authentication.getPrincipal();
        authService.logout(principal.accountId(), request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout-all")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> logoutAll(Authentication authentication) {
        IdentityPrincipal principal = (IdentityPrincipal) authentication.getPrincipal();
        authService.logoutAll(principal.accountId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<AccountMeResponse> me(Authentication authentication) {
        IdentityPrincipal principal = (IdentityPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(authService.getCurrentAccount(principal.accountId()));
    }
}