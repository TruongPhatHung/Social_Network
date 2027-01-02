package com.socialplatform.content.api;

import com.socialplatform.content.application.ApiException;
import com.socialplatform.content.domain.ModerationStatus;
import com.socialplatform.content.domain.Post;
import com.socialplatform.content.domain.PostComment;
import com.socialplatform.content.infrastructure.PostCommentRepository;
import com.socialplatform.content.infrastructure.PostRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/internal/v1/content")
public class InternalContentModerationController {

    private final PostRepository postRepository;
    private final PostCommentRepository commentRepository;
    private final String internalApiKey;

    public InternalContentModerationController(
            PostRepository postRepository,
            PostCommentRepository commentRepository,
            @Value("${app.internal.api-key:change_me_internal_service_key}") String internalApiKey) {
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.internalApiKey = internalApiKey;
    }

    public record UpdateModerationStatusRequest(
            @NotNull ModerationStatus status,
            @NotNull UUID moderatorId,
            String reason
    ) {}

    public record ContentModerationUpdateResponse(
            String targetType,
            UUID targetId,
            UUID ownerId,
            ModerationStatus previousStatus,
            ModerationStatus currentStatus,
            Instant moderatedAt
    ) {}

    @GetMapping("/{targetType}/{targetId}/snapshot")
    @Transactional(readOnly = true)
    public Map<String, Object> getSnapshot(
            @RequestHeader(value = "X-Internal-Key", required = false) String providedKey,
            @PathVariable String targetType,
            @PathVariable UUID targetId) {
        verifyInternalKey(providedKey);
        String type = targetType.trim().toUpperCase();

        if ("POST".equals(type)) {
            Post post = postRepository.findById(targetId)
                    .filter(p -> !p.isDeleted())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "POST_NOT_FOUND",
                            "Khong tim thay bai viet"));
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("targetType", "POST");
            body.put("targetId", post.getId());
            body.put("ownerId", post.getAuthorId());
            body.put("content", post.getContent());
            body.put("visibility", post.getVisibility().name());
            body.put("mediaUrls", List.copyOf(post.getMediaUrls()));
            body.put("moderationStatus", post.getModerationStatus().name());
            body.put("createdAt", post.getCreatedAt());
            body.put("capturedAt", Instant.now());
            return body;
        }

        if ("COMMENT".equals(type)) {
            PostComment comment = commentRepository.findById(targetId)
                    .filter(c -> !c.isDeleted())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COMMENT_NOT_FOUND",
                            "Khong tim thay binh luan"));
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("targetType", "COMMENT");
            body.put("targetId", comment.getId());
            body.put("postId", comment.getPostId());
            body.put("ownerId", comment.getAuthorId());
            body.put("content", comment.getContent());
            body.put("moderationStatus", comment.getModerationStatus().name());
            body.put("createdAt", comment.getCreatedAt());
            body.put("capturedAt", Instant.now());
            return body;
        }

        throw new ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_TARGET_TYPE",
                "Chi ho tro targetType POST hoac COMMENT");
    }

    @PatchMapping("/{targetType}/{targetId}/moderation-status")
    @Transactional
    public ResponseEntity<ContentModerationUpdateResponse> updateModerationStatus(
            @RequestHeader(value = "X-Internal-Key", required = false) String providedKey,
            @PathVariable String targetType,
            @PathVariable UUID targetId,
            @Valid @RequestBody UpdateModerationStatusRequest request) {
        verifyInternalKey(providedKey);
        String type = targetType.trim().toUpperCase();

        if ("POST".equals(type)) {
            Post post = postRepository.findById(targetId)
                    .filter(p -> !p.isDeleted())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "POST_NOT_FOUND",
                            "Khong tim thay bai viet"));
            ModerationStatus previous = post.getModerationStatus();
            post.applyModeration(request.status(), request.moderatorId(), request.reason());
            postRepository.save(post);
            return ResponseEntity.ok(new ContentModerationUpdateResponse(
                    "POST", post.getId(), post.getAuthorId(), previous, post.getModerationStatus(), post.getModeratedAt()));
        }

        if ("COMMENT".equals(type)) {
            PostComment comment = commentRepository.findById(targetId)
                    .filter(c -> !c.isDeleted())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COMMENT_NOT_FOUND",
                            "Khong tim thay binh luan"));
            ModerationStatus previous = comment.getModerationStatus();
            comment.applyModeration(request.status(), request.moderatorId(), request.reason());
            commentRepository.save(comment);
            return ResponseEntity.ok(new ContentModerationUpdateResponse(
                    "COMMENT", comment.getId(), comment.getAuthorId(), previous, comment.getModerationStatus(), comment.getModeratedAt()));
        }

        throw new ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_TARGET_TYPE",
                "Chi ho tro targetType POST hoac COMMENT");
    }

    private void verifyInternalKey(String providedKey) {
        if (providedKey == null || !MessageDigest.isEqual(
                internalApiKey.getBytes(StandardCharsets.UTF_8),
                providedKey.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "INVALID_INTERNAL_KEY",
                    "Internal API key khong hop le");
        }
    }
}