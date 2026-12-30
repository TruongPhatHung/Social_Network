package com.socialplatform.identity.api.dto;

public record MfaSetupResponse(
        String secret,
        String otpauthUri
) {
}