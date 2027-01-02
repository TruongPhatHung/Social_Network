package com.socialplatform.content.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "posts")
public class Post {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "author_id", nullable = false)
    private UUID authorId;

    @Column(name = "content", nullable = false, length = 5000)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 20)
    private PostVisibility visibility;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "post_media", joinColumns = @JoinColumn(name = "post_id"))
    @OrderColumn(name = "position")
    @Column(name = "media_url", nullable = false, length = 1000)
    private List<String> mediaUrls = new ArrayList<>();

    @Column(name = "like_count", nullable = false)
    private int likeCount;

    @Column(name = "comment_count", nullable = false)
    private int commentCount;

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

    protected Post() {
    }

    public Post(UUID authorId, String content, PostVisibility visibility) {
        this(authorId, content, visibility, List.of());
    }

    public Post(UUID authorId, String content, PostVisibility visibility, List<String> mediaUrls) {
        Instant now = Instant.now();
        this.id = UUID.randomUUID();
        this.authorId = authorId;
        this.content = content != null ? content : "";
        this.visibility = visibility != null ? visibility : PostVisibility.PUBLIC;
        this.mediaUrls = sanitizeMediaUrls(mediaUrls);
        this.likeCount = 0;
        this.commentCount = 0;
        this.moderationStatus = ModerationStatus.ACTIVE;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public UUID getAuthorId() { return authorId; }
    public String getContent() { return content; }
    public PostVisibility getVisibility() { return visibility; }
    public List<String> getMediaUrls() { return mediaUrls; }
    public int getLikeCount() { return likeCount; }
    public int getCommentCount() { return commentCount; }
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

    public void update(String newContent, PostVisibility newVisibility) {
        update(newContent, newVisibility, null);
    }

    public void update(String newContent, PostVisibility newVisibility, List<String> newMediaUrls) {
        if (newContent != null) {
            this.content = newContent;
        }
        if (newVisibility != null) {
            this.visibility = newVisibility;
        }
        if (newMediaUrls != null) {
            this.mediaUrls.clear();
            this.mediaUrls.addAll(sanitizeMediaUrls(newMediaUrls));
        }
        this.updatedAt = Instant.now();
    }

    public void softDelete() {
        Instant now = Instant.now();
        this.deletedAt = now;
        this.updatedAt = now;
    }

    public void incrementLikeCount() {
        this.likeCount += 1;
    }

    public void decrementLikeCount() {
        if (this.likeCount > 0) {
            this.likeCount -= 1;
        }
    }

    public void incrementCommentCount() {
        this.commentCount += 1;
    }

    public void decrementCommentCount() {
        if (this.commentCount > 0) {
            this.commentCount -= 1;
        }
    }

    private static List<String> sanitizeMediaUrls(List<String> urls) {
        List<String> cleaned = new ArrayList<>();
        if (urls == null) {
            return cleaned;
        }
        for (String url : urls) {
            if (url != null && !url.isBlank()) {
                cleaned.add(url.trim());
            }
        }
        return cleaned;
    }
}
