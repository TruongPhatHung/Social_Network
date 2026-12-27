package com.socialplatform.media.api.dto;

import java.time.Instant;
import java.util.UUID;

public record MediaUploadResponse(
        UUID id,
        String fileName,
        String url,
        String contentType,
        long size,
        UUID uploadedBy,
        Instant uploadedAt
) {
}
