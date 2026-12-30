package com.socialplatform.identity.api.dto;

import java.util.List;

public record MfaRecoveryCodesResponse(
        List<String> recoveryCodes,
        String notice
) {
}