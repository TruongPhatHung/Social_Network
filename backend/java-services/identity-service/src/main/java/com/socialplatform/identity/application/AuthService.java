package com.socialplatform.identity.application;

import com.socialplatform.identity.api.dto.*;
import com.socialplatform.identity.domain.Account;
import com.socialplatform.identity.domain.AccountRole;
import com.socialplatform.identity.domain.AccountStatus;
import com.socialplatform.identity.domain.RefreshTokenSession;
import com.socialplatform.identity.infrastructure.AccountRepository;
import com.socialplatform.identity.infrastructure.RefreshTokenSessionRepository;
import com.socialplatform.identity.security.JwtService;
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
import java.util.UUID;

@Service
public class AuthService {

    private final AccountRepository accountRepository;
    private final RefreshTokenSessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final long refreshExpirationSeconds;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            AccountRepository accountRepository,
            RefreshTokenSessionRepository sessionRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            @Value("${app.jwt.refresh-expiration-seconds}") long refreshExpirationSeconds) {
        this.accountRepository = accountRepository;
        this.sessionRepository = sessionRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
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
        return issueTokenPair(account, deviceInfo);
    }

    @Transactional
    public AuthResponse login(LoginRequest request, String deviceInfo) {
        String identifier = request.identifier().trim();
        Account account = accountRepository
                .findByEmailIgnoreCaseOrUsernameIgnoreCase(identifier, identifier)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Tai khoan hoac mat khau khong dung"));

        if (!passwordEncoder.matches(request.password(), account.getPasswordHash())) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Tai khoan hoac mat khau khong dung");
        }
        ensureActiveAccount(account);
        return issueTokenPair(account, deviceInfo);
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request, String deviceInfo) {
        Instant now = Instant.now();
        String tokenHash = sha256Hex(request.refreshToken());
        RefreshTokenSession session = sessionRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Refresh token khong hop le"));

        if (!session.isActive(now)) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_EXPIRED_OR_REVOKED", "Phien dang nhap da het han hoac bi thu hoi");
        }

        Account account = accountRepository.findById(session.getAccountId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED, "ACCOUNT_NOT_FOUND", "Tai khoan khong ton tai"));
        ensureActiveAccount(account);

        session.revoke(now);
        sessionRepository.save(session);
        return issueTokenPair(account, deviceInfo);
    }

    @Transactional
    public void logout(RefreshRequest request) {
        String tokenHash = sha256Hex(request.refreshToken());
        sessionRepository.findByTokenHash(tokenHash).ifPresent(session -> {
            if (session.getRevokedAt() == null) {
                session.revoke(Instant.now());
                sessionRepository.save(session);
            }
        });
    }

    @Transactional
    public void logoutAll(UUID accountId) {
        sessionRepository.revokeAllActiveByAccountId(accountId, Instant.now());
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
                account.getCreatedAt()
        );
    }

    private AuthResponse issueTokenPair(Account account, String deviceInfo) {
        String accessToken = jwtService.generateAccessToken(account);
        String rawRefreshToken = generateOpaqueToken();
        RefreshTokenSession session = new RefreshTokenSession(
                account.getId(),
                sha256Hex(rawRefreshToken),
                deviceInfo != null && deviceInfo.length() > 255 ? deviceInfo.substring(0, 255) : deviceInfo,
                Instant.now().plusSeconds(refreshExpirationSeconds)
        );
        sessionRepository.save(session);

        return new AuthResponse(
                accessToken,
                rawRefreshToken,
                "Bearer",
                jwtService.getAccessExpirationSeconds(),
                account.getId(),
                account.getUsername(),
                account.getRole().name()
        );
    }

    private void ensureActiveAccount(Account account) {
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
