package com.socialplatform.identity.application;

import com.socialplatform.identity.domain.Account;
import com.socialplatform.identity.domain.AccountRole;
import com.socialplatform.identity.domain.AccountStatus;
import com.socialplatform.identity.infrastructure.AccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Component
public class SuperAdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SuperAdminBootstrapRunner.class);

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final boolean enabled;
    private final String email;
    private final String username;
    private final String password;

    public SuperAdminBootstrapRunner(
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder,
            AuditLogService auditLogService,
            @Value("${app.bootstrap.super-admin.enabled:false}") boolean enabled,
            @Value("${app.bootstrap.super-admin.email:}") String email,
            @Value("${app.bootstrap.super-admin.username:}") String username,
            @Value("${app.bootstrap.super-admin.password:}") String password) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
        this.enabled = enabled;
        this.email = email;
        this.username = username;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        if (accountRepository.existsByRole(AccountRole.SUPER_ADMIN)) {
            log.info("Da co tai khoan SUPER_ADMIN trong he thong, bo qua bootstrap.");
            return;
        }
        if (email == null || email.isBlank() || username == null || username.isBlank()
                || password == null || password.length() < 12) {
            throw new IllegalStateException(
                    "Bootstrap SUPER_ADMIN yeu cau email, username va password toi thieu 12 ky tu");
        }

        String normalizedEmail = email.trim().toLowerCase();
        String normalizedUsername = username.trim().toLowerCase();
        if (accountRepository.existsByEmailIgnoreCase(normalizedEmail)
                || accountRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new IllegalStateException("Email hoac username bootstrap SUPER_ADMIN da ton tai");
        }

        Account superAdmin = new Account(
                normalizedEmail,
                normalizedUsername,
                passwordEncoder.encode(password),
                AccountRole.SUPER_ADMIN,
                AccountStatus.ACTIVE
        );
        accountRepository.save(superAdmin);

        auditLogService.recordRaw(
                null, "SYSTEM", "SYSTEM",
                "BOOTSTRAP_SUPER_ADMIN", "ACCOUNT", superAdmin.getId().toString(),
                "Khoi tao tai khoan SUPER_ADMIN dau tien",
                Map.of("username", normalizedUsername)
        );
        log.warn("Da khoi tao SUPER_ADMIN '{}' (id={}). Hay tat BOOTSTRAP_SUPER_ADMIN_ENABLED sau lan chay nay.",
                normalizedUsername, superAdmin.getId());
    }
}