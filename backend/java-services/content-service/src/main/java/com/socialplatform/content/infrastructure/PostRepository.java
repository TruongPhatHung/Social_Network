package com.socialplatform.content.infrastructure;

import com.socialplatform.content.domain.Post;
import com.socialplatform.content.domain.PostVisibility;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, UUID> {

    Optional<Post> findByIdAndDeletedAtIsNull(UUID id);

    Page<Post> findByAuthorIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID authorId, Pageable pageable);

    Page<Post> findByAuthorIdAndDeletedAtIsNullAndVisibilityInOrderByCreatedAtDesc(
            UUID authorId,
            Collection<PostVisibility> visibilities,
            Pageable pageable);

    @Query("""
            SELECT p FROM Post p
             WHERE p.deletedAt IS NULL
               AND p.authorId NOT IN :blockedIds
               AND (
                    p.authorId = :viewerId
                 OR (p.authorId IN :friendIds AND p.visibility IN :friendVisibilities)
                 OR (p.authorId IN :followingIds AND p.visibility IN :followingVisibilities)
               )
             ORDER BY p.createdAt DESC
            """)
    Page<Post> findFollowingFeed(
            @Param("viewerId") UUID viewerId,
            @Param("friendIds") Collection<UUID> friendIds,
            @Param("followingIds") Collection<UUID> followingIds,
            @Param("blockedIds") Collection<UUID> blockedIds,
            @Param("friendVisibilities") Collection<PostVisibility> friendVisibilities,
            @Param("followingVisibilities") Collection<PostVisibility> followingVisibilities,
            Pageable pageable);

    @Query("""
            SELECT p FROM Post p
             WHERE p.deletedAt IS NULL
               AND p.visibility = :publicVisibility
               AND p.authorId NOT IN :blockedIds
             ORDER BY p.createdAt DESC
            """)
    Page<Post> findDiscoverFeed(
            @Param("publicVisibility") PostVisibility publicVisibility,
            @Param("blockedIds") Collection<UUID> blockedIds,
            Pageable pageable);
}
