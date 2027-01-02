package com.socialplatform.moderation.infrastructure;

import com.socialplatform.moderation.application.ApiException;
import com.socialplatform.moderation.domain.ModerationTargetType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class ContentServiceClient {

    private final RestClient restClient;
    private final String internalApiKey;

    public ContentServiceClient(
            @Value("${app.content.base-url:http://localhost:8084}") String baseUrl,
            @Value("${app.internal.api-key:change_me_internal_service_key}") String internalApiKey) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(5));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
        this.internalApiKey = internalApiKey;
    }

    public record ContentModerationUpdateResult(
            String targetType,
            UUID targetId,
            UUID ownerId,
            String previousStatus,
            String currentStatus,
            Instant moderatedAt
    ) {}

    public Map<String, Object> getSnapshot(ModerationTargetType targetType, UUID targetId) {
        try {
            Map<String, Object> snapshot = restClient.get()
                    .uri("/internal/v1/content/{targetType}/{targetId}/snapshot", targetType.name(), targetId)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            if (snapshot == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "CONTENT_SERVICE_INVALID_RESPONSE",
                        "Khong doc duoc snapshot tu content-service");
            }
            return snapshot;
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new ApiException(HttpStatus.NOT_FOUND, "TARGET_NOT_FOUND",
                        "Khong tim thay noi dung can xu ly trong content-service");
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY, "CONTENT_SERVICE_ERROR",
                    "Loi khi truy van content-service: HTTP " + ex.getStatusCode().value());
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "CONTENT_SERVICE_UNAVAILABLE",
                    "Khong the ket noi toi content-service: " + ex.getMessage());
        }
    }

    public ContentModerationUpdateResult updateModerationStatus(
            ModerationTargetType targetType,
            UUID targetId,
            String status,
            UUID moderatorId,
            String reason) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("status", status);
        payload.put("moderatorId", moderatorId);
        payload.put("reason", reason);

        try {
            ContentModerationUpdateResult res = restClient.patch()
                    .uri("/internal/v1/content/{targetType}/{targetId}/moderation-status", targetType.name(), targetId)
                    .header("X-Internal-Key", internalApiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(ContentModerationUpdateResult.class);
            if (res == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "CONTENT_SERVICE_INVALID_RESPONSE",
                        "Phan hoi cap nhat trang thai kiem duyet khong hop le");
            }
            return res;
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new ApiException(HttpStatus.NOT_FOUND, "TARGET_NOT_FOUND",
                        "Khong tim thay noi dung can go/khoi phuc trong content-service");
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY, "CONTENT_SERVICE_ERROR",
                    "Loi khi cap nhat trang thai noi dung: HTTP " + ex.getStatusCode().value());
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "CONTENT_SERVICE_UNAVAILABLE",
                    "Khong the ket noi toi content-service: " + ex.getMessage());
        }
    }

    public UUID extractOwnerId(Map<String, Object> snapshot) {
        Object raw = snapshot != null ? snapshot.get("ownerId") : null;
        if (raw == null) {
            return null;
        }
        try {
            return UUID.fromString(raw.toString());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
