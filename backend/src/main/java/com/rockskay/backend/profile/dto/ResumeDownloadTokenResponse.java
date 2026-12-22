package com.rockskay.backend.profile.dto;

public record ResumeDownloadTokenResponse(
        String downloadToken,
        long expiresInSeconds,
        String downloadUrl
) {}
