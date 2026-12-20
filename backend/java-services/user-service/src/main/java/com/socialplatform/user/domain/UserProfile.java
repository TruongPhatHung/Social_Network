package com.socialplatform.user.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "user_profiles")
public class UserProfile {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;

    @Column(name = "bio", length = 500)
    private String bio;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "avatar_media_id")
    private UUID avatarMediaId;

    @Column(name = "cover_media_id")
    private UUID coverMediaId;

    @Column(name = "location", length = 120)
    private String location;

    @Column(name = "website", length = 255)
    private String website;

    @Column(name = "onboarding_completed", nullable = false)
    private boolean onboardingCompleted;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserProfile() {
    }

    public UserProfile(UUID userId, String username, String displayName) {
        Instant now = Instant.now();
        this.userId = userId;
        this.username = username;
        this.displayName = displayName;
        this.onboardingCompleted = false;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public String getBio() { return bio; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public UUID getAvatarMediaId() { return avatarMediaId; }
    public UUID getCoverMediaId() { return coverMediaId; }
    public String getLocation() { return location; }
    public String getWebsite() { return website; }
    public boolean isOnboardingCompleted() { return onboardingCompleted; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void updateDetails(
            String displayName,
            String bio,
            LocalDate dateOfBirth,
            UUID avatarMediaId,
            UUID coverMediaId,
            String location,
            String website,
            Boolean onboardingCompleted) {
        if (displayName != null && !displayName.isBlank()) {
            this.displayName = displayName.trim();
        }
        if (bio != null) {
            this.bio = bio.trim();
        }
        if (dateOfBirth != null) {
            this.dateOfBirth = dateOfBirth;
        }
        if (avatarMediaId != null) {
            this.avatarMediaId = avatarMediaId;
        }
        if (coverMediaId != null) {
            this.coverMediaId = coverMediaId;
        }
        if (location != null) {
            this.location = location.trim();
        }
        if (website != null) {
            this.website = website.trim();
        }
        if (onboardingCompleted != null) {
            this.onboardingCompleted = onboardingCompleted;
        }
        this.updatedAt = Instant.now();
    }
}
