package com.socialplatform.identity.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.socialplatform.identity.api.dto.ApiErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;

@Component
public class AdminMfaEnforcementFilter extends OncePerRequestFilter {

    private final SecurityPolicyService securityPolicyService;
    private final ObjectMapper objectMapper;

    public AdminMfaEnforcementFilter(SecurityPolicyService securityPolicyService, ObjectMapper objectMapper) {
        this.securityPolicyService = securityPolicyService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path.startsWith("/api/v1/admin/") && securityPolicyService.isAdmin2faEnforced()) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof IdentityPrincipal principal) {
                if (principal.role().isStaff() && !principal.mfaVerified()) {
                    response.setStatus(HttpStatus.FORBIDDEN.value());
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.setCharacterEncoding("UTF-8");
                    var body = new ApiErrorResponse(
                            Instant.now(),
                            HttpStatus.FORBIDDEN.value(),
                            "MFA_REQUIRED",
                            "Tai khoan quan tri bat buoc bat 2FA va dang nhap lai qua 2FA de su dung API nay",
                            path,
                            MDC.get(RequestIdFilter.MDC_KEY),
                            Map.of("setupEndpoint", "/api/v1/auth/mfa/setup")
                    );
                    objectMapper.writeValue(response.getOutputStream(), body);
                    return;
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}