package com.socialplatform.content.infrastructure;

import com.socialplatform.content.domain.Post;
import com.socialplatform.content.domain.PostVisibility;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, UUID> {

    @Query("""
            SELECT p FROM Post p
             WHERE p.id = :id
               AND p.deletedAt IS NULL
               AND p.moderationStatus = com.socialplatform.content.domain.ModerationStatus.ACTIVE
            """)
    Optional<Post> findByIdAndDeletedAtIsNull(@Param("id") UUID id);

    @Query("""
            SELECT p FROM Post p
             WHERE p.authorId = :authorId
               AND p.deletedAt IS NULL
               AND p.moderationStatus = com.socialplatform.content.domain.ModerationStatus.ACTIVE
             ORDER BY p.createdAt DESC
            """)
    Page<Post> findByAuthorIdAndDeletedAtIsNullOrderByCreatedAtDesc(
            @Param("authorId") UUID authorId,
            Pageable pageable);

    @Query("""
            SELECT p FROM Post p
             WHERE p.authorId = :authorId
               AND p.deletedAt IS NULL
               AND p.moderationStatus = com.socialplatform.content.domain.ModerationStatus.ACTIVE
               AND p.visibility IN :visibilities
             ORDER BY p.createdAt DESC
            """)
    Page<Post> findByAuthorIdAndDeletedAtIsNullAndVisibilityInOrderByCreatedAtDesc(
            @Param("authorId") UUID authorId,
            @Param("visibilities") Collection<PostVisibility> visibilities,
            Pageable pageable);

    @Query("""
            SELECT p FROM Post p
             WHERE p.deletedAt IS NULL
               AND p.moderationStatus = com.socialplatform.content.domain.ModerationStatus.ACTIVE
               AND p.authorId NOT IN :blockedIds
               AND (
                    p.authorId = :viewerId
                 OR (p.authorId IN :friendIds AND p.visibility IN :friendVisibilities)
                 OR (p.authorId IN :followingIds AND p.visibility IN :followingVisibilities)
               )
             ORDER BY p.createdAt DESC, p.id DESC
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
               AND p.moderationStatus = com.socialplatform.content.domain.ModerationStatus.ACTIVE
               AND p.visibility = :publicVisibility
               AND p.authorId NOT IN :blockedIds
             ORDER BY p.createdAt DESC, p.id DESC
            """)
    Page<Post> findDiscoverFeed(
            @Param("publicVisibility") PostVisibility publicVisibility,
            @Param("blockedIds") Collection<UUID> blockedIds,
            Pageable pageable);

    // ---- Cursor Pagination Queries for Feed ----

    @Query("""
            SELECT p FROM Post p
             WHERE p.deletedAt IS NULL
               AND p.moderationStatus = com.socialplatform.content.domain.ModerationStatus.ACTIVE
               AND p.authorId NOT IN :blockedIds
               AND (
                    p.authorId = :viewerId
                 OR (p.authorId IN :friendIds AND p.visibility IN :friendVisibilities)
                 OR (p.authorId IN :followingIds AND p.visibility IN :followingVisibilities)
               )
             ORDER BY p.createdAt DESC, p.id DESC
            """)
    List<Post> findFollowingFeedFirstPage(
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
               AND p.moderationStatus = com.socialplatform.content.domain.ModerationStatus.ACTIVE
               AND p.authorId NOT IN :blockedIds
               AND (
                    p.authorId = :viewerId
                 OR (p.authorId IN :friendIds AND p.visibility IN :friendVisibilities)
                 OR (p.authorId IN :followingIds AND p.visibility IN :followingVisibilities)
               )
               AND (
                    p.createdAt < :cursorCreatedAt
                 OR (p.createdAt = :cursorCreatedAt AND p.id < :cursorId)
               )
             ORDER BY p.createdAt DESC, p.id DESC
            """)
    List<Post> findFollowingFeedAfterCursor(
            @Param("viewerId") UUID viewerId,
            @Param("friendIds") Collection<UUID> friendIds,
            @Param("followingIds") Collection<UUID> followingIds,
            @Param("blockedIds") Collection<UUID> blockedIds,
            @Param("friendVisibilities") Collection<PostVisibility> friendVisibilities,
            @Param("followingVisibilities") Collection<PostVisibility> followingVisibilities,
            @Param("cursorCreatedAt") Instant cursorCreatedAt,
            @Param("cursorId") UUID cursorId,
            Pageable pageable);

    @Query("""
            SELECT p FROM Post p
             WHERE p.deletedAt IS NULL
               AND p.moderationStatus = com.socialplatform.content.domain.ModerationStatus.ACTIVE
               AND p.visibility = :publicVisibility
               AND p.authorId NOT IN :blockedIds
             ORDER BY p.createdAt DESC, p.id DESC
            """)
    List<Post> findDiscoverFeedFirstPage(
            @Param("publicVisibility") PostVisibility publicVisibility,
            @Param("blockedIds") Collection<UUID> blockedIds,
            Pageable pageable);

    @Query("""
            SELECT p FROM Post p
             WHERE p.deletedAt IS NULL
               AND p.moderationStatus = com.socialplatform.content.domain.ModerationStatus.ACTIVE
               AND p.visibility = :publicVisibility
               AND p.authorId NOT IN :blockedIds
               AND (
                    p.createdAt < :cursorCreatedAt
                 OR (p.createdAt = :cursorCreatedAt AND p.id < :cursorId)
               )
             ORDER BY p.createdAt DESC, p.id DESC
            """)
    List<Post> findDiscoverFeedAfterCursor(
            @Param("publicVisibility") PostVisibility publicVisibility,
            @Param("blockedIds") Collection<UUID> blockedIds,
            @Param("cursorCreatedAt") Instant cursorCreatedAt,
            @Param("cursorId") UUID cursorId,
            Pageable pageable);

    // ---- Full-Text + Trigram Post Search with Visibility, Block & Moderation Filter ----

    @Query(value = """
            SELECT p.*
              FROM posts p
             WHERE p.deleted_at IS NULL
               AND p.moderation_status = 'ACTIVE'
               AND p.author_id NOT IN (:blockedIds)
               AND (
                    p.author_id = :viewerId
                 OR p.visibility = 'PUBLIC'
                 OR (p.author_id IN (:friendIds) AND p.visibility IN ('FRIENDS', 'FOLLOWERS'))
                 OR (p.author_id IN (:followingIds) AND p.visibility = 'FOLLOWERS')
               )
               AND (
                    to_tsvector('simple', p.content) @@ plainto_tsquery('simple', :query)
                 OR p.content ILIKE :containsPattern ESCAPE '!'
               )
             ORDER BY p.created_at DESC, p.id DESC
             LIMIT :limit
            """, nativeQuery = true)
    List<Post> searchAllVisiblePostsFirstPage(
            @Param("query") String query,
            @Param("containsPattern") String containsPattern,
            @Param("viewerId") UUID viewerId,
            @Param("friendIds") Collection<UUID> friendIds,
            @Param("followingIds") Collection<UUID> followingIds,
            @Param("blockedIds") Collection<UUID> blockedIds,
            @Param("limit") int limit);

    @Query(value = """
            SELECT p.*
              FROM posts p
             WHERE p.deleted_at IS NULL
               AND p.moderation_status = 'ACTIVE'
               AND p.author_id NOT IN (:blockedIds)
               AND (
                    p.author_id = :viewerId
                 OR p.visibility = 'PUBLIC'
                 OR (p.author_id IN (:friendIds) AND p.visibility IN ('FRIENDS', 'FOLLOWERS'))
                 OR (p.author_id IN (:followingIds) AND p.visibility = 'FOLLOWERS')
               )
               AND (
                    to_tsvector('simple', p.content) @@ plainto_tsquery('simple', :query)
                 OR p.content ILIKE :containsPattern ESCAPE '!'
               )
               AND (
                    p.created_at < :cursorCreatedAt
                 OR (p.created_at = :cursorCreatedAt AND p.id < :cursorId)
               )
             ORDER BY p.created_at DESC, p.id DESC
             LIMIT :limit
            """, nativeQuery = true)
    List<Post> searchAllVisiblePostsAfterCursor(
            @Param("query") String query,
            @Param("containsPattern") String containsPattern,
            @Param("viewerId") UUID viewerId,
            @Param("friendIds") Collection<UUID> friendIds,
            @Param("followingIds") Collection<UUID> followingIds,
            @Param("blockedIds") Collection<UUID> blockedIds,
            @Param("cursorCreatedAt") Instant cursorCreatedAt,
            @Param("cursorId") UUID cursorId,
            @Param("limit") int limit);

    @Query(value = """
            SELECT p.*
              FROM posts p
             WHERE p.deleted_at IS NULL
               AND p.moderation_status = 'ACTIVE'
               AND p.author_id NOT IN (:blockedIds)
               AND (
                    p.author_id = :viewerId
                 OR (p.author_id IN (:friendIds) AND p.visibility IN ('PUBLIC', 'FRIENDS', 'FOLLOWERS'))
                 OR (p.author_id IN (:followingIds) AND p.visibility IN ('PUBLIC', 'FOLLOWERS'))
               )
               AND (
                    to_tsvector('simple', p.content) @@ plainto_tsquery('simple', :query)
                 OR p.content ILIKE :containsPattern ESCAPE '!'
               )
             ORDER BY p.created_at DESC, p.id DESC
             LIMIT :limit
            """, nativeQuery = true)
    List<Post> searchFollowingVisiblePostsFirstPage(
            @Param("query") String query,
            @Param("containsPattern") String containsPattern,
            @Param("viewerId") UUID viewerId,
            @Param("friendIds") Collection<UUID> friendIds,
            @Param("followingIds") Collection<UUID> followingIds,
            @Param("blockedIds") Collection<UUID> blockedIds,
            @Param("limit") int limit);

    @Query(value = """
            SELECT p.*
              FROM posts p
             WHERE p.deleted_at IS NULL
               AND p.moderation_status = 'ACTIVE'
               AND p.author_id NOT IN (:blockedIds)
               AND (
                    p.author_id = :viewerId
                 OR (p.author_id IN (:friendIds) AND p.visibility IN ('PUBLIC', 'FRIENDS', 'FOLLOWERS'))
                 OR (p.author_id IN (:followingIds) AND p.visibility IN ('PUBLIC', 'FOLLOWERS'))
               )
               AND (
                    to_tsvector('simple', p.content) @@ plainto_tsquery('simple', :query)
                 OR p.content ILIKE :containsPattern ESCAPE '!'
               )
               AND (
                    p.created_at < :cursorCreatedAt
                 OR (p.created_at = :cursorCreatedAt AND p.id < :cursorId)
               )
             ORDER BY p.created_at DESC, p.id DESC
             LIMIT :limit
            """, nativeQuery = true)
    List<Post> searchFollowingVisiblePostsAfterCursor(
            @Param("query") String query,
            @Param("containsPattern") String containsPattern,
            @Param("viewerId") UUID viewerId,
            @Param("friendIds") Collection<UUID> friendIds,
            @Param("followingIds") Collection<UUID> followingIds,
            @Param("blockedIds") Collection<UUID> blockedIds,
            @Param("cursorCreatedAt") Instant cursorCreatedAt,
            @Param("cursorId") UUID cursorId,
            @Param("limit") int limit);
}
