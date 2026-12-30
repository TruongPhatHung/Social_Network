package com.socialplatform.social.api;

import com.socialplatform.social.api.dto.RelationshipStatusResponse;
import com.socialplatform.social.api.dto.SocialGraphSnapshotResponse;
import com.socialplatform.social.application.ApiException;
import com.socialplatform.social.application.SocialGraphService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

@RestController
@RequestMapping("/internal/v1/social")
public class InternalSocialController {

    private final SocialGraphService socialGraphService;
    private final String internalApiKey;

    public InternalSocialController(
            SocialGraphService socialGraphService,
            @Value("${app.internal.api-key}") String internalApiKey) {
        this.socialGraphService = socialGraphService;
        this.internalApiKey = internalApiKey;
    }

    @GetMapping("/relationships")
    public RelationshipStatusResponse getRelationshipInternal(
            @RequestHeader(name = "X-Internal-Key", required = false) String apiKey,
            @RequestParam UUID viewerId,
            @RequestParam UUID targetId) {
        verifyInternalKey(apiKey);
        return socialGraphService.getRelationship(viewerId, targetId);
    }

    @GetMapping("/graph/{userId}")
    public SocialGraphSnapshotResponse getGraphSnapshotInternal(
            @RequestHeader(name = "X-Internal-Key", required = false) String apiKey,
            @PathVariable UUID userId) {
        verifyInternalKey(apiKey);
        return socialGraphService.getGraphSnapshot(userId);
    }

    private void verifyInternalKey(String apiKey) {
        if (internalApiKey == null || internalApiKey.isBlank() || apiKey == null || apiKey.isBlank()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "INVALID_INTERNAL_KEY",
                    "Không có quyền truy cập internal endpoint.");
        }
        boolean matched = MessageDigest.isEqual(
                internalApiKey.getBytes(StandardCharsets.UTF_8),
                apiKey.getBytes(StandardCharsets.UTF_8)
        );
        if (!matched) {
            throw new ApiException(HttpStatus.FORBIDDEN, "INVALID_INTERNAL_KEY",
                    "Không có quyền truy cập internal endpoint.");
        }
    }
}