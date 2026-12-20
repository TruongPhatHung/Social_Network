package com.socialplatform.user.api.dto;

import com.socialplatform.user.domain.VisibilityLevel;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record UserProfileResponse(
        UUID userId,
        String username,
        String displayName,
        String bio,
        LocalDate dateOfBirth,
        UUID avatarMediaId,
        UUID coverMediaId,
        String location,
        String website,
        boolean onboardingCompleted,
        VisibilityLevel profileVisibility,
        boolean restrictedView,
        Instant createdAt,
        Instant updatedAt
) {}
