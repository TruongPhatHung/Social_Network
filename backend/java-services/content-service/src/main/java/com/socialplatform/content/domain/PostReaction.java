package com.socialplatform.content.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "post_reactions")
public class PostReaction {

    @EmbeddedId
    private PostReactionId id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private ReactionType type;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PostReaction() {
    }

    public PostReaction(UUID postId, UUID userId, ReactionType type) {
        this.id = new PostReactionId(postId, userId);
        this.type = type != null ? type : ReactionType.LIKE;
        this.createdAt = Instant.now();
    }

    public PostReactionId getId() {
        return id;
    }

    public ReactionType getType() {
        return type;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
