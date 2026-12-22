package com.rockskay.backend.post.dto;

import com.rockskay.backend.post.constants.PostVisibility;

import java.time.Instant;
import java.util.UUID;

public record PostResponse(
        UUID id,
        UUID authorUserId,
        String authorFirstName,
        String authorLastName,
        String content,
        String mediaUrl,
        PostVisibility visibility,
        int likesCount,
        int commentsCount,
        boolean likedByMe,
        Instant createdAt,
        Instant updatedAt
) {}
