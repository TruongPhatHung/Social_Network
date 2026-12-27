package com.socialplatform.content.application;

import com.socialplatform.content.api.dto.CommentResponse;
import com.socialplatform.content.api.dto.CreateCommentRequest;
import com.socialplatform.content.api.dto.CreatePostRequest;
import com.socialplatform.content.api.dto.PagedResponse;
import com.socialplatform.content.api.dto.PostResponse;
import com.socialplatform.content.api.dto.UpdatePostRequest;
import com.socialplatform.content.domain.Post;
import com.socialplatform.content.domain.PostComment;
import com.socialplatform.content.domain.PostReaction;
import com.socialplatform.content.domain.PostReactionId;
import com.socialplatform.content.domain.PostVisibility;
import com.socialplatform.content.domain.ReactionType;
import com.socialplatform.content.infrastructure.PostCommentRepository;
import com.socialplatform.content.infrastructure.PostReactionRepository;
import com.socialplatform.content.infrastructure.PostRepository;
import com.socialplatform.content.infrastructure.RelationshipStatus;
import com.socialplatform.content.infrastructure.SocialGraphSnapshot;
import com.socialplatform.content.infrastructure.SocialServiceClient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ContentService {

    // Sentinel UUID de tranh loi SQL "IN ()" cua PostgreSQL khi tap ID rong
    private static final UUID EMPTY_SENTINEL = new UUID(0L, 0L);

    private static final Set<PostVisibility> FRIEND_FEED_VISIBILITIES =
            EnumSet.of(PostVisibility.PUBLIC, PostVisibility.FRIENDS, PostVisibility.FOLLOWERS);
    private static final Set<PostVisibility> FOLLOWING_FEED_VISIBILITIES =
            EnumSet.of(PostVisibility.PUBLIC, PostVisibility.FOLLOWERS);

    private final PostRepository postRepository;
    private final PostReactionRepository reactionRepository;
    private final PostCommentRepository commentRepository;
    private final SocialServiceClient socialServiceClient;

    public ContentService(
            PostRepository postRepository,
            PostReactionRepository reactionRepository,
            PostCommentRepository commentRepository,
            SocialServiceClient socialServiceClient) {
        this.postRepository = postRepository;
        this.reactionRepository = reactionRepository;
        this.commentRepository = commentRepository;
        this.socialServiceClient = socialServiceClient;
    }

    @Transactional
    public PostResponse createPost(UUID me, CreatePostRequest request) {
        String trimmed = request.content() != null ? request.content().trim() : "";
        boolean hasMedia = request.mediaUrls() != null
                && request.mediaUrls().stream().anyMatch(u -> u != null && !u.isBlank());
        if (trimmed.isEmpty() && !hasMedia) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_CONTENT",
                    "Bài viết phải có nội dung hoặc ít nhất một tệp media.");
        }
        PostVisibility visibility = request.visibility() != null ? request.visibility() : PostVisibility.PUBLIC;
        Post saved = postRepository.save(new Post(me, trimmed, visibility, request.mediaUrls()));
        return PostResponse.from(saved, me, false);
    }

    @Transactional(readOnly = true)
    public PostResponse getPost(UUID me, UUID postId) {
        Post post = findActivePostOrThrow(postId);
        assertCanViewPost(me, post);
        boolean liked = reactionRepository.existsById(new PostReactionId(postId, me));
        return PostResponse.from(post, me, liked);
    }

    @Transactional
    public PostResponse updatePost(UUID me, UUID postId, UpdatePostRequest request) {
        Post post = findActivePostOrThrow(postId);
        if (!post.getAuthorId().equals(me)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN_ACTION",
                    "Bạn chỉ có thể chỉnh sửa bài viết của chính mình.");
        }

        String updatedContent = request.content() != null ? request.content().trim() : null;
        String finalContent = updatedContent != null ? updatedContent : post.getContent();
        List<String> finalMedia = request.mediaUrls() != null ? request.mediaUrls() : post.getMediaUrls();
        boolean hasMedia = finalMedia != null
                && finalMedia.stream().anyMatch(u -> u != null && !u.isBlank());

        if ((finalContent == null || finalContent.isBlank()) && !hasMedia) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_CONTENT",
                    "Bài viết phải có nội dung hoặc ít nhất một tệp media.");
        }

        post.update(updatedContent, request.visibility(), request.mediaUrls());
        Post saved = postRepository.save(post);
        boolean liked = reactionRepository.existsById(new PostReactionId(postId, me));
        return PostResponse.from(saved, me, liked);
    }

    @Transactional
    public void deletePost(UUID me, UUID postId) {
        Post post = findActivePostOrThrow(postId);
        if (!post.getAuthorId().equals(me)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN_ACTION",
                    "Bạn chỉ có thể xóa bài viết của chính mình.");
        }
        post.softDelete();
        postRepository.save(post);
    }

    @Transactional(readOnly = true)
    public PagedResponse<PostResponse> getUserPosts(UUID viewerId, UUID targetUserId, int page, int size) {
        Pageable pageable = buildPageable(page, size);

        if (viewerId.equals(targetUserId)) {
            Page<Post> posts = postRepository.findByAuthorIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                    targetUserId, pageable);
            return mapPostPage(posts, viewerId);
        }

        RelationshipStatus rel = socialServiceClient.getRelationship(viewerId, targetUserId);
        if (rel.blockedEitherWay()) {
            return PagedResponse.empty(pageable.getPageNumber(), pageable.getPageSize());
        }

        EnumSet<PostVisibility> allowed = EnumSet.of(PostVisibility.PUBLIC);
        if (rel.friend()) {
            allowed.add(PostVisibility.FRIENDS);
            allowed.add(PostVisibility.FOLLOWERS);
        } else if (rel.following()) {
            allowed.add(PostVisibility.FOLLOWERS);
        }

        Page<Post> posts = postRepository.findByAuthorIdAndDeletedAtIsNullAndVisibilityInOrderByCreatedAtDesc(
                targetUserId, allowed, pageable);
        return mapPostPage(posts, viewerId);
    }

    @Transactional(readOnly = true)
    public PagedResponse<PostResponse> getFeed(UUID me, String scope, int page, int size) {
        Pageable pageable = buildPageable(page, size);
        SocialGraphSnapshot snapshot = socialServiceClient.getGraphSnapshot(me);

        List<UUID> blockedIds = nonEmptyOrSentinel(snapshot.blockedIds());

        if ("discover".equalsIgnoreCase(scope)) {
            Page<Post> discoverPage = postRepository.findDiscoverFeed(
                    PostVisibility.PUBLIC, blockedIds, pageable);
            return mapPostPage(discoverPage, me);
        }

        List<UUID> friendIds = nonEmptyOrSentinel(snapshot.friendIds());
        List<UUID> followingIds = nonEmptyOrSentinel(snapshot.followingIds());

        Page<Post> feedPage = postRepository.findFollowingFeed(
                me,
                friendIds,
                followingIds,
                blockedIds,
                FRIEND_FEED_VISIBILITIES,
                FOLLOWING_FEED_VISIBILITIES,
                pageable);
        return mapPostPage(feedPage, me);
    }

    @Transactional
    public PostResponse likePost(UUID me, UUID postId) {
        Post post = findActivePostOrThrow(postId);
        assertCanViewPost(me, post);

        PostReactionId reactionId = new PostReactionId(postId, me);
        if (!reactionRepository.existsById(reactionId)) {
            reactionRepository.save(new PostReaction(postId, me, ReactionType.LIKE));
            post.incrementLikeCount();
            postRepository.save(post);
        }
        return PostResponse.from(post, me, true);
    }

    @Transactional
    public PostResponse unlikePost(UUID me, UUID postId) {
        Post post = findActivePostOrThrow(postId);
        assertCanViewPost(me, post);

        int removed = reactionRepository.deletePair(postId, me);
        if (removed > 0) {
            post.decrementLikeCount();
            postRepository.save(post);
        }
        return PostResponse.from(post, me, false);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CommentResponse> listComments(UUID me, UUID postId, int page, int size) {
        Post post = findActivePostOrThrow(postId);
        assertCanViewPost(me, post);

        Pageable pageable = buildPageable(page, size);
        SocialGraphSnapshot snapshot = socialServiceClient.getGraphSnapshot(me);
        List<UUID> blockedIds = nonEmptyOrSentinel(snapshot.blockedIds());

        Page<PostComment> commentPage = commentRepository
                .findByPostIdAndDeletedAtIsNullAndAuthorIdNotInOrderByCreatedAtAsc(postId, blockedIds, pageable);

        List<CommentResponse> items = commentPage.getContent().stream()
                .map(c -> CommentResponse.from(c, me, post.getAuthorId()))
                .toList();
        return PagedResponse.from(commentPage, items);
    }

    @Transactional
    public CommentResponse addComment(UUID me, UUID postId, CreateCommentRequest request) {
        Post post = findActivePostOrThrow(postId);
        assertCanViewPost(me, post);

        String trimmed = request.content().trim();
        if (trimmed.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_CONTENT",
                    "Nội dung bình luận không được để trống.");
        }

        PostComment saved = commentRepository.save(new PostComment(postId, me, trimmed));
        post.incrementCommentCount();
        postRepository.save(post);
        return CommentResponse.from(saved, me, post.getAuthorId());
    }

    @Transactional
    public void deleteComment(UUID me, UUID postId, UUID commentId) {
        Post post = findActivePostOrThrow(postId);
        PostComment comment = commentRepository.findByIdAndPostIdAndDeletedAtIsNull(commentId, postId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "COMMENT_NOT_FOUND", "Không tìm thấy bình luận."));

        boolean canDelete = comment.getAuthorId().equals(me) || post.getAuthorId().equals(me);
        if (!canDelete) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN_ACTION",
                    "Bạn không có quyền xóa bình luận này.");
        }

        comment.softDelete();
        commentRepository.save(comment);
        post.decrementCommentCount();
        postRepository.save(post);
    }

    private Post findActivePostOrThrow(UUID postId) {
        return postRepository.findByIdAndDeletedAtIsNull(postId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "POST_NOT_FOUND", "Không tìm thấy bài viết."));
    }

    private void assertCanViewPost(UUID viewerId, Post post) {
        if (post.getAuthorId().equals(viewerId)) {
            return;
        }
        RelationshipStatus rel = socialServiceClient.getRelationship(viewerId, post.getAuthorId());
        if (rel.blockedEitherWay()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "POST_NOT_FOUND", "Không tìm thấy bài viết.");
        }
        boolean allowed = switch (post.getVisibility()) {
            case PUBLIC -> true;
            case FRIENDS -> rel.friend();
            case FOLLOWERS -> rel.following() || rel.friend();
            case PRIVATE -> false;
        };
        if (!allowed) {
            throw new ApiException(HttpStatus.FORBIDDEN, "POST_ACCESS_DENIED",
                    "Bạn không có quyền xem bài viết này.");
        }
    }

    private PagedResponse<PostResponse> mapPostPage(Page<Post> page, UUID viewerId) {
        List<Post> posts = page.getContent();
        if (posts.isEmpty()) {
            return PagedResponse.from(page, List.of());
        }
        List<UUID> postIds = posts.stream().map(Post::getId).toList();
        Set<UUID> likedIds = reactionRepository.findLikedPostIds(viewerId, postIds);

        List<PostResponse> mapped = posts.stream()
                .map(p -> PostResponse.from(p, viewerId, likedIds.contains(p.getId())))
                .toList();
        return PagedResponse.from(page, mapped);
    }

    private Pageable buildPageable(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        return PageRequest.of(safePage, safeSize);
    }

    private List<UUID> nonEmptyOrSentinel(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of(EMPTY_SENTINEL);
        }
        return new ArrayList<>(ids);
    }
}
