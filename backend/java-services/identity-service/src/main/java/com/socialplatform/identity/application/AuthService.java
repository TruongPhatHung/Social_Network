package com.socialplatform.identity.application;

import com.socialplatform.identity.api.dto.*;
import com.socialplatform.identity.domain.Account;
import com.socialplatform.identity.domain.AccountRole;
import com.socialplatform.identity.domain.AccountStatus;
import com.socialplatform.identity.domain.RefreshTokenSession;
import com.socialplatform.identity.infrastructure.AccountRepository;
import com.socialplatform.identity.infrastructure.RedisAuthStateStore;
import com.socialplatform.identity.infrastructure.RefreshTokenSessionRepository;
import com.socialplatform.identity.security.JwtService;
import com.socialplatform.identity.security.SecurityPolicyService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    // Dummy BCrypt hash de giam chenh lech thoi gian phan hoi khi username/email khong ton tai
    private static final String DUMMY_BCRYPT_HASH =
            "$2a$10$7EqJtq98hPqEX7fNZaFWoOHi6sP5cX6g5b0vK8aQ8sZ3xT5N6C1m.";

    private final AccountRepository accountRepository;
    private final RefreshTokenSessionRepository sessionRepository;
    private final RedisAuthStateStore redisAuthStateStore;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final MfaService mfaService;
    private final SecurityPolicyService securityPolicyService;
    private final AuditLogService auditLogService;
    private final long refreshExpirationSeconds;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            AccountRepository accountRepository,
            RefreshTokenSessionRepository sessionRepository,
            RedisAuthStateStore redisAuthStateStore,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            MfaService mfaService,
            SecurityPolicyService securityPolicyService,
            AuditLogService auditLogService,
            @Value("${app.jwt.refresh-expiration-seconds}") long refreshExpirationSeconds) {
        this.accountRepository = accountRepository;
        this.sessionRepository = sessionRepository;
        this.redisAuthStateStore = redisAuthStateStore;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.mfaService = mfaService;
        this.securityPolicyService = securityPolicyService;
        this.auditLogService = auditLogService;
        this.refreshExpirationSeconds = refreshExpirationSeconds;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request, String deviceInfo) {
        String normalizedEmail = request.email().trim().toLowerCase();
        String normalizedUsername = request.username().trim().toLowerCase();

        if (accountRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "Email da duoc su dung");
        }
        if (accountRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new ApiException(HttpStatus.CONFLICT, "USERNAME_ALREADY_EXISTS", "Username da ton tai");
        }

        String hash = passwordEncoder.encode(request.password());
        Account account = new Account(
                normalizedEmail,
                normalizedUsername,
                hash,
                AccountRole.MEMBER,
                AccountStatus.ACTIVE
        );
        accountRepository.save(account);
        return issueTokenPair(account, deviceInfo, false);
    }

    @Transactional
    public AuthResponse login(LoginRequest request, String deviceInfo) {
        String identifier = request.identifier().trim();
        var accountOpt = accountRepository.findByEmailIgnoreCaseOrUsernameIgnoreCase(identifier, identifier);
        if (accountOpt.isEmpty()) {
            passwordEncoder.matches(request.password(), DUMMY_BCRYPT_HASH);
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Tai khoan hoac mat khau khong dung");
        }

        Account account = accountOpt.get();
        if (!passwordEncoder.matches(request.password(), account.getPasswordHash())) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Tai khoan hoac mat khau khong dung");
        }
        ensureActiveAccount(account);

        if (account.isTotpEnabled()) {
            String rawChallenge = generateOpaqueToken();
            redisAuthStateStore.storeMfaChallenge(sha256Hex(rawChallenge), account.getId());
            return AuthResponse.mfaChallenge(
                    account.getId(),
                    account.getUsername(),
                    account.getRole().name(),
                    rawChallenge
            );
        }

        return issueTokenPair(account, deviceInfo, false);
    }

    @Transactional
    public AuthResponse verifyMfaLogin(MfaVerifyLoginRequest request, String deviceInfo) {
        String challengeHash = sha256Hex(request.challengeToken().trim());
        UUID accountId = redisAuthStateStore.consumeMfaChallenge(challengeHash)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED, "INVALID_MFA_CHALLENGE",
                        "Phien xac thuc 2FA khong hop le hoac da het han"));

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED, "ACCOUNT_NOT_FOUND", "Tai khoan khong ton tai"));
        ensureActiveAccount(account);

        if (!mfaService.verifyTotpOrRecoveryCode(account, request.code())) {
            auditLogService.recordRaw(
                    account.getId(), account.getUsername(), account.getRole().name(),
                    "MFA_LOGIN_FAILED", "ACCOUNT", account.getId().toString(), null, Map.of());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_MFA_CODE", "Ma xac thuc 2FA khong dung");
        }

        return issueTokenPair(account, deviceInfo, true);
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request, String deviceInfo) {
        Instant now = Instant.now();
        String tokenHash = sha256Hex(request.refreshToken());
        RefreshTokenSession session = sessionRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Refresh token khong hop le"));

        if (session.getRevokedAt() != null) {
            // Reuse detection: thu hoi toan bo phien cua tai khoan neu refresh token da bi dung lai
            Account compromised = accountRepository.findById(session.getAccountId()).orElse(null);
            sessionRepository.revokeAllActiveByAccountId(session.getAccountId(), now);
            if (compromised != null) {
                long newVer = compromised.incrementTokenVersion();
                accountRepository.save(compromised);
                redisAuthStateStore.setMinTokenVersion(compromised.getId(), newVer);
                auditLogService.recordRaw(
                        compromised.getId(), compromised.getUsername(), compromised.getRole().name(),
                        "REFRESH_TOKEN_REUSE_DETECTED", "ACCOUNT", compromised.getId().toString(),
                        "Revoked all sessions due to reused refresh token", Map.of());
            }
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_EXPIRED_OR_REVOKED",
                    "Phien dang nhap da bi thu hoi, vui long dang nhap lai");
        }

        if (!session.isActive(now)) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_EXPIRED_OR_REVOKED",
                    "Phien dang nhap da het han hoac bi thu hoi");
        }

        Account account = accountRepository.findById(session.getAccountId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED, "ACCOUNT_NOT_FOUND", "Tai khoan khong ton tai"));
        ensureActiveAccount(account);

        boolean sessionMfaVerified = session.isMfaVerified() && account.isTotpEnabled();
        if (account.isTotpEnabled() && !sessionMfaVerified) {
            session.revoke(now);
            sessionRepository.save(session);
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED, "MFA_REAUTH_REQUIRED",
                    "Tai khoan da bat 2FA, vui long dang nhap lai kem ma 2FA");
        }

        session.revoke(now);
        sessionRepository.save(session);
        return issueTokenPair(account, deviceInfo, sessionMfaVerified);
    }

    @Transactional
    public void logout(UUID currentAccountId, RefreshRequest request) {
        String tokenHash = sha256Hex(request.refreshToken());
        sessionRepository.findByTokenHash(tokenHash).ifPresent(session -> {
            if (session.getAccountId().equals(currentAccountId) && session.getRevokedAt() == null) {
                session.revoke(Instant.now());
                sessionRepository.save(session);
            }
        });
    }

    @Transactional
    public void logoutAll(UUID accountId) {
        Instant now = Instant.now();
        sessionRepository.revokeAllActiveByAccountId(accountId, now);
        accountRepository.findById(accountId).ifPresent(account -> {
            long newVer = account.incrementTokenVersion();
            accountRepository.save(account);
            redisAuthStateStore.setMinTokenVersion(accountId, newVer);
        });
    }

    @Transactional(readOnly = true)
    public AccountMeResponse getCurrentAccount(UUID accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Khong tim thay tai khoan"));
        return new AccountMeResponse(
                account.getId(),
                account.getEmail(),
                account.getUsername(),
                account.getRole().name(),
                account.getStatus().name(),
                account.isTotpEnabled(),
                account.getRole().isStaff() && securityPolicyService.isAdmin2faEnforced(),
                account.getSuspendedUntil(),
                account.getSuspensionReason(),
                account.getCreatedAt()
        );
    }

    private AuthResponse issueTokenPair(Account account, String deviceInfo, boolean mfaVerified) {
        String accessToken = jwtService.generateAccessToken(account, mfaVerified);
        String rawRefreshToken = generateOpaqueToken();
        RefreshTokenSession session = new RefreshTokenSession(
                account.getId(),
                sha256Hex(rawRefreshToken),
                deviceInfo != null && deviceInfo.length() > 255 ? deviceInfo.substring(0, 255) : deviceInfo,
                Instant.now().plusSeconds(refreshExpirationSeconds),
                mfaVerified
        );
        sessionRepository.save(session);

        return AuthResponse.authenticated(
                accessToken,
                rawRefreshToken,
                jwtService.getAccessExpirationSeconds(),
                account.getId(),
                account.getUsername(),
                account.getRole().name(),
                mfaVerified
        );
    }

    private void ensureActiveAccount(Account account) {
        Instant now = Instant.now();
        if (account.isSuspensionExpired(now)) {
            account.unsuspend(now);
            accountRepository.save(account);
            redisAuthStateStore.clearSuspended(account.getId());
            return;
        }
        if (account.getStatus() == AccountStatus.SUSPENDED) {
            String suffix = account.getSuspendedUntil() != null
                    ? " den " + account.getSuspendedUntil()
                    : " vo thoi han";
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "ACCOUNT_SUSPENDED",
                    "Tai khoan dang bi dinh chi" + suffix
            );
        }
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "ACCOUNT_NOT_ACTIVE",
                    "Tai khoan dang o trang thai: " + account.getStatus().name()
            );
        }
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Khong the hash token", e);
        }
    }
}