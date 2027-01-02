package com.socialplatform.content.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "post_comments")
public class PostComment {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "post_id", nullable = false)
    private UUID postId;

    @Column(name = "author_id", nullable = false)
    private UUID authorId;

    @Column(name = "content", nullable = false, length = 2000)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "moderation_status", nullable = false, length = 20)
    private ModerationStatus moderationStatus = ModerationStatus.ACTIVE;

    @Column(name = "moderated_at")
    private Instant moderatedAt;

    @Column(name = "moderated_by")
    private UUID moderatedBy;

    @Column(name = "moderation_reason", columnDefinition = "text")
    private String moderationReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    protected PostComment() {
    }

    public PostComment(UUID postId, UUID authorId, String content) {
        Instant now = Instant.now();
        this.id = UUID.randomUUID();
        this.postId = postId;
        this.authorId = authorId;
        this.content = content;
        this.moderationStatus = ModerationStatus.ACTIVE;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public UUID getPostId() { return postId; }
    public UUID getAuthorId() { return authorId; }
    public String getContent() { return content; }
    public ModerationStatus getModerationStatus() { return moderationStatus; }
    public Instant getModeratedAt() { return moderatedAt; }
    public UUID getModeratedBy() { return moderatedBy; }
    public String getModerationReason() { return moderationReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getDeletedAt() { return deletedAt; }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public void applyModeration(ModerationStatus newStatus, UUID moderatorId, String reason) {
        Instant now = Instant.now();
        this.moderationStatus = newStatus != null ? newStatus : ModerationStatus.ACTIVE;
        this.moderatedAt = now;
        this.moderatedBy = moderatorId;
        this.moderationReason = reason;
        this.updatedAt = now;
    }

    public void softDelete() {
        Instant now = Instant.now();
        this.deletedAt = now;
        this.updatedAt = now;
    }
}
