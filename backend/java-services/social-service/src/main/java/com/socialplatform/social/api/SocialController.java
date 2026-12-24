package com.socialplatform.social.api;

import com.socialplatform.social.api.dto.FriendRequestResponse;
import com.socialplatform.social.api.dto.RelationshipStatusResponse;
import com.socialplatform.social.api.dto.SocialConnectionItem;
import com.socialplatform.social.api.dto.SocialStatsResponse;
import com.socialplatform.social.application.SocialGraphService;
import com.socialplatform.social.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/social")
public class SocialController {

    private final SocialGraphService socialGraphService;

    public SocialController(SocialGraphService socialGraphService) {
        this.socialGraphService = socialGraphService;
    }

    // --- KET BAN ---

    @PostMapping("/friends/requests/{targetUserId}")
    @ResponseStatus(HttpStatus.CREATED)
    public FriendRequestResponse sendFriendRequest(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID targetUserId) {
        return socialGraphService.sendFriendRequest(me.accountId(), targetUserId);
    }

    @PostMapping("/friends/requests/{requestId}/accept")
    public FriendRequestResponse acceptFriendRequest(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID requestId) {
        return socialGraphService.acceptFriendRequest(me.accountId(), requestId);
    }

    @PostMapping("/friends/requests/{requestId}/reject")
    public FriendRequestResponse rejectFriendRequest(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID requestId) {
        return socialGraphService.rejectFriendRequest(me.accountId(), requestId);
    }

    @DeleteMapping("/friends/requests/{requestId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelFriendRequest(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID requestId) {
        socialGraphService.cancelFriendRequest(me.accountId(), requestId);
    }

    @DeleteMapping("/friends/{targetUserId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unfriend(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID targetUserId) {
        socialGraphService.unfriend(me.accountId(), targetUserId);
    }

    @GetMapping("/friends")
    public List<SocialConnectionItem> listMyFriends(@AuthenticationPrincipal AuthenticatedUser me) {
        return socialGraphService.listFriends(me.accountId());
    }

    @GetMapping("/friends/requests/incoming")
    public List<FriendRequestResponse> listIncomingRequests(@AuthenticationPrincipal AuthenticatedUser me) {
        return socialGraphService.listIncomingRequests(me.accountId());
    }

    @GetMapping("/friends/requests/outgoing")
    public List<FriendRequestResponse> listOutgoingRequests(@AuthenticationPrincipal AuthenticatedUser me) {
        return socialGraphService.listOutgoingRequests(me.accountId());
    }

    // --- THEO DOI ---

    @PostMapping("/follows/{targetUserId}")
    @ResponseStatus(HttpStatus.CREATED)
    public SocialConnectionItem follow(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID targetUserId) {
        return socialGraphService.follow(me.accountId(), targetUserId);
    }

    @DeleteMapping("/follows/{targetUserId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unfollow(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID targetUserId) {
        socialGraphService.unfollow(me.accountId(), targetUserId);
    }

    @GetMapping("/follows/followers")
    public List<SocialConnectionItem> listMyFollowers(@AuthenticationPrincipal AuthenticatedUser me) {
        return socialGraphService.listFollowers(me.accountId());
    }

    @GetMapping("/follows/following")
    public List<SocialConnectionItem> listMyFollowing(@AuthenticationPrincipal AuthenticatedUser me) {
        return socialGraphService.listFollowing(me.accountId());
    }

    // --- CHAN ---

    @PostMapping("/blocks/{targetUserId}")
    @ResponseStatus(HttpStatus.CREATED)
    public SocialConnectionItem block(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID targetUserId) {
        return socialGraphService.block(me.accountId(), targetUserId);
    }

    @DeleteMapping("/blocks/{targetUserId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unblock(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID targetUserId) {
        socialGraphService.unblock(me.accountId(), targetUserId);
    }

    @GetMapping("/blocks")
    public List<SocialConnectionItem> listMyBlocks(@AuthenticationPrincipal AuthenticatedUser me) {
        return socialGraphService.listBlockedUsers(me.accountId());
    }

    // --- TRANG THAI QUAN HE & THONG KE ---

    @GetMapping("/relationships/{targetUserId}")
    public RelationshipStatusResponse getRelationship(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable UUID targetUserId) {
        return socialGraphService.getRelationship(me.accountId(), targetUserId);
    }

    @GetMapping("/stats/{userId}")
    public SocialStatsResponse getStats(@PathVariable UUID userId) {
        return socialGraphService.getStats(userId);
    }
}
