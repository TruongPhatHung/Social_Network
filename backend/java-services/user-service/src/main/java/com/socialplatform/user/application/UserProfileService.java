package com.socialplatform.user.application;

import com.socialplatform.user.api.dto.*;
import com.socialplatform.user.domain.PrivacySetting;
import com.socialplatform.user.domain.UserProfile;
import com.socialplatform.user.domain.VisibilityLevel;
import com.socialplatform.user.infrastructure.PrivacySettingRepository;
import com.socialplatform.user.infrastructure.RelationshipStatus;
import com.socialplatform.user.infrastructure.SocialGraphSnapshot;
import com.socialplatform.user.infrastructure.SocialServiceClient;
import com.socialplatform.user.infrastructure.UserProfileRepository;
import com.socialplatform.user.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class UserProfileService {

    private static final UUID EMPTY_SENTINEL = new UUID(0L, 0L);

    private final UserProfileRepository profileRepository;
    private final PrivacySettingRepository privacyRepository;
    private final SocialServiceClient socialServiceClient;

    public UserProfileService(
            UserProfileRepository profileRepository,
            PrivacySettingRepository privacyRepository,
            SocialServiceClient socialServiceClient) {
        this.profileRepository = profileRepository;
        this.privacyRepository = privacyRepository;
        this.socialServiceClient = socialServiceClient;
    }

    @Transactional
    public UserProfileResponse getOrCreateMyProfile(AuthenticatedUser currentUser) {
        UserProfile profile = ensureProfileExists(currentUser);
        PrivacySetting privacy = ensurePrivacyExists(profile.getUserId());
        return toFullResponse(profile, privacy);
    }

    @Transactional
    public UserProfileResponse updateMyProfile(AuthenticatedUser currentUser, UpdateProfileRequest request) {
        UserProfile profile = ensureProfileExists(currentUser);
        PrivacySetting privacy = ensurePrivacyExists(profile.getUserId());

        profile.updateDetails(
                request.displayName(),
                request.bio(),
                request.dateOfBirth(),
                request.avatarMediaId(),
                request.coverMediaId(),
                request.location(),
                request.website(),
                request.onboardingCompleted()
        );
        profileRepository.save(profile);
        return toFullResponse(profile, privacy);
    }

    @Transactional
    public PrivacySettingResponse getMyPrivacy(AuthenticatedUser currentUser) {
        UserProfile profile = ensureProfileExists(currentUser);
        PrivacySetting privacy = ensurePrivacyExists(profile.getUserId());
        return toPrivacyResponse(privacy);
    }

    @Transactional
    public PrivacySettingResponse updateMyPrivacy(AuthenticatedUser currentUser, UpdatePrivacyRequest request) {
        UserProfile profile = ensureProfileExists(currentUser);
        PrivacySetting privacy = ensurePrivacyExists(profile.getUserId());

        privacy.update(
                request.profileVisibility(),
                request.defaultPostVisibility(),
                request.birthDateVisibility(),
                request.friendRequestPolicy(),
                request.messagePolicy(),
                request.showOnlineStatus(),
                request.searchableByUsername()
        );
        privacyRepository.save(privacy);
        return toPrivacyResponse(privacy);
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfileByIdentifier(String identifier, AuthenticatedUser viewer) {
        UserProfile profile = resolveProfile(identifier);
        UUID targetUserId = profile.getUserId();
        PrivacySetting privacy = privacyRepository.findById(targetUserId)
                .orElseGet(() -> PrivacySetting.createDefault(targetUserId));

        if (targetUserId.equals(viewer.userId())) {
            return toFullResponse(profile, privacy);
        }

        RelationshipStatus rel = socialServiceClient.getRelationship(viewer.userId(), targetUserId);

        if (rel.blockedMe()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Khong tim thay ho so nguoi dung");
        }

        if (rel.blockedByMe() || !canView(privacy.getProfileVisibility(), rel)) {
            return new UserProfileResponse(
                    profile.getUserId(),
                    profile.getUsername(),
                    profile.getDisplayName(),
                    null,
                    null,
                    profile.getAvatarMediaId(),
                    null,
                    null,
                    null,
                    profile.isOnboardingCompleted(),
                    privacy.getProfileVisibility(),
                    true,
                    profile.getCreatedAt(),
                    profile.getUpdatedAt()
            );
        }

        var visibleDob = canView(privacy.getBirthDateVisibility(), rel) ? profile.getDateOfBirth() : null;
        return new UserProfileResponse(
                profile.getUserId(),
                profile.getUsername(),
                profile.getDisplayName(),
                profile.getBio(),
                visibleDob,
                profile.getAvatarMediaId(),
                profile.getCoverMediaId(),
                profile.getLocation(),
                profile.getWebsite(),
                profile.isOnboardingCompleted(),
                privacy.getProfileVisibility(),
                false,
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<UserSummaryResponse> getUserSummaries(List<UUID> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return List.of();
        }
        List<UUID> distinctIds = userIds.stream().distinct().limit(100).toList();
        return profileRepository.findAllById(distinctIds).stream()
                .map(p -> new UserSummaryResponse(
                        p.getUserId(),
                        p.getUsername(),
                        p.getDisplayName(),
                        p.getAvatarMediaId()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public UserSearchPageResponse searchUsers(AuthenticatedUser viewer, String rawQuery, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 30);
        String query = rawQuery != null ? rawQuery.trim() : "";

        if (query.isEmpty()) {
            return new UserSearchPageResponse(List.of(), safePage, safeSize, false);
        }
        if (query.length() > 100) {
            query = query.substring(0, 100);
        }

        SocialGraphSnapshot snapshot = socialServiceClient.getGraphSnapshot(viewer.userId());
        List<UUID> blockedIds = nonEmptyOrSentinel(snapshot.blockedIds());
        Set<UUID> friendSet = snapshot.friendIds() != null ? new HashSet<>(snapshot.friendIds()) : Set.of();
        Set<UUID> followingSet = snapshot.followingIds() != null ? new HashSet<>(snapshot.followingIds()) : Set.of();

        String escaped = escapeLike(query);
        String prefixPattern = escaped + "%";
        String containsPattern = "%" + escaped + "%";

        int offset = safePage * safeSize;
        List<UserProfile> rows = profileRepository.searchProfiles(
                query,
                prefixPattern,
                containsPattern,
                viewer.userId(),
                blockedIds,
                safeSize + 1,
                offset
        );

        boolean hasNext = rows.size() > safeSize;
        List<UserProfile> pageRows = hasNext ? rows.subList(0, safeSize) : rows;

        List<UUID> ids = pageRows.stream().map(UserProfile::getUserId).toList();
        Map<UUID, PrivacySetting> privacyMap = new HashMap<>();
        if (!ids.isEmpty()) {
            for (PrivacySetting ps : privacyRepository.findAllById(ids)) {
                privacyMap.put(ps.getUserId(), ps);
            }
        }

        List<UserSearchItemResponse> items = pageRows.stream().map(profile -> {
            UUID uid = profile.getUserId();
            boolean isSelf = uid.equals(viewer.userId());
            boolean isFriend = friendSet.contains(uid);
            boolean isFollowing = followingSet.contains(uid);
            PrivacySetting ps = privacyMap.get(uid);
            VisibilityLevel vis = ps != null ? ps.getProfileVisibility() : VisibilityLevel.PUBLIC;
            boolean canSeeBio = isSelf || canViewByFlags(vis, isFriend, isFollowing);

            return new UserSearchItemResponse(
                    uid,
                    profile.getUsername(),
                    profile.getDisplayName(),
                    profile.getAvatarMediaId(),
                    canSeeBio ? profile.getBio() : null,
                    isFriend,
                    isFollowing
            );
        }).toList();

        return new UserSearchPageResponse(items, safePage, safeSize, hasNext);
    }

    private boolean canView(VisibilityLevel level, RelationshipStatus rel) {
        return canViewByFlags(level, rel.friend(), rel.following());
    }

    private boolean canViewByFlags(VisibilityLevel level, boolean isFriend, boolean isFollowing) {
        if (level == null || level == VisibilityLevel.PUBLIC) {
            return true;
        }
        return switch (level) {
            case PUBLIC -> true;
            case FRIENDS -> isFriend;
            case FOLLOWERS -> isFollowing || isFriend;
            case PRIVATE -> false;
        };
    }

    private String escapeLike(String raw) {
        return raw.replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }

    private List<UUID> nonEmptyOrSentinel(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of(EMPTY_SENTINEL);
        }
        return new ArrayList<>(ids);
    }

    private UserProfile resolveProfile(String identifier) {
        try {
            UUID userId = UUID.fromString(identifier);
            return profileRepository.findById(userId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Khong tim thay ho so nguoi dung"));
        } catch (IllegalArgumentException ex) {
            return profileRepository.findByUsernameIgnoreCase(identifier)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Khong tim thay ho so nguoi dung"));
        }
    }

    private UserProfile ensureProfileExists(AuthenticatedUser currentUser) {
        return profileRepository.findById(currentUser.userId())
                .orElseGet(() -> profileRepository.save(
                        new UserProfile(currentUser.userId(), currentUser.username(), currentUser.username())
                ));
    }

    private PrivacySetting ensurePrivacyExists(UUID userId) {
        return privacyRepository.findById(userId)
                .orElseGet(() -> privacyRepository.save(PrivacySetting.createDefault(userId)));
    }

    private UserProfileResponse toFullResponse(UserProfile profile, PrivacySetting privacy) {
        return new UserProfileResponse(
                profile.getUserId(),
                profile.getUsername(),
                profile.getDisplayName(),
                profile.getBio(),
                profile.getDateOfBirth(),
                profile.getAvatarMediaId(),
                profile.getCoverMediaId(),
                profile.getLocation(),
                profile.getWebsite(),
                profile.isOnboardingCompleted(),
                privacy.getProfileVisibility(),
                false,
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }

    private PrivacySettingResponse toPrivacyResponse(PrivacySetting privacy) {
        return new PrivacySettingResponse(
                privacy.getProfileVisibility(),
                privacy.getDefaultPostVisibility(),
                privacy.getBirthDateVisibility(),
                privacy.getFriendRequestPolicy(),
                privacy.getMessagePolicy(),
                privacy.isShowOnlineStatus(),
                privacy.isSearchableByUsername(),
                privacy.getUpdatedAt()
        );
    }
}
