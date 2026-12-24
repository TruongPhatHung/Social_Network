package com.socialplatform.social.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "friendships")
public class Friendship {

    @EmbeddedId
    private FriendshipId id;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Friendship() {
    }

    public Friendship(UUID userA, UUID userB) {
        this.id = FriendshipId.of(userA, userB);
        this.createdAt = Instant.now();
    }

    public FriendshipId getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
