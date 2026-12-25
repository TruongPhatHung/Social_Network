package com.socialplatform.social.application;

import com.socialplatform.social.api.dto.FriendRequestResponse;
import com.socialplatform.social.api.dto.RelationshipStatusResponse;
import com.socialplatform.social.api.dto.SocialConnectionItem;
import com.socialplatform.social.api.dto.SocialGraphSnapshotResponse;
import com.socialplatform.social.api.dto.SocialStatsResponse;
import com.socialplatform.social.domain.Follow;
import com.socialplatform.social.domain.FollowId;
import com.socialplatform.social.domain.FriendRequest;
import com.socialplatform.social.domain.FriendRequestStatus;
import com.socialplatform.social.domain.Friendship;
import com.socialplatform.social.domain.FriendshipId;
import com.socialplatform.social.domain.UserBlock;
import com.socialplatform.social.domain.UserBlockId;
import com.socialplatform.social.infrastructure.FollowRepository;
import com.socialplatform.social.infrastructure.FriendRequestRepository;
import com.socialplatform.social.infrastructure.FriendshipRepository;
import com.socialplatform.social.infrastructure.UserBlockRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class SocialGraphService {

    private final FriendRequestRepository friendRequestRepository;
    private final FriendshipRepository friendshipRepository;
    private final FollowRepository followRepository;
    private final UserBlockRepository userBlockRepository;

    public SocialGraphService(
            FriendRequestRepository friendRequestRepository,
            FriendshipRepository friendshipRepository,
            FollowRepository followRepository,
            UserBlockRepository userBlockRepository) {
        this.friendRequestRepository = friendRequestRepository;
        this.friendshipRepository = friendshipRepository;
        this.followRepository = followRepository;
        this.userBlockRepository = userBlockRepository;
    }

    @Transactional
    public FriendRequestResponse sendFriendRequest(UUID me, UUID targetId) {
        assertNotSelf(me, targetId, "Không thể tự gửi lời mời kết bạn cho chính mình.");
        assertNotBlockedEitherWay(me, targetId);

        FriendshipId pairId = FriendshipId.of(me, targetId);
        if (friendshipRepository.existsById(pairId)) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_FRIENDS", "Hai bạn đã là bạn bè.");
        }

        Optional<FriendRequest> outgoing = friendRequestRepository
                .findByRequesterIdAndAddresseeIdAndStatus(me, targetId, FriendRequestStatus.PENDING);
        if (outgoing.isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "FRIEND_REQUEST_ALREADY_SENT",
                    "Bạn đã gửi lời mời kết bạn cho người này rồi.");
        }

        Optional<FriendRequest> incoming = friendRequestRepository
                .findByRequesterIdAndAddresseeIdAndStatus(targetId, me, FriendRequestStatus.PENDING);
        if (incoming.isPresent()) {
            FriendRequest existing = incoming.get();
            existing.markStatus(FriendRequestStatus.ACCEPTED);
            friendRequestRepository.save(existing);
            friendshipRepository.save(new Friendship(me, targetId));
            return FriendRequestResponse.from(existing);
        }

        FriendRequest created = friendRequestRepository.save(new FriendRequest(me, targetId));
        return FriendRequestResponse.from(created);
    }

    @Transactional
    public FriendRequestResponse acceptFriendRequest(UUID me, UUID requestId) {
        FriendRequest req = findRequestOrThrow(requestId);
        if (!req.getAddresseeId().equals(me)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN_ACTION",
                    "Bạn không có quyền chấp nhận lời mời này.");
        }
        if (req.getStatus() != FriendRequestStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "REQUEST_NOT_PENDING",
                    "Lời mời kết bạn này không còn ở trạng thái chờ.");
        }
        assertNotBlockedEitherWay(me, req.getRequesterId());

        req.markStatus(FriendRequestStatus.ACCEPTED);
        friendRequestRepository.save(req);

        FriendshipId pairId = FriendshipId.of(req.getRequesterId(), req.getAddresseeId());
        if (!friendshipRepository.existsById(pairId)) {
            friendshipRepository.save(new Friendship(req.getRequesterId(), req.getAddresseeId()));
        }
        return FriendRequestResponse.from(req);
    }

    @Transactional
    public FriendRequestResponse rejectFriendRequest(UUID me, UUID requestId) {
        FriendRequest req = findRequestOrThrow(requestId);
        if (!req.getAddresseeId().equals(me)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN_ACTION",
                    "Bạn không có quyền từ chối lời mời này.");
        }
        if (req.getStatus() != FriendRequestStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "REQUEST_NOT_PENDING",
                    "Lời mời kết bạn này không còn ở trạng thái chờ.");
        }

        req.markStatus(FriendRequestStatus.REJECTED);
        return FriendRequestResponse.from(friendRequestRepository.save(req));
    }

    @Transactional
    public void cancelFriendRequest(UUID me, UUID requestId) {
        FriendRequest req = findRequestOrThrow(requestId);
        if (!req.getRequesterId().equals(me)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN_ACTION",
                    "Bạn chỉ có thể hủy lời mời kết bạn do mình gửi.");
        }
        if (req.getStatus() != FriendRequestStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "REQUEST_NOT_PENDING",
                    "Lời mời kết bạn này không còn ở trạng thái chờ.");
        }

        req.markStatus(FriendRequestStatus.CANCELLED);
        friendRequestRepository.save(req);
    }

    @Transactional
    public void unfriend(UUID me, UUID targetId) {
        assertNotSelf(me, targetId, "Thao tác không hợp lệ với chính mình.");
        FriendshipId pairId = FriendshipId.of(me, targetId);
        friendshipRepository.deletePair(pairId.getUserLowId(), pairId.getUserHighId());
    }

    @Transactional(readOnly = true)
    public List<SocialConnectionItem> listFriends(UUID me) {
        return friendshipRepository.findAllByUserId(me).stream()
                .map(f -> new SocialConnectionItem(f.getId().otherOf(me), f.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FriendRequestResponse> listIncomingRequests(UUID me) {
        return friendRequestRepository
                .findByAddresseeIdAndStatusOrderByCreatedAtDesc(me, FriendRequestStatus.PENDING)
                .stream()
                .map(FriendRequestResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FriendRequestResponse> listOutgoingRequests(UUID me) {
        return friendRequestRepository
                .findByRequesterIdAndStatusOrderByCreatedAtDesc(me, FriendRequestStatus.PENDING)
                .stream()
                .map(FriendRequestResponse::from)
                .toList();
    }

    @Transactional
    public SocialConnectionItem follow(UUID me, UUID targetId) {
        assertNotSelf(me, targetId, "Không thể tự theo dõi chính mình.");
        assertNotBlockedEitherWay(me, targetId);

        FollowId followId = new FollowId(me, targetId);
        Follow entity = followRepository.findById(followId)
                .orElseGet(() -> followRepository.save(new Follow(me, targetId)));
        return new SocialConnectionItem(targetId, entity.getCreatedAt());
    }

    @Transactional
    public void unfollow(UUID me, UUID targetId) {
        assertNotSelf(me, targetId, "Thao tác không hợp lệ với chính mình.");
        followRepository.deletePair(me, targetId);
    }

    @Transactional(readOnly = true)
    public List<SocialConnectionItem> listFollowers(UUID userId) {
        return followRepository.findByIdFollowingIdOrderByCreatedAtDesc(userId).stream()
                .map(f -> new SocialConnectionItem(f.getId().getFollowerId(), f.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SocialConnectionItem> listFollowing(UUID userId) {
        return followRepository.findByIdFollowerIdOrderByCreatedAtDesc(userId).stream()
                .map(f -> new SocialConnectionItem(f.getId().getFollowingId(), f.getCreatedAt()))
                .toList();
    }

    @Transactional
    public SocialConnectionItem block(UUID me, UUID targetId) {
        assertNotSelf(me, targetId, "Không thể tự chặn chính mình.");

        FriendshipId pairId = FriendshipId.of(me, targetId);
        friendshipRepository.deletePair(pairId.getUserLowId(), pairId.getUserHighId());
        friendRequestRepository.cancelPendingBetween(
                me, targetId, FriendRequestStatus.PENDING, FriendRequestStatus.CANCELLED, Instant.now());
        followRepository.deleteBothDirections(me, targetId);

        UserBlockId blockId = new UserBlockId(me, targetId);
        UserBlock entity = userBlockRepository.findById(blockId)
                .orElseGet(() -> userBlockRepository.save(new UserBlock(me, targetId)));
        return new SocialConnectionItem(targetId, entity.getCreatedAt());
    }

    @Transactional
    public void unblock(UUID me, UUID targetId) {
        assertNotSelf(me, targetId, "Thao tác không hợp lệ với chính mình.");
        userBlockRepository.deletePair(me, targetId);
    }

    @Transactional(readOnly = true)
    public List<SocialConnectionItem> listBlockedUsers(UUID me) {
        return userBlockRepository.findByIdBlockerIdOrderByCreatedAtDesc(me).stream()
                .map(b -> new SocialConnectionItem(b.getId().getBlockedId(), b.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public RelationshipStatusResponse getRelationship(UUID viewerId, UUID targetId) {
        if (viewerId.equals(targetId)) {
            return new RelationshipStatusResponse(
                    viewerId, targetId, true, false, false, false, null, null, false, false);
        }

        boolean blockedByMe = userBlockRepository.existsById(new UserBlockId(viewerId, targetId));
        boolean blockedMe = userBlockRepository.existsById(new UserBlockId(targetId, viewerId));

        if (blockedByMe || blockedMe) {
            return new RelationshipStatusResponse(
                    viewerId, targetId, false, false, false, false, null, null, blockedByMe, blockedMe);
        }

        boolean friend = friendshipRepository.existsById(FriendshipId.of(viewerId, targetId));
        boolean following = followRepository.existsById(new FollowId(viewerId, targetId));
        boolean followedBy = followRepository.existsById(new FollowId(targetId, viewerId));

        UUID pendingIncomingId = friendRequestRepository
                .findByRequesterIdAndAddresseeIdAndStatus(targetId, viewerId, FriendRequestStatus.PENDING)
                .map(FriendRequest::getId)
                .orElse(null);

        UUID pendingOutgoingId = friendRequestRepository
                .findByRequesterIdAndAddresseeIdAndStatus(viewerId, targetId, FriendRequestStatus.PENDING)
                .map(FriendRequest::getId)
                .orElse(null);

        return new RelationshipStatusResponse(
                viewerId, targetId, false, friend, following, followedBy,
                pendingIncomingId, pendingOutgoingId, false, false);
    }

    @Transactional(readOnly = true)
    public SocialGraphSnapshotResponse getGraphSnapshot(UUID userId) {
        List<UUID> friendIds = friendshipRepository.findAllByUserId(userId).stream()
                .map(f -> f.getId().otherOf(userId))
                .toList();

        List<UUID> followingIds = followRepository.findByIdFollowerIdOrderByCreatedAtDesc(userId).stream()
                .map(f -> f.getId().getFollowingId())
                .toList();

        Set<UUID> blockedIds = new LinkedHashSet<>();
        userBlockRepository.findByIdBlockerIdOrderByCreatedAtDesc(userId)
                .forEach(b -> blockedIds.add(b.getId().getBlockedId()));
        userBlockRepository.findByIdBlockedId(userId)
                .forEach(b -> blockedIds.add(b.getId().getBlockerId()));

        return new SocialGraphSnapshotResponse(
                userId,
                friendIds,
                followingIds,
                List.copyOf(blockedIds)
        );
    }

    @Transactional(readOnly = true)
    public SocialStatsResponse getStats(UUID userId) {
        return new SocialStatsResponse(
                userId,
                friendshipRepository.countByUserId(userId),
                followRepository.countByIdFollowingId(userId),
                followRepository.countByIdFollowerId(userId)
        );
    }

    private FriendRequest findRequestOrThrow(UUID requestId) {
        return friendRequestRepository.findById(requestId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "FRIEND_REQUEST_NOT_FOUND", "Không tìm thấy lời mời kết bạn."));
    }

    private void assertNotSelf(UUID me, UUID targetId, String message) {
        if (me.equals(targetId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SELF_ACTION_NOT_ALLOWED", message);
        }
    }

    private void assertNotBlockedEitherWay(UUID userA, UUID userB) {
        boolean blocked = userBlockRepository.existsById(new UserBlockId(userA, userB))
                || userBlockRepository.existsById(new UserBlockId(userB, userA));
        if (blocked) {
            throw new ApiException(HttpStatus.FORBIDDEN, "USER_BLOCKED",
                    "Không thể tương tác vì một trong hai người đã chặn nhau.");
        }
    }
}
