package com.socialplatform.user.api;

import com.socialplatform.user.api.dto.*;
import com.socialplatform.user.application.UserProfileService;
import com.socialplatform.user.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "User Profile & Privacy", description = "Ho so ca nhan va cai dat quyen rieng tu")
public class UserController {

    private final UserProfileService userProfileService;

    public UserController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getMyProfile(Authentication authentication) {
        return ResponseEntity.ok(userProfileService.getOrCreateMyProfile((AuthenticatedUser) authentication.getPrincipal()));
    }

    @PatchMapping("/me")
    public ResponseEntity<UserProfileResponse> updateMyProfile(
            Authentication authentication,
            @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(userProfileService.updateMyProfile((AuthenticatedUser) authentication.getPrincipal(), request));
    }

    @GetMapping("/me/privacy")
    public ResponseEntity<PrivacySettingResponse> getMyPrivacy(Authentication authentication) {
        return ResponseEntity.ok(userProfileService.getMyPrivacy((AuthenticatedUser) authentication.getPrincipal()));
    }

    @PatchMapping("/me/privacy")
    public ResponseEntity<PrivacySettingResponse> updateMyPrivacy(
            Authentication authentication,
            @Valid @RequestBody UpdatePrivacyRequest request) {
        return ResponseEntity.ok(userProfileService.updateMyPrivacy((AuthenticatedUser) authentication.getPrincipal(), request));
    }

    @PostMapping("/batch")
    public ResponseEntity<List<UserSummaryResponse>> getUserSummaries(
            @Valid @RequestBody BatchUsersRequest request) {
        return ResponseEntity.ok(userProfileService.getUserSummaries(request.userIds()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserProfileResponse> getProfileById(
            @PathVariable("id") String id,
            Authentication authentication) {
        return ResponseEntity.ok(userProfileService.getProfileByIdentifier(id, (AuthenticatedUser) authentication.getPrincipal()));
    }
}
