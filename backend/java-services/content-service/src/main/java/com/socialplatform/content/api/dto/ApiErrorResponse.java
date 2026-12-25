package com.socialplatform.content.api.dto;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String code,
        String message,
        String requestId,
        Map<String, String> details
) {
}
