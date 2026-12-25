package com.socialplatform.content.infrastructure;

import com.socialplatform.content.domain.PostReaction;
import com.socialplatform.content.domain.PostReactionId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

public interface PostReactionRepository extends JpaRepository<PostReaction, PostReactionId> {

    @Query("""
            SELECT r.id.postId FROM PostReaction r
             WHERE r.id.userId = :userId
               AND r.id.postId IN :postIds
            """)
    Set<UUID> findLikedPostIds(
            @Param("userId") UUID userId,
            @Param("postIds") Collection<UUID> postIds);

    @Modifying
    @Query("""
            DELETE FROM PostReaction r
             WHERE r.id.postId = :postId AND r.id.userId = :userId
            """)
    int deletePair(@Param("postId") UUID postId, @Param("userId") UUID userId);
}
