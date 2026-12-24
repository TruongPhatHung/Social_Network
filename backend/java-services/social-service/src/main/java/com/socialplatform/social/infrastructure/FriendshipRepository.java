package com.socialplatform.social.infrastructure;

import com.socialplatform.social.domain.Friendship;
import com.socialplatform.social.domain.FriendshipId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface FriendshipRepository extends JpaRepository<Friendship, FriendshipId> {

    @Query("""
            SELECT f FROM Friendship f
             WHERE f.id.userLowId = :userId OR f.id.userHighId = :userId
             ORDER BY f.createdAt DESC
            """)
    List<Friendship> findAllByUserId(@Param("userId") UUID userId);

    @Query("""
            SELECT COUNT(f) FROM Friendship f
             WHERE f.id.userLowId = :userId OR f.id.userHighId = :userId
            """)
    long countByUserId(@Param("userId") UUID userId);

    @Modifying
    @Query("""
            DELETE FROM Friendship f
             WHERE f.id.userLowId = :lowId AND f.id.userHighId = :highId
            """)
    int deletePair(@Param("lowId") UUID lowId, @Param("highId") UUID highId);
}
