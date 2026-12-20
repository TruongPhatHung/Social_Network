package com.socialplatform.user.application;

import com.socialplatform.user.api.dto.*;
import com.socialplatform.user.domain.PrivacySetting;
import com.socialplatform.user.domain.UserProfile;
import com.socialplatform.user.domain.VisibilityLevel;
import com.socialplatform.user.infrastructure.PrivacySettingRepository;
import com.socialplatform.user.infrastructure.UserProfileRepository;
import com.socialplatform.user.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserProfileService {

    private final UserProfileRepository profileRepository;
    private final PrivacySettingRepository privacyRepository;

    public UserProfileService(UserProfileRepository profileRepository, PrivacySettingRepository privacyRepository) {
        this.profileRepository = profileRepository;
        this.privacyRepository = privacyRepository;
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
    public UserProfileResponse getProfileById(UUID targetUserId, AuthenticatedUser viewer) {
        UserProfile profile = profileRepository.findById(targetUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Khong tim thay ho so nguoi dung"));
        PrivacySetting privacy = privacyRepository.findById(targetUserId)
                .orElseGet(() -> PrivacySetting.createDefault(targetUserId));

        if (targetUserId.equals(viewer.userId())) {
            return toFullResponse(profile, privacy);
        }

        // Giai doan 2: ap dung policy co ban (quan he ban be/block se tich hop o Giai doan 3)
        if (privacy.getProfileVisibility() != VisibilityLevel.PUBLIC) {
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

        var visibleDob = privacy.getBirthDateVisibility() == VisibilityLevel.PUBLIC ? profile.getDateOfBirth() : null;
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
