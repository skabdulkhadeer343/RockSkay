package com.rockskay.backend.profile.dto;

import java.util.UUID;

public record ResumeResponse(
        UUID id,
        String fileName,
        String fileUrl,
        Long fileSize,
        boolean isPrimary
) {}
