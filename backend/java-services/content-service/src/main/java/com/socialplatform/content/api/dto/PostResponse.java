package com.socialplatform.content.api.dto;

import com.socialplatform.content.domain.Post;
import com.socialplatform.content.domain.PostVisibility;

import java.time.Instant;
import java.util.UUID;

public record PostResponse(
        UUID id,
        UUID authorId,
        String content,
        PostVisibility visibility,
        int likeCount,
        int commentCount,
        boolean likedByMe,
        boolean editable,
        Instant createdAt,
        Instant updatedAt
) {
    public static PostResponse from(Post post, UUID viewerId, boolean likedByMe) {
        return new PostResponse(
                post.getId(),
                post.getAuthorId(),
                post.getContent(),
                post.getVisibility(),
                post.getLikeCount(),
                post.getCommentCount(),
                likedByMe,
                post.getAuthorId().equals(viewerId),
                post.getCreatedAt(),
                post.getUpdatedAt()
        );
    }
}
