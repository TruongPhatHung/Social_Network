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
@RequestMapping("/api/v1/feed")
public class FeedController {

    private final ContentService contentService;

    public FeedController(ContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping
    public PagedResponse<PostResponse> getFeed(
            @AuthenticationPrincipal AuthenticatedUser me,
            @RequestParam(defaultValue = "following") String scope,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return contentService.getFeed(me.accountId(), scope, cursor, page, size);
    }
}
