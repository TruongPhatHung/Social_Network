package com.socialplatform.content.infrastructure;

import com.socialplatform.content.domain.PostComment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface PostCommentRepository extends JpaRepository<PostComment, UUID> {

    @Query("""
            SELECT c FROM PostComment c
             WHERE c.id = :id
               AND c.postId = :postId
               AND c.deletedAt IS NULL
               AND c.moderationStatus = com.socialplatform.content.domain.ModerationStatus.ACTIVE
            """)
    Optional<PostComment> findByIdAndPostIdAndDeletedAtIsNull(
            @Param("id") UUID id,
            @Param("postId") UUID postId);

    @Query("""
            SELECT c FROM PostComment c
             WHERE c.postId = :postId
               AND c.deletedAt IS NULL
               AND c.moderationStatus = com.socialplatform.content.domain.ModerationStatus.ACTIVE
               AND c.authorId NOT IN :blockedIds
             ORDER BY c.createdAt ASC
            """)
    Page<PostComment> findByPostIdAndDeletedAtIsNullAndAuthorIdNotInOrderByCreatedAtAsc(
            @Param("postId") UUID postId,
            @Param("blockedIds") Collection<UUID> blockedIds,
            Pageable pageable);
}
