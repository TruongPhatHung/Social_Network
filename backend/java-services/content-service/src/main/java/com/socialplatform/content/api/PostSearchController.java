package com.socialplatform.content.api;

import com.socialplatform.content.api.dto.PagedResponse;
import com.socialplatform.content.api.dto.PostResponse;
import com.socialplatform.content.application.ContentService;
import com.socialplatform.content.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/posts")
public class PostSearchController {

    private final ContentService contentService;

    public PostSearchController(ContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping("/search")
    public PagedResponse<PostResponse> searchPosts(
            @AuthenticationPrincipal AuthenticatedUser me,
            @RequestParam(name = "q", defaultValue = "") String query,
            @RequestParam(defaultValue = "all") String scope,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "10") int size) {
        return contentService.searchPosts(me.accountId(), query, scope, cursor, size);
    }
}
