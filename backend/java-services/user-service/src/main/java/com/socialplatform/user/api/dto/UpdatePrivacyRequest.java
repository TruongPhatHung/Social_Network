package com.socialplatform.user.api.dto;

import com.socialplatform.user.domain.ContactPolicy;
import com.socialplatform.user.domain.VisibilityLevel;

public record UpdatePrivacyRequest(
        VisibilityLevel profileVisibility,
        VisibilityLevel defaultPostVisibility,
        VisibilityLevel birthDateVisibility,
        ContactPolicy friendRequestPolicy,
        ContactPolicy messagePolicy,
        Boolean showOnlineStatus,
        Boolean searchableByUsername
) {}
