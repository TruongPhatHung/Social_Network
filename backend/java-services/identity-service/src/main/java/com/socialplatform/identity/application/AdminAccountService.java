package com.socialplatform.identity.application;

import com.socialplatform.identity.api.dto.*;
import com.socialplatform.identity.domain.Account;
import com.socialplatform.identity.domain.AccountRole;
import com.socialplatform.identity.domain.AccountStatus;
import com.socialplatform.identity.infrastructure.AccountRepository;
import com.socialplatform.identity.infrastructure.MfaRecoveryCodeRepository;
import com.socialplatform.identity.infrastructure.RedisAuthStateStore;
import com.socialplatform.identity.infrastructure.RefreshTokenSessionRepository;
import com.socialplatform.identity.security.IdentityPrincipal;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AdminAccountService {

    public static final int MODERATOR_MAX_SUSPEND_HOURS = 168; // 7 ngay

    private final AccountRepository accountRepository;
    private final RefreshTokenSessionRepository sessionRepository;
    private final MfaRecoveryCodeRepository recoveryCodeRepository;
    private final RedisAuthStateStore redisAuthStateStore;
    private final AuditLogService auditLogService;

    public AdminAccountService(
            AccountRepository accountRepository,
            RefreshTokenSessionRepository sessionRepository,
            MfaRecoveryCodeRepository recoveryCodeRepository,
            RedisAuthStateStore redisAuthStateStore,
            AuditLogService auditLogService) {
        this.accountRepository = accountRepository;
        this.sessionRepository = sessionRepository;
        this.recoveryCodeRepository = recoveryCodeRepository;
        this.redisAuthStateStore = redisAuthStateStore;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminAccountSummaryResponse> searchAccounts(
            String q,
            AccountRole role,
            AccountStatus status,
            int page,
            int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        Specification<Account> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("username")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern)
                ));
            }
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        var pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = accountRepository.findAll(spec, pageable).map(this::toSummary);
        return PageResponse.from(result);
    }

    @Transactional
    public AdminAccountDetailResponse getAccountDetail(UUID targetId) {
        Account account = findAccount(targetId);
        Instant now = Instant.now();
        if (account.isSuspensionExpired(now)) {
            account.unsuspend(now);
            accountRepository.save(account);
            redisAuthStateStore.clearSuspended(account.getId());
        }
        return toDetail(account, now);
    }

    @Transactional
    public AdminAccountDetailResponse suspendAccount(
            IdentityPrincipal actor,
            UUID targetId,
            SuspendAccountRequest request) {
        Account target = findAccount(targetId);
        ensureCanActOnTarget(actor, target);

        Integer durationHours = request.durationHours();
        if (actor.role() == AccountRole.MODERATOR) {
            if (durationHours == null || durationHours > MODERATOR_MAX_SUSPEND_HOURS) {
                throw new ApiException(
                        HttpStatus.FORBIDDEN,
                        "MODERATOR_SUSPENSION_LIMIT_EXCEEDED",
                        "Moderator chi duoc dinh chi toi da 7 ngay (168 gio); khoa dai han hoac vinh vien thuoc quyen Admin"
                );
            }
        }

        if (target.getRole() == AccountRole.SUPER_ADMIN) {
            ensureNotLastActiveSuperAdmin(target);
        }

        Instant now = Instant.now();
        Instant until = (durationHours != null) ? now.plus(durationHours, ChronoUnit.HOURS) : null;
        String reason = request.reason().trim();

        target.suspend(actor.accountId(), until, reason, now);
        accountRepository.save(target);

        sessionRepository.revokeAllActiveByAccountId(target.getId(), now);
        redisAuthStateStore.markSuspended(target.getId(), until);
        redisAuthStateStore.setMinTokenVersion(target.getId(), target.getTokenVersion());

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("durationHours", durationHours);
        meta.put("suspendedUntil", until != null ? until.toString() : "PERMANENT");
        auditLogService.record(actor, "ACCOUNT_SUSPENDED", "ACCOUNT", target.getId().toString(), reason, meta);

        return toDetail(target, now);
    }

    @Transactional
    public AdminAccountDetailResponse unsuspendAccount(
            IdentityPrincipal actor,
            UUID targetId,
            ReasonRequest request) {
        Account target = findAccount(targetId);
        ensureCanActOnTarget(actor, target);

        if (target.getStatus() != AccountStatus.SUSPENDED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ACCOUNT_NOT_SUSPENDED", "Tai khoan hien khong bi dinh chi");
        }
        // Moderator khong duoc go lenh khoa vinh vien do Admin ban hanh
        if (actor.role() == AccountRole.MODERATOR && target.getSuspendedUntil() == null) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "INSUFFICIENT_ROLE_FOR_PERMANENT_UNSUSPEND",
                    "Chi Admin hoac Super Admin moi duoc mo khoa tai khoan bi dinh chi vo thoi han"
            );
        }

        Instant now = Instant.now();
        String reason = request.reason().trim();
        target.unsuspend(now);
        accountRepository.save(target);
        redisAuthStateStore.clearSuspended(target.getId());

        auditLogService.record(actor, "ACCOUNT_UNSUSPENDED", "ACCOUNT", target.getId().toString(), reason, Map.of());
        return toDetail(target, now);
    }

    @Transactional
    public AdminAccountDetailResponse updateRole(
            IdentityPrincipal actor,
            UUID targetId,
            UpdateRoleRequest request) {
        Account target = findAccount(targetId);
        ensureCanActOnTarget(actor, target);

        AccountRole newRole = request.role();
        AccountRole oldRole = target.getRole();

        if (actor.role() == AccountRole.ADMIN && newRole.level() >= AccountRole.ADMIN.level()) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "ROLE_ESCALATION_FORBIDDEN",
                    "Admin chi duoc gan vai tro MEMBER hoac MODERATOR"
            );
        }
        if (oldRole == AccountRole.SUPER_ADMIN && newRole != AccountRole.SUPER_ADMIN) {
            ensureNotLastActiveSuperAdmin(target);
        }
        if (oldRole == newRole) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ROLE_UNCHANGED", "Tai khoan da co vai tro nay");
        }

        Instant now = Instant.now();
        String reason = request.reason().trim();
        target.setRole(newRole);
        long newVer = target.incrementTokenVersion();
        accountRepository.save(target);

        sessionRepository.revokeAllActiveByAccountId(target.getId(), now);
        redisAuthStateStore.setMinTokenVersion(target.getId(), newVer);

        auditLogService.record(
                actor,
                "ACCOUNT_ROLE_CHANGED",
                "ACCOUNT",
                target.getId().toString(),
                reason,
                Map.of("fromRole", oldRole.name(), "toRole", newRole.name())
        );

        return toDetail(target, now);
    }

    @Transactional
    public void revokeSessions(IdentityPrincipal actor, UUID targetId, ReasonRequest request) {
        Account target = findAccount(targetId);
        ensureCanActOnTarget(actor, target);

        Instant now = Instant.now();
        int revokedCount = sessionRepository.revokeAllActiveByAccountId(target.getId(), now);
        long newVer = target.incrementTokenVersion();
        accountRepository.save(target);
        redisAuthStateStore.setMinTokenVersion(target.getId(), newVer);

        auditLogService.record(
                actor,
                "ACCOUNT_SESSIONS_REVOKED",
                "ACCOUNT",
                target.getId().toString(),
                request.reason().trim(),
                Map.of("revokedSessions", revokedCount)
        );
    }

    @Transactional
    public AdminAccountDetailResponse resetMfa(IdentityPrincipal actor, UUID targetId, ReasonRequest request) {
        Account target = findAccount(targetId);
        ensureCanActOnTarget(actor, target);

        if (!target.isTotpEnabled() && target.getTotpSecretEncrypted() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MFA_NOT_ENABLED", "Tai khoan chua thiet lap 2FA");
        }

        Instant now = Instant.now();
        target.disableTotp(now);
        long newVer = target.incrementTokenVersion();
        accountRepository.save(target);

        recoveryCodeRepository.deleteAllByAccountId(target.getId());
        sessionRepository.revokeAllActiveByAccountId(target.getId(), now);
        redisAuthStateStore.setMinTokenVersion(target.getId(), newVer);

        auditLogService.record(
                actor,
                "ACCOUNT_MFA_RESET",
                "ACCOUNT",
                target.getId().toString(),
                request.reason().trim(),
                Map.of()
        );
        return toDetail(target, now);
    }

    private void ensureCanActOnTarget(IdentityPrincipal actor, Account target) {
        if (actor.accountId().equals(target.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "SELF_ACTION_FORBIDDEN",
                    "Khong the thuc hien thao tac quan tri len chinh tai khoan cua ban");
        }
        if (!actor.role().isHigherThan(target.getRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "INSUFFICIENT_ROLE_HIERARCHY",
                    "Ban khong co quyen tac dong len tai khoan co vai tro ngang hoac cao hon");
        }
    }

    private void ensureNotLastActiveSuperAdmin(Account target) {
        if (target.getStatus() == AccountStatus.ACTIVE) {
            long activeSuperAdmins = accountRepository.countByRoleAndStatus(AccountRole.SUPER_ADMIN, AccountStatus.ACTIVE);
            if (activeSuperAdmins <= 1) {
                throw new ApiException(HttpStatus.CONFLICT, "LAST_SUPER_ADMIN_PROTECTED",
                        "Khong the vo hieu hoa hoac ha quyen SUPER_ADMIN hoat dong cuoi cung");
            }
        }
    }

    private Account findAccount(UUID id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Khong tim thay tai khoan"));
    }

    private AdminAccountSummaryResponse toSummary(Account a) {
        return new AdminAccountSummaryResponse(
                a.getId(),
                a.getEmail(),
                a.getUsername(),
                a.getRole().name(),
                a.getStatus().name(),
                a.isTotpEnabled(),
                a.getSuspendedUntil(),
                a.getCreatedAt()
        );
    }

    private AdminAccountDetailResponse toDetail(Account a, Instant now) {
        long activeSessions = sessionRepository.countByAccountIdAndRevokedAtIsNullAndExpiresAtAfter(a.getId(), now);
        long remainingRecovery = recoveryCodeRepository.countByAccountIdAndUsedAtIsNull(a.getId());
        return new AdminAccountDetailResponse(
                a.getId(),
                a.getEmail(),
                a.getUsername(),
                a.getRole().name(),
                a.getStatus().name(),
                a.getTokenVersion(),
                a.isTotpEnabled(),
                a.getTotpEnabledAt(),
                activeSessions,
                remainingRecovery,
                a.getSuspendedAt(),
                a.getSuspendedUntil(),
                a.getSuspendedBy(),
                a.getSuspensionReason(),
                a.getCreatedAt(),
                a.getUpdatedAt()
        );
    }
}