package com.rockskay.backend.post.controller;

import com.rockskay.backend.common.constants.ApiEndpoints;
import com.rockskay.backend.common.dto.ApiResponse;
import com.rockskay.backend.common.dto.EmptyResponse;
import com.rockskay.backend.common.dto.PaginatedResponse;
import com.rockskay.backend.infrastructure.security.user.CustomUserDetails;
import com.rockskay.backend.post.dto.*;
import com.rockskay.backend.post.service.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiEndpoints.POSTS)
public class PostController {

    private final PostService postService;

    @PostMapping
    public ResponseEntity<ApiResponse<PostResponse>> createPost(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody CreatePostRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(
                postService.createPost(userDetails.getUserId(), request),
                "Post created successfully."
        ));
    }

    @GetMapping("/feed")
    public ResponseEntity<PaginatedResponse<PostResponse>> getFeed(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(postService.getFeed(userDetails.getUserId(), pageable));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<PaginatedResponse<PostResponse>> getUserPosts(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID userId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(postService.getUserPosts(userDetails.getUserId(), userId, pageable));
    }

    @GetMapping("/{postId}")
    public ResponseEntity<ApiResponse<PostResponse>> getPost(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID postId
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                postService.getPost(userDetails.getUserId(), postId),
                "Post fetched successfully."
        ));
    }

    @PatchMapping("/{postId}")
    public ResponseEntity<ApiResponse<PostResponse>> updatePost(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID postId,
            @Valid @RequestBody UpdatePostRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                postService.updatePost(userDetails.getUserId(), postId, request),
                "Post updated successfully."
        ));
    }

    @DeleteMapping("/{postId}")
    public ResponseEntity<EmptyResponse> deletePost(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID postId
    ) {
        postService.deletePost(userDetails.getUserId(), postId);
        return ResponseEntity.ok(EmptyResponse.of("Post deleted successfully."));
    }

    @PostMapping("/{postId}/like")
    public ResponseEntity<ApiResponse<PostResponse>> likePost(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID postId
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                postService.likePost(userDetails.getUserId(), postId),
                "Post liked."
        ));
    }

    @DeleteMapping("/{postId}/like")
    public ResponseEntity<ApiResponse<PostResponse>> unlikePost(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID postId
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                postService.unlikePost(userDetails.getUserId(), postId),
                "Post unliked."
        ));
    }

    @GetMapping("/{postId}/comments")
    public ResponseEntity<PaginatedResponse<PostCommentResponse>> getComments(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID postId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(postService.getComments(userDetails.getUserId(), postId, pageable));
    }

    @PostMapping("/{postId}/comments")
    public ResponseEntity<ApiResponse<PostCommentResponse>> addComment(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID postId,
            @Valid @RequestBody CreateCommentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(
                postService.addComment(userDetails.getUserId(), postId, request),
                "Comment added successfully."
        ));
    }

    @DeleteMapping("/{postId}/comments/{commentId}")
    public ResponseEntity<EmptyResponse> deleteComment(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID postId,
            @PathVariable UUID commentId
    ) {
        postService.deleteComment(userDetails.getUserId(), postId, commentId);
        return ResponseEntity.ok(EmptyResponse.of("Comment deleted successfully."));
    }
}
