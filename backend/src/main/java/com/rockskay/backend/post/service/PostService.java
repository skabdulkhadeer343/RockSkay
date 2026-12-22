package com.rockskay.backend.post.service;

import com.rockskay.backend.auth.exception.ForbiddenException;
import com.rockskay.backend.common.dto.PaginatedResponse;
import com.rockskay.backend.common.exception.resource.ResourceNotFoundException;
import com.rockskay.backend.connection.repository.ConnectionRepository;
import com.rockskay.backend.post.constants.PostVisibility;
import com.rockskay.backend.post.dto.*;
import com.rockskay.backend.post.entity.Post;
import com.rockskay.backend.post.entity.PostComment;
import com.rockskay.backend.post.entity.PostLike;
import com.rockskay.backend.post.mapper.PostMapper;
import com.rockskay.backend.post.repository.PostCommentRepository;
import com.rockskay.backend.post.repository.PostLikeRepository;
import com.rockskay.backend.post.repository.PostRepository;
import com.rockskay.backend.user.entity.User;
import com.rockskay.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final PostLikeRepository postLikeRepository;
    private final PostCommentRepository postCommentRepository;
    private final ConnectionRepository connectionRepository;
    private final UserService userService;
    private final PostMapper postMapper;

    // =========================================================================
    // Posts
    // =========================================================================

    @Transactional
    public PostResponse createPost(UUID userId, CreatePostRequest req) {
        User author = userService.findEntityById(userId);
        Post post = Post.builder()
                .author(author)
                .content(req.content().trim())
                .mediaUrl(req.mediaUrl())
                .visibility(req.visibility() != null ? req.visibility() : PostVisibility.PUBLIC)
                .build();

        return postMapper.toPostResponse(postRepository.save(post), false);
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<PostResponse> getFeed(UUID viewerUserId, Pageable pageable) {
        Page<Post> page = postRepository.findFeedForUser(viewerUserId, pageable);
        return toPaginatedPostResponse(viewerUserId, page);
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<PostResponse> getUserPosts(UUID viewerUserId, UUID targetUserId, Pageable pageable) {
        userService.findEntityById(targetUserId);

        boolean canSeeConnectionsOnly = viewerUserId.equals(targetUserId)
                || connectionRepository.areConnected(viewerUserId, targetUserId);

        Page<Post> page = canSeeConnectionsOnly
                ? postRepository.findByAuthor_IdAndDeletedAtIsNullOrderByCreatedAtDesc(targetUserId, pageable)
                : postRepository.findByAuthor_IdAndVisibilityAndDeletedAtIsNullOrderByCreatedAtDesc(
                        targetUserId, PostVisibility.PUBLIC, pageable);

        return toPaginatedPostResponse(viewerUserId, page);
    }

    @Transactional(readOnly = true)
    public PostResponse getPost(UUID viewerUserId, UUID postId) {
        Post post = findVisiblePost(viewerUserId, postId);
        boolean likedByMe = postLikeRepository.existsById_PostIdAndId_UserId(postId, viewerUserId);
        return postMapper.toPostResponse(post, likedByMe);
    }

    @Transactional
    public PostResponse updatePost(UUID actorUserId, UUID postId, UpdatePostRequest req) {
        Post post = findActivePost(postId);
        if (!post.getAuthor().getId().equals(actorUserId)) {
            throw new ForbiddenException("Only the author can edit this post.");
        }

        if (req.content() != null && !req.content().isBlank()) post.setContent(req.content().trim());
        if (req.mediaUrl() != null) post.setMediaUrl(req.mediaUrl());
        if (req.visibility() != null) post.setVisibility(req.visibility());

        Post saved = postRepository.save(post);
        boolean likedByMe = postLikeRepository.existsById_PostIdAndId_UserId(postId, actorUserId);
        return postMapper.toPostResponse(saved, likedByMe);
    }

    @Transactional
    public void deletePost(UUID actorUserId, UUID postId) {
        Post post = findActivePost(postId);
        if (!post.getAuthor().getId().equals(actorUserId)) {
            throw new ForbiddenException("Only the author can delete this post.");
        }
        post.softDelete(actorUserId);
        postRepository.save(post);
    }

    // =========================================================================
    // Likes
    // =========================================================================

    @Transactional
    public PostResponse likePost(UUID userId, UUID postId) {
        Post post = findVisiblePost(userId, postId);
        if (!postLikeRepository.existsById_PostIdAndId_UserId(postId, userId)) {
            User user = userService.findEntityById(userId);
            postLikeRepository.save(PostLike.builder()
                    .id(PostLike.PostLikeId.builder().postId(postId).userId(userId).build())
                    .post(post)
                    .user(user)
                    .build());
            post.setLikesCount(post.getLikesCount() + 1);
            post = postRepository.save(post);
        }
        return postMapper.toPostResponse(post, true);
    }

    @Transactional
    public PostResponse unlikePost(UUID userId, UUID postId) {
        Post post = findVisiblePost(userId, postId);
        if (postLikeRepository.existsById_PostIdAndId_UserId(postId, userId)) {
            postLikeRepository.deleteById_PostIdAndId_UserId(postId, userId);
            post.setLikesCount(Math.max(0, post.getLikesCount() - 1));
            post = postRepository.save(post);
        }
        return postMapper.toPostResponse(post, false);
    }

    // =========================================================================
    // Comments
    // =========================================================================

    @Transactional(readOnly = true)
    public PaginatedResponse<PostCommentResponse> getComments(UUID viewerUserId, UUID postId, Pageable pageable) {
        findVisiblePost(viewerUserId, postId);
        Page<PostComment> page = postCommentRepository.findByPost_IdAndDeletedAtIsNullOrderByCreatedAtAsc(postId, pageable);
        Page<PostCommentResponse> mapped = page.map(postMapper::toCommentResponse);
        return PaginatedResponse.of(mapped, mapped.getContent());
    }

    @Transactional
    public PostCommentResponse addComment(UUID userId, UUID postId, CreateCommentRequest req) {
        Post post = findVisiblePost(userId, postId);
        User author = userService.findEntityById(userId);

        PostComment comment = PostComment.builder()
                .post(post)
                .author(author)
                .content(req.content().trim())
                .build();

        PostComment saved = postCommentRepository.save(comment);
        post.setCommentsCount(post.getCommentsCount() + 1);
        postRepository.save(post);
        return postMapper.toCommentResponse(saved);
    }

    @Transactional
    public void deleteComment(UUID actorUserId, UUID postId, UUID commentId) {
        Post post = findActivePost(postId);
        PostComment comment = postCommentRepository.findByIdAndDeletedAtIsNull(commentId)
                .filter(c -> c.getPost().getId().equals(postId))
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found."));

        boolean isCommentAuthor = comment.getAuthor().getId().equals(actorUserId);
        boolean isPostAuthor = post.getAuthor().getId().equals(actorUserId);
        if (!isCommentAuthor && !isPostAuthor) {
            throw new ForbiddenException("Only the comment author or post author can delete this comment.");
        }

        comment.softDelete(actorUserId);
        postCommentRepository.save(comment);
        post.setCommentsCount(Math.max(0, post.getCommentsCount() - 1));
        postRepository.save(post);
    }

    // =========================================================================
    // Internal Helpers
    // =========================================================================

    private Post findActivePost(UUID postId) {
        return postRepository.findByIdAndDeletedAtIsNull(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found."));
    }

    private Post findVisiblePost(UUID viewerUserId, UUID postId) {
        Post post = findActivePost(postId);
        if (post.getVisibility() == PostVisibility.CONNECTIONS_ONLY) {
            UUID authorId = post.getAuthor().getId();
            boolean allowed = viewerUserId.equals(authorId)
                    || connectionRepository.areConnected(viewerUserId, authorId);
            if (!allowed) {
                throw new ForbiddenException("This post is only visible to connections.");
            }
        }
        return post;
    }

    private PaginatedResponse<PostResponse> toPaginatedPostResponse(UUID viewerUserId, Page<Post> page) {
        List<UUID> postIds = page.getContent().stream().map(Post::getId).toList();
        Set<UUID> likedIds = postIds.isEmpty()
                ? Set.of()
                : postLikeRepository.findLikedPostIds(viewerUserId, postIds);

        Page<PostResponse> mapped = page.map(p -> postMapper.toPostResponse(p, likedIds.contains(p.getId())));
        return PaginatedResponse.of(mapped, mapped.getContent());
    }
}
