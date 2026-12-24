package com.socialplatform.social.infrastructure;

import com.socialplatform.social.domain.FriendRequest;
import com.socialplatform.social.domain.FriendRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FriendRequestRepository extends JpaRepository<FriendRequest, UUID> {

    List<FriendRequest> findByAddresseeIdAndStatusOrderByCreatedAtDesc(
            UUID addresseeId, FriendRequestStatus status);

    List<FriendRequest> findByRequesterIdAndStatusOrderByCreatedAtDesc(
            UUID requesterId, FriendRequestStatus status);

    Optional<FriendRequest> findByRequesterIdAndAddresseeIdAndStatus(
            UUID requesterId, UUID addresseeId, FriendRequestStatus status);

    @Modifying
    @Query("""
            UPDATE FriendRequest fr
               SET fr.status = :cancelledStatus,
                   fr.updatedAt = :now
             WHERE fr.status = :pendingStatus
               AND ((fr.requesterId = :userA AND fr.addresseeId = :userB)
                 OR (fr.requesterId = :userB AND fr.addresseeId = :userA))
            """)
    int cancelPendingBetween(
            @Param("userA") UUID userA,
            @Param("userB") UUID userB,
            @Param("pendingStatus") FriendRequestStatus pendingStatus,
            @Param("cancelledStatus") FriendRequestStatus cancelledStatus,
            @Param("now") Instant now);
}
