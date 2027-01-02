package com.socialplatform.moderation.infrastructure;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.socialplatform.moderation.application.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Component
public class IdentityServiceClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public IdentityServiceClient(
            @Value("${app.identity.base-url:http://localhost:8081}") String baseUrl,
            ObjectMapper objectMapper) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(5));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
        this.objectMapper = objectMapper;
    }

    public record SuspendPayload(Integer durationHours, String reason) {}

    public record ReasonPayload(String reason) {}

    public record IdentityAccountResult(
            UUID id,
            String username,
            String role,
            String status,
            Instant suspendedAt,
            Instant suspendedUntil,
            String suspensionReason
    ) {}

    public IdentityAccountResult suspendAccount(
            String authorizationHeader,
            String requestId,
            UUID accountId,
            Integer durationHours,
            String rawReason) {
        requireAuthHeader(authorizationHeader);
        String safeReason = normalizeReason(rawReason, "Moderation suspend: ");

        try {
            var spec = restClient.post()
                    .uri("/api/v1/admin/accounts/{accountId}/suspend", accountId)
                    .header("Authorization", authorizationHeader)
                    .contentType(MediaType.APPLICATION_JSON);
            if (requestId != null && !requestId.isBlank()) {
                spec = spec.header("X-Request-Id", requestId);
            }
            IdentityAccountResult res = spec
                    .body(new SuspendPayload(durationHours, safeReason))
                    .retrieve()
                    .body(IdentityAccountResult.class);
            if (res == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "IDENTITY_SERVICE_INVALID_RESPONSE",
                        "Phan hoi dinh chi tai khoan tu identity-service khong hop le");
            }
            return res;
        } catch (RestClientResponseException ex) {
            throw translateDownstreamError(ex, "Loi khi dinh chi tai khoan tren identity-service");
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "IDENTITY_SERVICE_UNAVAILABLE",
                    "Khong the ket noi toi identity-service: " + ex.getMessage());
        }
    }

    public IdentityAccountResult unsuspendAccount(
            String authorizationHeader,
            String requestId,
            UUID accountId,
            String rawReason) {
        requireAuthHeader(authorizationHeader);
        String safeReason = normalizeReason(rawReason, "Appeal approved: ");

        try {
            var spec = restClient.post()
                    .uri("/api/v1/admin/accounts/{accountId}/unsuspend", accountId)
                    .header("Authorization", authorizationHeader)
                    .contentType(MediaType.APPLICATION_JSON);
            if (requestId != null && !requestId.isBlank()) {
                spec = spec.header("X-Request-Id", requestId);
            }
            IdentityAccountResult res = spec
                    .body(new ReasonPayload(safeReason))
                    .retrieve()
                    .body(IdentityAccountResult.class);
            if (res == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "IDENTITY_SERVICE_INVALID_RESPONSE",
                        "Phan hoi mo khoa tai khoan tu identity-service khong hop le");
            }
            return res;
        } catch (RestClientResponseException ex) {
            throw translateDownstreamError(ex, "Loi khi mo khoa tai khoan tren identity-service");
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "IDENTITY_SERVICE_UNAVAILABLE",
                    "Khong the ket noi toi identity-service: " + ex.getMessage());
        }
    }

    private void requireAuthHeader(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                    "Thieu Authorization header de thuc thi lenh sang identity-service");
        }
    }

    private String normalizeReason(String rawReason, String prefix) {
        String text = rawReason != null ? rawReason.trim() : "";
        if (text.length() < 5) {
            text = prefix + text;
        }
        if (text.length() < 5) {
            text = "Vi pham tieu chuan cong dong";
        }
        return text.length() > 500 ? text.substring(0, 500) : text;
    }

    private ApiException translateDownstreamError(RestClientResponseException ex, String fallbackMessage) {
        int rawStatus = ex.getStatusCode().value();
        HttpStatus status = HttpStatus.resolve(rawStatus);
        if (status == null) {
            status = HttpStatus.BAD_GATEWAY;
        }
        String code = "IDENTITY_SERVICE_ERROR";
        String message = fallbackMessage + " (HTTP " + rawStatus + ")";
        try {
            String body = ex.getResponseBodyAsString();
            if (body != null && !body.isBlank()) {
                JsonNode root = objectMapper.readTree(body);
                if (root.hasNonNull("code")) {
                    code = root.get("code").asText();
                }
                if (root.hasNonNull("message")) {
                    message = root.get("message").asText();
                }
            }
        } catch (Exception ignored) {
        }
        return new ApiException(status, code, message);
    }
}
