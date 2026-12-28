package com.socialplatform.user.infrastructure;

import com.socialplatform.user.domain.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserProfileRepository extends JpaRepository<UserProfile, UUID> {
    Optional<UserProfile> findByUsernameIgnoreCase(String username);

    @Query(value = """
            SELECT u.*
              FROM user_profiles u
              LEFT JOIN privacy_settings ps ON ps.user_id = u.user_id
             WHERE u.user_id NOT IN (:blockedIds)
               AND (ps.searchable_by_username IS NULL OR ps.searchable_by_username = TRUE OR u.user_id = :viewerId)
               AND (
                    u.username ILIKE :containsPattern ESCAPE '!'
                 OR u.display_name ILIKE :containsPattern ESCAPE '!'
               )
             ORDER BY
               CASE
                   WHEN LOWER(u.username) = LOWER(:query) THEN 0
                   WHEN LOWER(u.username) LIKE LOWER(:prefixPattern) ESCAPE '!' THEN 1
                   WHEN LOWER(u.display_name) LIKE LOWER(:prefixPattern) ESCAPE '!' THEN 2
                   ELSE 3
               END,
               GREATEST(similarity(u.username, :query), similarity(u.display_name, :query)) DESC,
               u.username ASC
             LIMIT :limit OFFSET :offset
            """, nativeQuery = true)
    List<UserProfile> searchProfiles(
            @Param("query") String query,
            @Param("prefixPattern") String prefixPattern,
            @Param("containsPattern") String containsPattern,
            @Param("viewerId") UUID viewerId,
            @Param("blockedIds") Collection<UUID> blockedIds,
            @Param("limit") int limit,
            @Param("offset") int offset);
}
