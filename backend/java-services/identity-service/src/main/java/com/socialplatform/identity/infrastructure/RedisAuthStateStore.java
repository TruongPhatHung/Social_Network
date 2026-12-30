package com.socialplatform.identity.infrastructure;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Component
public class RedisAuthStateStore {

    private static final String SUSPENDED_PREFIX = "auth:suspended:";
    private static final String MIN_VER_PREFIX = "auth:token_min_ver:";
    private static final String MFA_CHALLENGE_PREFIX = "auth:mfa_challenge:";

    private final StringRedisTemplate redisTemplate;
    private final long accessExpirationSeconds;
    private final long mfaChallengeTtlSeconds;

    public RedisAuthStateStore(
            StringRedisTemplate redisTemplate,
            @Value("${app.jwt.access-expiration-seconds}") long accessExpirationSeconds,
            @Value("${app.security.mfa-challenge-ttl-seconds:300}") long mfaChallengeTtlSeconds) {
        this.redisTemplate = redisTemplate;
        this.accessExpirationSeconds = accessExpirationSeconds;
        this.mfaChallengeTtlSeconds = mfaChallengeTtlSeconds;
    }

    public void markSuspended(UUID accountId, Instant suspendedUntil) {
        String key = SUSPENDED_PREFIX + accountId;
        if (suspendedUntil == null) {
            redisTemplate.opsForValue().set(key, "1");
            return;
        }
        Duration ttl = Duration.between(Instant.now(), suspendedUntil);
        if (ttl.isNegative() || ttl.isZero()) {
            redisTemplate.delete(key);
        } else {
            redisTemplate.opsForValue().set(key, "1", ttl);
        }
    }

    public void clearSuspended(UUID accountId) {
        redisTemplate.delete(SUSPENDED_PREFIX + accountId);
    }

    public void setMinTokenVersion(UUID accountId, long minVersion) {
        String key = MIN_VER_PREFIX + accountId;
        // Chi can giu trong Redis lau hon thoi han song cua access token cu
        Duration ttl = Duration.ofSeconds(accessExpirationSeconds + 60L);
        redisTemplate.opsForValue().set(key, String.valueOf(minVersion), ttl);
    }

    public void storeMfaChallenge(String challengeHash, UUID accountId) {
        String key = MFA_CHALLENGE_PREFIX + challengeHash;
        redisTemplate.opsForValue().set(key, accountId.toString(), Duration.ofSeconds(mfaChallengeTtlSeconds));
    }

    public Optional<UUID> consumeMfaChallenge(String challengeHash) {
        String key = MFA_CHALLENGE_PREFIX + challengeHash;
        String value = redisTemplate.opsForValue().getAndDelete(key);
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(UUID.fromString(value));
    }
}