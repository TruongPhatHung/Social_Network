package com.socialplatform.social.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_blocks")
public class UserBlock {

    @EmbeddedId
    private UserBlockId id;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected UserBlock() {
    }

    public UserBlock(UUID blockerId, UUID blockedId) {
        this.id = new UserBlockId(blockerId, blockedId);
        this.createdAt = Instant.now();
    }

    public UserBlockId getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
