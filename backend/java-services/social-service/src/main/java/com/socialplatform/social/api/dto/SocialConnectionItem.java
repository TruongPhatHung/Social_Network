package com.socialplatform.social.api.dto;

import java.time.Instant;
import java.util.UUID;

public record SocialConnectionItem(
        UUID userId,
        Instant since
) {
}
