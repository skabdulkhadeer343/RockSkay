package com.rockskay.backend.post.dto;

import com.rockskay.backend.post.constants.PostVisibility;
import jakarta.validation.constraints.Size;

public record UpdatePostRequest(
        @Size(max = 5000) String content,
        @Size(max = 512) String mediaUrl,
        PostVisibility visibility
) {}
