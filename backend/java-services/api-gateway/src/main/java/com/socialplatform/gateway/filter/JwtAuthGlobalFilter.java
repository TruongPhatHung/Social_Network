package com.socialplatform.gateway.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Component
public class JwtAuthGlobalFilter implements GlobalFilter, Ordered {

    private static final String REDIS_SUSPENDED_PREFIX = "auth:suspended:";
    private static final String REDIS_MIN_VER_PREFIX = "auth:token_min_ver:";

    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh",
            "/api/v1/auth/mfa/verify-login",
            "/actuator/health"
    );

    private final SecretKey signingKey;
    private final String issuer;
    private final ObjectMapper objectMapper;
    private final ReactiveStringRedisTemplate redisTemplate;

    public JwtAuthGlobalFilter(
            @Value("${app.jwt.secret}") String jwtSecret,
            @Value("${app.jwt.issuer}") String issuer,
            ObjectMapper objectMapper,
            ReactiveStringRedisTemplate redisTemplate) {
        this.signingKey = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        this.issuer = issuer;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();

        // Luon xoa header noi bo de chong client gia mao danh tinh hoac internal key
        ServerHttpRequest cleanedRequest = request.mutate()
                .headers(h -> {
                    h.remove("X-User-Id");
                    h.remove("X-User-Role");
                    h.remove("X-User-Username");
                    h.remove("X-User-Mfa");
                    h.remove("X-Internal-Key");
                    h.remove("X-Internal-Api-Key");
                })
                .build();

        String path = request.getURI().getPath();
        boolean isPublicMediaRead = request.getMethod() == HttpMethod.GET
                && path.startsWith("/api/v1/media/files/");

        if (request.getMethod() == HttpMethod.OPTIONS || PUBLIC_PATHS.contains(path) || isPublicMediaRead) {
            return chain.filter(exchange.mutate().request(cleanedRequest).build());
        }

        String authHeader = cleanedRequest.getHeaders().getFirst("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return writeError(exchange, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                    "Vui long dang nhap de truy cap tai nguyen nay");
        }

        Claims claims;
        String userId;
        String role;
        String username;
        long tokenVersion;
        boolean mfaVerified;

        try {
            String token = authHeader.substring(7).trim();
            claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .requireIssuer(issuer)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String tokenType = claims.get("type", String.class);
            if (!"ACCESS".equalsIgnoreCase(tokenType)) {
                return writeError(exchange, HttpStatus.UNAUTHORIZED, "INVALID_TOKEN_TYPE",
                        "Loai token khong hop le");
            }

            userId = UUID.fromString(claims.getSubject()).toString();
            String rawRole = claims.get("role", String.class);
            if (rawRole == null || rawRole.isBlank()) {
                return writeError(exchange, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                        "Token thieu thong tin phan quyen");
            }
            role = rawRole.trim().toUpperCase();

            String rawUsername = claims.get("username", String.class);
            username = rawUsername != null ? rawUsername : "";

            Object verClaim = claims.get("ver");
            tokenVersion = (verClaim instanceof Number n) ? n.longValue() : 0L;

            Boolean mfaClaim = claims.get("mfa", Boolean.class);
            mfaVerified = Boolean.TRUE.equals(mfaClaim);
        } catch (Exception ex) {
            return writeError(exchange, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                    "Token khong hop le hoac da het han");
        }

        List<String> keys = List.of(
                REDIS_SUSPENDED_PREFIX + userId,
                REDIS_MIN_VER_PREFIX + userId
        );

        return redisTemplate.opsForValue().multiGet(keys)
                .flatMap(values -> {
                    String suspendedFlag = (values != null && values.size() > 0) ? values.get(0) : null;
                    String minVersionStr = (values != null && values.size() > 1) ? values.get(1) : null;

                    if (suspendedFlag != null && !suspendedFlag.isBlank()) {
                        return writeError(exchange, HttpStatus.FORBIDDEN, "ACCOUNT_SUSPENDED",
                                "Tai khoan cua ban dang bi dinh chi");
                    }

                    if (minVersionStr != null && !minVersionStr.isBlank()) {
                        try {
                            long minVersion = Long.parseLong(minVersionStr);
                            if (tokenVersion < minVersion) {
                                return writeError(exchange, HttpStatus.UNAUTHORIZED, "TOKEN_REVOKED",
                                        "Phien dang nhap da bi thu hoi, vui long dang nhap lai");
                            }
                        } catch (NumberFormatException ignored) {
                            // Bo qua neu gia tri Redis bi hong dinh dang
                        }
                    }

                    ServerHttpRequest authenticatedRequest = cleanedRequest.mutate()
                            .header("X-User-Id", userId)
                            .header("X-User-Role", role)
                            .header("X-User-Username", username)
                            .header("X-User-Mfa", String.valueOf(mfaVerified))
                            .build();

                    return chain.filter(exchange.mutate().request(authenticatedRequest).build());
                })
                .onErrorResume(ex -> writeError(exchange, HttpStatus.SERVICE_UNAVAILABLE, "AUTH_STORE_UNAVAILABLE",
                        "He thong xac thuc dang tam gian doan, vui long thu lai sau"));
    }

    private Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status, String code, String message) {
        var response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("code", code);
        body.put("message", message);
        body.put("path", exchange.getRequest().getURI().getPath());
        body.put("requestId", response.getHeaders().getFirst(RequestIdGlobalFilter.HEADER_NAME));
        body.put("details", Map.of());

        try {
            byte[] bytes = objectMapper.writeValueAsBytes(body);
            DataBuffer buffer = response.bufferFactory().wrap(bytes);
            return response.writeWith(Mono.just(buffer));
        } catch (Exception e) {
            return response.setComplete();
        }
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}