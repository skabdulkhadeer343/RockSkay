package com.rockskay.backend.profile.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateResumeRequest(
        @NotBlank @Size(max = 255) String fileName,
        @NotBlank @Size(max = 512) String fileUrl,
        Long fileSize,
        boolean isPrimary
) {}
