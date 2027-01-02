package com.socialplatform.moderation.infrastructure;

import com.socialplatform.moderation.domain.ModerationAction;
import com.socialplatform.moderation.domain.ModerationActionType;
import com.socialplatform.moderation.domain.ModerationTargetType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ModerationActionRepository extends JpaRepository<ModerationAction, UUID> {

    List<ModerationAction> findByTargetTypeAndTargetIdOrderByCreatedAtDesc(
            ModerationTargetType targetType,
            UUID targetId
    );

    long countByTargetOwnerIdAndActionIn(
            UUID targetOwnerId,
            Collection<ModerationActionType> actions
    );

    Page<ModerationAction> findByTargetOwnerIdAndActionInOrderByCreatedAtDesc(
            UUID targetOwnerId,
            Collection<ModerationActionType> actions,
            Pageable pageable
    );
}
