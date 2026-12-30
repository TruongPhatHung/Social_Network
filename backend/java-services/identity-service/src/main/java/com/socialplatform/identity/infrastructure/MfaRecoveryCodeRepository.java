package com.socialplatform.identity.infrastructure;

import com.socialplatform.identity.domain.MfaRecoveryCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MfaRecoveryCodeRepository extends JpaRepository<MfaRecoveryCode, UUID> {
    Optional<MfaRecoveryCode> findByAccountIdAndCodeHashAndUsedAtIsNull(UUID accountId, String codeHash);
    long countByAccountIdAndUsedAtIsNull(UUID accountId);
    void deleteAllByAccountId(UUID accountId);
}