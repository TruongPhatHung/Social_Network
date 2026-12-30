package com.socialplatform.identity.application;

import com.socialplatform.identity.api.dto.MfaRecoveryCodesResponse;
import com.socialplatform.identity.api.dto.MfaSetupResponse;
import com.socialplatform.identity.domain.Account;
import com.socialplatform.identity.domain.MfaRecoveryCode;
import com.socialplatform.identity.infrastructure.AccountRepository;
import com.socialplatform.identity.infrastructure.MfaRecoveryCodeRepository;
import com.socialplatform.identity.infrastructure.RedisAuthStateStore;
import com.socialplatform.identity.infrastructure.RefreshTokenSessionRepository;
import com.socialplatform.identity.security.IdentityPrincipal;
import com.socialplatform.identity.security.TotpCryptoService;
import com.socialplatform.identity.security.TotpService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

@Service
public class MfaService {

    private static final String RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int RECOVERY_CODE_COUNT = 8;

    private final AccountRepository accountRepository;
    private final MfaRecoveryCodeRepository recoveryCodeRepository;
    private final RefreshTokenSessionRepository sessionRepository;
    private final RedisAuthStateStore redisAuthStateStore;
    private final TotpService totpService;
    private final TotpCryptoService totpCryptoService;
    private final AuditLogService auditLogService;
    private final SecureRandom secureRandom = new SecureRandom();

    public MfaService(
            AccountRepository accountRepository,
            MfaRecoveryCodeRepository recoveryCodeRepository,
            RefreshTokenSessionRepository sessionRepository,
            RedisAuthStateStore redisAuthStateStore,
            TotpService totpService,
            TotpCryptoService totpCryptoService,
            AuditLogService auditLogService) {
        this.accountRepository = accountRepository;
        this.recoveryCodeRepository = recoveryCodeRepository;
        this.sessionRepository = sessionRepository;
        this.redisAuthStateStore = redisAuthStateStore;
        this.totpService = totpService;
        this.totpCryptoService = totpCryptoService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public MfaSetupResponse initSetup(IdentityPrincipal principal) {
        Account account = findAccount(principal.accountId());
        if (account.isTotpEnabled()) {
            throw new ApiException(HttpStatus.CONFLICT, "MFA_ALREADY_ENABLED",
                    "2FA da duoc bat truoc do. Hay tat 2FA truoc khi thiet lap lai");
        }

        String secret = totpService.generateBase32Secret();
        account.stageTotpSecret(totpCryptoService.encrypt(secret));
        accountRepository.save(account);

        return new MfaSetupResponse(secret, totpService.buildOtpAuthUri(account.getUsername(), secret));
    }

    @Transactional
    public MfaRecoveryCodesResponse confirmEnable(IdentityPrincipal principal, String code) {
        Account account = findAccount(principal.accountId());
        if (account.isTotpEnabled()) {
            throw new ApiException(HttpStatus.CONFLICT, "MFA_ALREADY_ENABLED", "2FA da duoc bat truoc do");
        }
        if (account.getTotpSecretEncrypted() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MFA_NOT_INITIALIZED",
                    "Vui long goi /api/v1/auth/mfa/setup truoc khi xac nhan");
        }

        String plainSecret = totpCryptoService.decrypt(account.getTotpSecretEncrypted());
        OptionalLong matchedStep = totpService.verifyCode(plainSecret, code, account.getTotpLastUsedStep());
        if (matchedStep.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_MFA_CODE", "Ma TOTP khong dung hoac da het han");
        }

        Instant now = Instant.now();
        account.enableTotp(matchedStep.getAsLong(), now);
        accountRepository.save(account);

        List<String> recoveryCodes = replaceRecoveryCodes(account.getId());
        auditLogService.record(principal, "MFA_ENABLED", "ACCOUNT", account.getId().toString(), null, Map.of());

        return new MfaRecoveryCodesResponse(
                recoveryCodes,
                "Hay luu cac ma khoi phuc nay o noi an toan. Moi ma chi dung duoc 1 lan va se khong hien lai."
        );
    }

    @Transactional
    public void disable(IdentityPrincipal principal, String code) {
        Account account = findAccount(principal.accountId());
        if (!account.isTotpEnabled()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MFA_NOT_ENABLED", "Tai khoan chua bat 2FA");
        }
        if (!verifyTotpOrRecoveryCode(account, code)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_MFA_CODE", "Ma xac thuc khong dung");
        }

        Instant now = Instant.now();
        account.disableTotp(now);
        long newVer = account.incrementTokenVersion();
        accountRepository.save(account);

        recoveryCodeRepository.deleteAllByAccountId(account.getId());
        sessionRepository.revokeAllActiveByAccountId(account.getId(), now);
        redisAuthStateStore.setMinTokenVersion(account.getId(), newVer);

        auditLogService.record(principal, "MFA_DISABLED", "ACCOUNT", account.getId().toString(), null, Map.of());
    }

    @Transactional
    public MfaRecoveryCodesResponse regenerateRecoveryCodes(IdentityPrincipal principal, String code) {
        Account account = findAccount(principal.accountId());
        if (!account.isTotpEnabled()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MFA_NOT_ENABLED", "Tai khoan chua bat 2FA");
        }
        String plainSecret = totpCryptoService.decrypt(account.getTotpSecretEncrypted());
        OptionalLong matchedStep = totpService.verifyCode(plainSecret, code, account.getTotpLastUsedStep());
        if (matchedStep.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_MFA_CODE", "Vui long nhap ma TOTP 6 so hop le");
        }
        account.recordTotpUsedStep(matchedStep.getAsLong());
        accountRepository.save(account);

        List<String> codes = replaceRecoveryCodes(account.getId());
        auditLogService.record(principal, "MFA_RECOVERY_REGENERATED", "ACCOUNT", account.getId().toString(), null, Map.of());

        return new MfaRecoveryCodesResponse(
                codes,
                "Cac ma khoi phuc cu da bi vo hieu hoa. Hay luu bo ma moi o noi an toan."
        );
    }

    @Transactional
    public boolean verifyTotpOrRecoveryCode(Account account, String rawCode) {
        if (!account.isTotpEnabled() || account.getTotpSecretEncrypted() == null || rawCode == null) {
            return false;
        }
        String trimmed = rawCode.trim();
        if (trimmed.replaceAll("\\s+", "").matches("\\d{6}")) {
            String plainSecret = totpCryptoService.decrypt(account.getTotpSecretEncrypted());
            OptionalLong matchedStep = totpService.verifyCode(plainSecret, trimmed, account.getTotpLastUsedStep());
            if (matchedStep.isPresent()) {
                account.recordTotpUsedStep(matchedStep.getAsLong());
                accountRepository.save(account);
                return true;
            }
            return false;
        }

        String normalizedRecovery = trimmed.replace("-", "").replace(" ", "").toUpperCase();
        String hash = sha256Hex(normalizedRecovery);
        var codeOpt = recoveryCodeRepository.findByAccountIdAndCodeHashAndUsedAtIsNull(account.getId(), hash);
        if (codeOpt.isPresent()) {
            MfaRecoveryCode recoveryCode = codeOpt.get();
            recoveryCode.markUsed(Instant.now());
            recoveryCodeRepository.save(recoveryCode);
            return true;
        }
        return false;
    }

    private List<String> replaceRecoveryCodes(java.util.UUID accountId) {
        recoveryCodeRepository.deleteAllByAccountId(accountId);
        List<String> rawCodes = new ArrayList<>(RECOVERY_CODE_COUNT);
        for (int i = 0; i < RECOVERY_CODE_COUNT; i++) {
            String raw = generateRecoveryCode();
            rawCodes.add(raw);
            String normalized = raw.replace("-", "");
            recoveryCodeRepository.save(new MfaRecoveryCode(accountId, sha256Hex(normalized)));
        }
        return rawCodes;
    }

    private String generateRecoveryCode() {
        StringBuilder sb = new StringBuilder(9);
        for (int i = 0; i < 8; i++) {
            if (i == 4) {
                sb.append('-');
            }
            sb.append(RECOVERY_ALPHABET.charAt(secureRandom.nextInt(RECOVERY_ALPHABET.length())));
        }
        return sb.toString();
    }

    private Account findAccount(java.util.UUID accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Khong tim thay tai khoan"));
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Khong the hash ma khoi phuc", ex);
        }
    }
}