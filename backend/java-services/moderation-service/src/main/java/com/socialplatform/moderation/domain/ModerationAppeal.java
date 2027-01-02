package com.socialplatform.moderation.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "moderation_appeals")
public class ModerationAppeal {

    @Id
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "action_id", nullable = false, unique = true)
    private ModerationAction moderationAction;

    @Column(name = "appellant_id", nullable = false)
    private UUID appellantId;

    @Column(name = "reason", nullable = false, length = 1000)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AppealStatus status;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "review_note", columnDefinition = "text")
    private String reviewNote;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public ModerationAppeal() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public ModerationAction getModerationAction() { return moderationAction; }
    public void setModerationAction(ModerationAction moderationAction) { this.moderationAction = moderationAction; }

    public UUID getAppellantId() { return appellantId; }
    public void setAppellantId(UUID appellantId) { this.appellantId = appellantId; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public AppealStatus getStatus() { return status; }
    public void setStatus(AppealStatus status) { this.status = status; }

    public UUID getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(UUID reviewedBy) { this.reviewedBy = reviewedBy; }

    public String getReviewNote() { return reviewNote; }
    public void setReviewNote(String reviewNote) { this.reviewNote = reviewNote; }

    public Instant getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(Instant reviewedAt) { this.reviewedAt = reviewedAt; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
