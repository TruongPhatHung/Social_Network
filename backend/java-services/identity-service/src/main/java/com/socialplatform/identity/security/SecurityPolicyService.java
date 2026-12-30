package com.socialplatform.identity.security;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
public class SecurityPolicyService {

    private final String appEnv;
    private final boolean admin2faRequired;
    private final String jwtSecret;
    private final String totpEncryptionKey;

    public SecurityPolicyService(
            @Value("${app.env:local}") String appEnv,
            @Value("${app.security.admin-2fa-required:false}") boolean admin2faRequired,
            @Value("${app.jwt.secret}") String jwtSecret,
            @Value("${app.security.totp-encryption-key}") String totpEncryptionKey) {
        this.appEnv = appEnv;
        this.admin2faRequired = admin2faRequired;
        this.jwtSecret = jwtSecret;
        this.totpEncryptionKey = totpEncryptionKey;
    }

    @PostConstruct
    void validateStartupSecrets() {
        if (jwtSecret == null || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET phai co it nhat 32 byte");
        }
        if (totpEncryptionKey == null || totpEncryptionKey.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("TOTP_ENCRYPTION_KEY phai co it nhat 32 byte");
        }
        if (isNonLocal()) {
            if (jwtSecret.startsWith("change_me_") || totpEncryptionKey.startsWith("change_me_")) {
                throw new IllegalStateException("Khong duoc dung secret mac dinh 'change_me_' tren moi truong " + appEnv);
            }
        }
    }

    public boolean isNonLocal() {
        return "staging".equalsIgnoreCase(appEnv)
                || "prod".equalsIgnoreCase(appEnv)
                || "production".equalsIgnoreCase(appEnv);
    }

    public boolean isAdmin2faEnforced() {
        return isNonLocal() || admin2faRequired;
    }
}