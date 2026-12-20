package com.socialplatform.user.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "privacy_settings")
public class PrivacySetting {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "profile_visibility", nullable = false, length = 30)
    private VisibilityLevel profileVisibility;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_post_visibility", nullable = false, length = 30)
    private VisibilityLevel defaultPostVisibility;

    @Enumerated(EnumType.STRING)
    @Column(name = "birth_date_visibility", nullable = false, length = 30)
    private VisibilityLevel birthDateVisibility;

    @Enumerated(EnumType.STRING)
    @Column(name = "friend_request_policy", nullable = false, length = 30)
    private ContactPolicy friendRequestPolicy;

    @Enumerated(EnumType.STRING)
    @Column(name = "message_policy", nullable = false, length = 30)
    private ContactPolicy messagePolicy;

    @Column(name = "show_online_status", nullable = false)
    private boolean showOnlineStatus;

    @Column(name = "searchable_by_username", nullable = false)
    private boolean searchableByUsername;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PrivacySetting() {
    }

    public static PrivacySetting createDefault(UUID userId) {
        PrivacySetting setting = new PrivacySetting();
        setting.userId = userId;
        setting.profileVisibility = VisibilityLevel.PUBLIC;
        setting.defaultPostVisibility = VisibilityLevel.PUBLIC;
        setting.birthDateVisibility = VisibilityLevel.FRIENDS;
        setting.friendRequestPolicy = ContactPolicy.EVERYONE;
        setting.messagePolicy = ContactPolicy.FRIENDS;
        setting.showOnlineStatus = true;
        setting.searchableByUsername = true;
        setting.updatedAt = Instant.now();
        return setting;
    }

    public UUID getUserId() { return userId; }
    public VisibilityLevel getProfileVisibility() { return profileVisibility; }
    public VisibilityLevel getDefaultPostVisibility() { return defaultPostVisibility; }
    public VisibilityLevel getBirthDateVisibility() { return birthDateVisibility; }
    public ContactPolicy getFriendRequestPolicy() { return friendRequestPolicy; }
    public ContactPolicy getMessagePolicy() { return messagePolicy; }
    public boolean isShowOnlineStatus() { return showOnlineStatus; }
    public boolean isSearchableByUsername() { return searchableByUsername; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(
            VisibilityLevel profileVisibility,
            VisibilityLevel defaultPostVisibility,
            VisibilityLevel birthDateVisibility,
            ContactPolicy friendRequestPolicy,
            ContactPolicy messagePolicy,
            Boolean showOnlineStatus,
            Boolean searchableByUsername) {
        if (profileVisibility != null) this.profileVisibility = profileVisibility;
        if (defaultPostVisibility != null) this.defaultPostVisibility = defaultPostVisibility;
        if (birthDateVisibility != null) this.birthDateVisibility = birthDateVisibility;
        if (friendRequestPolicy != null) this.friendRequestPolicy = friendRequestPolicy;
        if (messagePolicy != null) this.messagePolicy = messagePolicy;
        if (showOnlineStatus != null) this.showOnlineStatus = showOnlineStatus;
        if (searchableByUsername != null) this.searchableByUsername = searchableByUsername;
        this.updatedAt = Instant.now();
    }
}
