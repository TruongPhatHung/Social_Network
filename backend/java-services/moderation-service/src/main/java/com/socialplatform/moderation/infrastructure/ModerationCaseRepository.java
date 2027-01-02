package com.socialplatform.moderation.infrastructure;

import com.socialplatform.moderation.domain.CasePriority;
import com.socialplatform.moderation.domain.CaseStatus;
import com.socialplatform.moderation.domain.ModerationCase;
import com.socialplatform.moderation.domain.ModerationTargetType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface ModerationCaseRepository extends JpaRepository<ModerationCase, UUID> {

    Optional<ModerationCase> findFirstByTargetTypeAndTargetIdAndStatusIn(
            ModerationTargetType targetType,
            UUID targetId,
            Collection<CaseStatus> statuses
    );

    @Query("""
            SELECT c FROM ModerationCase c
             WHERE (:status IS NULL OR c.status = :status)
               AND (:priority IS NULL OR c.priority = :priority)
               AND (:targetType IS NULL OR c.targetType = :targetType)
               AND (:assignedTo IS NULL OR c.assignedTo = :assignedTo)
             ORDER BY
               CASE c.priority
                 WHEN com.socialplatform.moderation.domain.CasePriority.CRITICAL THEN 4
                 WHEN com.socialplatform.moderation.domain.CasePriority.HIGH THEN 3
                 WHEN com.socialplatform.moderation.domain.CasePriority.MEDIUM THEN 2
                 ELSE 1
               END DESC,
               c.reportCount DESC,
               c.createdAt ASC
            """)
    Page<ModerationCase> searchQueue(
            @Param("status") CaseStatus status,
            @Param("priority") CasePriority priority,
            @Param("targetType") ModerationTargetType targetType,
            @Param("assignedTo") UUID assignedTo,
            Pageable pageable
    );
}
