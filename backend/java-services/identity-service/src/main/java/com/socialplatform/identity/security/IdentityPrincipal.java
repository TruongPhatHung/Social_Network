package com.socialplatform.identity.security;

import com.socialplatform.identity.domain.AccountRole;

import java.util.UUID;

public record IdentityPrincipal(
        UUID accountId,
        String username,
        AccountRole role,
        boolean mfaVerified,
        long tokenVersion
) {
}