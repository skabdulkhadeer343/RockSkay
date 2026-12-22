package com.rockskay.backend.post.dto;

import java.time.Instant;
import java.util.UUID;

public record PostCommentResponse(
        UUID id,
        UUID postId,
        UUID authorUserId,
        String authorFirstName,
        String authorLastName,
        String content,
        Instant createdAt
) {}
