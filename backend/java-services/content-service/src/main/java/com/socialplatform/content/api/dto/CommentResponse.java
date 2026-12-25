package com.socialplatform.content.api.dto;

import com.socialplatform.content.domain.PostComment;

import java.time.Instant;
import java.util.UUID;

public record CommentResponse(
        UUID id,
        UUID postId,
        UUID authorId,
        String content,
        boolean deletable,
        Instant createdAt,
        Instant updatedAt
) {
    public static CommentResponse from(PostComment comment, UUID viewerId, UUID postAuthorId) {
        boolean canDelete = comment.getAuthorId().equals(viewerId) || postAuthorId.equals(viewerId);
        return new CommentResponse(
                comment.getId(),
                comment.getPostId(),
                comment.getAuthorId(),
                comment.getContent(),
                canDelete,
                comment.getCreatedAt(),
                comment.getUpdatedAt()
        );
    }
}
