package com.socialplatform.content.api;

import com.socialplatform.content.api.dto.CommentResponse;
import com.socialplatform.content.api.dto.CreateCommentRequest;
import com.socialplatform.content.api.dto.CreatePostRequest;
import com.socialplatform.content.api.dto.PagedResponse;
import com.socialplatform.content.api.dto.PostResponse;
import com.socialplatform.content.api.dto.UpdatePostRequest;
import com.socialplatform.content.application.ContentService;
import com.socialplatform.content.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/posts")
public class PostController {

    private final ContentService contentService;

    public PostController(ContentService contentService) {
        this.contentService = contentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostResponse createPost(
            @AuthenticationPrincipal AuthenticatedUser me,
            @Valid @RequestBody CreatePostRequest request) {
        return contentService.createPost(me.accountId(), request);
    }

    @GetMapping("/{postId}")
    public PostResponse getPost(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID postId) {
        return contentService.getPost(me.accountId(), postId);
    }

    @PatchMapping("/{postId}")
    public PostResponse updatePost(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID postId,
            @Valid @RequestBody UpdatePostRequest request) {
        return contentService.updatePost(me.accountId(), postId, request);
    }

    @DeleteMapping("/{postId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePost(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID postId) {
        contentService.deletePost(me.accountId(), postId);
    }

    @GetMapping("/user/{userId}")
    public PagedResponse<PostResponse> getUserPosts(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return contentService.getUserPosts(me.accountId(), userId, page, size);
    }

    @PostMapping("/{postId}/like")
    public PostResponse likePost(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID postId) {
        return contentService.likePost(me.accountId(), postId);
    }

    @DeleteMapping("/{postId}/like")
    public PostResponse unlikePost(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID postId) {
        return contentService.unlikePost(me.accountId(), postId);
    }

    @GetMapping("/{postId}/comments")
    public PagedResponse<CommentResponse> listComments(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID postId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return contentService.listComments(me.accountId(), postId, page, size);
    }

    @PostMapping("/{postId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse addComment(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID postId,
            @Valid @RequestBody CreateCommentRequest request) {
        return contentService.addComment(me.accountId(), postId, request);
    }

    @DeleteMapping("/{postId}/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID postId,
            @PathVariable UUID commentId) {
        contentService.deleteComment(me.accountId(), postId, commentId);
    }
}
