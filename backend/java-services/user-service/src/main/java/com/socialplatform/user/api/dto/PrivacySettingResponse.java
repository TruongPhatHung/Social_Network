package com.socialplatform.user.api.dto;

import com.socialplatform.user.domain.ContactPolicy;
import com.socialplatform.user.domain.VisibilityLevel;
import java.time.Instant;

public record PrivacySettingResponse(
        VisibilityLevel profileVisibility,
        VisibilityLevel defaultPostVisibility,
        VisibilityLevel birthDateVisibility,
        ContactPolicy friendRequestPolicy,
        ContactPolicy messagePolicy,
        boolean showOnlineStatus,
        boolean searchableByUsername,
        Instant updatedAt
) {}
