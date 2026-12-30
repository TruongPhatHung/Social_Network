package com.socialplatform.identity.infrastructure;

import com.socialplatform.identity.domain.Account;
import com.socialplatform.identity.domain.AccountRole;
import com.socialplatform.identity.domain.AccountStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<Account, UUID>, JpaSpecificationExecutor<Account> {
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByRole(AccountRole role);
    long countByRoleAndStatus(AccountRole role, AccountStatus status);
    Optional<Account> findByEmailIgnoreCaseOrUsernameIgnoreCase(String email, String username);
}