package com.socialplatform.content.infrastructure;

import com.socialplatform.content.domain.PostComment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface PostCommentRepository extends JpaRepository<PostComment, UUID> {

    Optional<PostComment> findByIdAndPostIdAndDeletedAtIsNull(UUID id, UUID postId);

    Page<PostComment> findByPostIdAndDeletedAtIsNullAndAuthorIdNotInOrderByCreatedAtAsc(
            UUID postId,
            Collection<UUID> blockedIds,
            Pageable pageable);
}
