package com.socialplatform.identity.infrastructure;

import com.socialplatform.identity.domain.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<Account, UUID> {
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByUsernameIgnoreCase(String username);
    Optional<Account> findByEmailIgnoreCaseOrUsernameIgnoreCase(String email, String username);
}
