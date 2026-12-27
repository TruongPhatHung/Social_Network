package com.socialplatform.content.api.dto;

import com.socialplatform.content.domain.Post;
import com.socialplatform.content.domain.PostVisibility;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PostResponse(
        UUID id,
        UUID authorId,
        String content,
        PostVisibility visibility,
        List<String> mediaUrls,
        int likeCount,
        int commentCount,
        boolean likedByMe,
        boolean editable,
        Instant createdAt,
        Instant updatedAt
) {
    public static PostResponse from(Post post, UUID viewerId, boolean likedByMe) {
        List<String> urls = post.getMediaUrls() != null
                ? List.copyOf(post.getMediaUrls())
                : List.of();
        return new PostResponse(
                post.getId(),
                post.getAuthorId(),
                post.getContent(),
                post.getVisibility(),
                urls,
                post.getLikeCount(),
                post.getCommentCount(),
                likedByMe,
                post.getAuthorId().equals(viewerId),
                post.getCreatedAt(),
                post.getUpdatedAt()
        );
    }
}
