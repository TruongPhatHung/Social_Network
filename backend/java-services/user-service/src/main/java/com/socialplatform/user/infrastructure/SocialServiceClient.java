package com.socialplatform.user.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.UUID;

@Component
public class SocialServiceClient {

    private static final Logger log = LoggerFactory.getLogger(SocialServiceClient.class);

    private final RestClient restClient;
    private final String internalApiKey;

    public SocialServiceClient(
            @Value("${app.social.base-url:http://localhost:8083}") String baseUrl,
            @Value("${app.internal.api-key:change_me_internal_service_key}") String internalApiKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(3));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
        this.internalApiKey = internalApiKey;
    }

    public RelationshipStatus getRelationship(UUID viewerId, UUID targetId) {
        try {
            RelationshipStatus response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/internal/v1/social/relationships")
                            .queryParam("viewerId", viewerId)
                            .queryParam("targetId", targetId)
                            .build())
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(RelationshipStatus.class);
            return response != null ? response : RelationshipStatus.empty(viewerId, targetId);
        } catch (Exception ex) {
            log.warn("Khong the goi social-service kiem tra quan he ({} -> {}): {}",
                    viewerId, targetId, ex.getMessage());
            return RelationshipStatus.empty(viewerId, targetId);
        }
    }

    public SocialGraphSnapshot getGraphSnapshot(UUID userId) {
        try {
            SocialGraphSnapshot response = restClient.get()
                    .uri("/internal/v1/social/graph/{userId}", userId)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(SocialGraphSnapshot.class);
            return response != null ? response : SocialGraphSnapshot.empty(userId);
        } catch (Exception ex) {
            log.warn("Khong the goi social-service lay graph snapshot cho {}: {}",
                    userId, ex.getMessage());
            return SocialGraphSnapshot.empty(userId);
        }
    }
}
