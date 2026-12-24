package com.socialplatform.social.infrastructure;

import com.socialplatform.social.domain.Follow;
import com.socialplatform.social.domain.FollowId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface FollowRepository extends JpaRepository<Follow, FollowId> {

    List<Follow> findByIdFollowingIdOrderByCreatedAtDesc(UUID followingId);

    List<Follow> findByIdFollowerIdOrderByCreatedAtDesc(UUID followerId);

    long countByIdFollowingId(UUID followingId);

    long countByIdFollowerId(UUID followerId);

    @Modifying
    @Query("""
            DELETE FROM Follow f
             WHERE f.id.followerId = :followerId AND f.id.followingId = :followingId
            """)
    int deletePair(@Param("followerId") UUID followerId, @Param("followingId") UUID followingId);

    @Modifying
    @Query("""
            DELETE FROM Follow f
             WHERE (f.id.followerId = :userA AND f.id.followingId = :userB)
                OR (f.id.followerId = :userB AND f.id.followingId = :userA)
            """)
    int deleteBothDirections(@Param("userA") UUID userA, @Param("userB") UUID userB);
}
