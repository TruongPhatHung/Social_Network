package com.socialplatform.social.infrastructure;

import com.socialplatform.social.domain.UserBlock;
import com.socialplatform.social.domain.UserBlockId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface UserBlockRepository extends JpaRepository<UserBlock, UserBlockId> {

    List<UserBlock> findByIdBlockerIdOrderByCreatedAtDesc(UUID blockerId);

    List<UserBlock> findByIdBlockedId(UUID blockedId);

    @Modifying
    @Query("""
            DELETE FROM UserBlock b
             WHERE b.id.blockerId = :blockerId AND b.id.blockedId = :blockedId
            """)
    int deletePair(@Param("blockerId") UUID blockerId, @Param("blockedId") UUID blockedId);
}
