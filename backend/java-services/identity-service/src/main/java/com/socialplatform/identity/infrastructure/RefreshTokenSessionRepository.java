package com.socialplatform.identity.infrastructure;

import com.socialplatform.identity.domain.RefreshTokenSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenSessionRepository extends JpaRepository<RefreshTokenSession, UUID> {
    Optional<RefreshTokenSession> findByTokenHash(String tokenHash);

    long countByAccountIdAndRevokedAtIsNullAndExpiresAtAfter(UUID accountId, Instant now);

    @Modifying
    @Query("update RefreshTokenSession s set s.revokedAt = :now where s.accountId = :accountId and s.revokedAt is null")
    int revokeAllActiveByAccountId(@Param("accountId") UUID accountId, @Param("now") Instant now);
}