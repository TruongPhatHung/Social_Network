package com.socialplatform.user.application;

import com.socialplatform.user.api.dto.*;
import com.socialplatform.user.domain.PrivacySetting;
import com.socialplatform.user.domain.UserProfile;
import com.socialplatform.user.domain.VisibilityLevel;
import com.socialplatform.user.infrastructure.PrivacySettingRepository;
import com.socialplatform.user.infrastructure.RelationshipStatus;
import com.socialplatform.user.infrastructure.SocialServiceClient;
import com.socialplatform.user.infrastructure.UserProfileRepository;
import com.socialplatform.user.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class UserProfileService {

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

        // Neu chu ho so da chan nguoi xem -> an hoan toan ho so
        if (rel.blockedMe()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Khong tim thay ho so nguoi dung");
        }

        // Neu nguoi xem da chan chu ho so hoac khong du quyen xem -> tra ve che do thu gon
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

    private boolean canView(VisibilityLevel level, RelationshipStatus rel) {
        if (level == null || level == VisibilityLevel.PUBLIC) {
            return true;
        }
        return switch (level) {
            case PUBLIC -> true;
            case FRIENDS -> rel.friend();
            case FOLLOWERS -> rel.following() || rel.friend();
            case PRIVATE -> false;
        };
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
