package com.socialplatform.user.api;

import com.socialplatform.user.api.dto.UserSearchPageResponse;
import com.socialplatform.user.application.UserProfileService;
import com.socialplatform.user.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserSearchController {

    private final UserProfileService userProfileService;

    public UserSearchController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @GetMapping("/search")
    public UserSearchPageResponse searchUsers(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(name = "q", defaultValue = "") String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return userProfileService.searchUsers(currentUser, query, page, size);
    }
}
