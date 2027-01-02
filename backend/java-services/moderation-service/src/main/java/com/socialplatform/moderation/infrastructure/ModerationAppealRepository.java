package com.socialplatform.moderation.infrastructure;

import com.socialplatform.moderation.domain.AppealStatus;
import com.socialplatform.moderation.domain.ModerationAppeal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ModerationAppealRepository extends JpaRepository<ModerationAppeal, UUID> {

    boolean existsByModerationActionId(UUID actionId);

    @EntityGraph(attributePaths = "moderationAction")
    Optional<ModerationAppeal> findWithActionById(UUID id);

    @EntityGraph(attributePaths = "moderationAction")
    Page<ModerationAppeal> findByAppellantIdOrderByCreatedAtDesc(UUID appellantId, Pageable pageable);

    @EntityGraph(attributePaths = "moderationAction")
    @Query("""
            SELECT a FROM ModerationAppeal a
             WHERE (:status IS NULL OR a.status = :status)
             ORDER BY a.createdAt ASC
            """)
    Page<ModerationAppeal> searchAppeals(
            @Param("status") AppealStatus status,
            Pageable pageable
    );
}
