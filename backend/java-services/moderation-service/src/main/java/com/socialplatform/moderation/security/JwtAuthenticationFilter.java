package com.socialplatform.moderation.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.socialplatform.moderation.api.dto.ApiErrorResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final SecretKey signingKey;
    private final String issuer;
    private final boolean requireAdmin2fa;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(
            @Value("${app.jwt.secret}") String jwtSecret,
            @Value("${app.jwt.issuer}") String issuer,
            @Value("${app.admin.require-2fa:false}") boolean requireAdmin2fa,
            ObjectMapper objectMapper) {
        this.signingKey = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        this.issuer = issuer;
        this.requireAdmin2fa = requireAdmin2fa;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = authHeader.substring(7).trim();
                Claims claims = Jwts.parser()
                        .verifyWith(signingKey)
                        .requireIssuer(issuer)
                        .build()
                        .parseSignedClaims(token)
                        .getPayload();

                String tokenType = claims.get("type", String.class);
                if ("ACCESS".equalsIgnoreCase(tokenType)) {
                    UUID userId = UUID.fromString(claims.getSubject());
                    String rawRole = claims.get("role", String.class);
                    String role = rawRole != null ? rawRole.trim().toUpperCase() : "MEMBER";
                    String username = claims.get("username", String.class);
                    boolean mfaVerified = Boolean.TRUE.equals(claims.get("mfa", Boolean.class));

                    AuthenticatedUser principal = new AuthenticatedUser(
                            userId,
                            username != null ? username : "",
                            role,
                            mfaVerified
                    );

                    var auth = new UsernamePasswordAuthenticationToken(
                            principal,
                            null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + role))
                    );
                    SecurityContextHolder.getContext().setAuthentication(auth);

                    String path = request.getRequestURI();
                    boolean isStaff = "MODERATOR".equals(role) || "ADMIN".equals(role) || "SUPER_ADMIN".equals(role);
                    if (requireAdmin2fa
                            && path.startsWith("/api/v1/admin/moderation")
                            && isStaff
                            && !mfaVerified) {
                        writeError(request, response, HttpStatus.FORBIDDEN, "MFA_REQUIRED",
                                "Tai khoan quan tri phai bat va xac thuc 2FA de truy cap API kiem duyet");
                        return;
                    }
                }
            } catch (Exception ignored) {
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }

    private void writeError(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpStatus status,
            String code,
            String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        String requestId = (String) request.getAttribute(RequestIdFilter.ATTR_NAME);
        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(),
                status.value(),
                code,
                message,
                request.getRequestURI(),
                requestId,
                Map.of()
        );
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
