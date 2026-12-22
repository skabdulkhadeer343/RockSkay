package com.rockskay.backend.profile.dto;

import java.time.Instant;
import java.util.UUID;

public record ResumeDownloadLogResponse(
        UUID id,
        UUID resumeId,
        UUID downloadedByUserId,
        String downloadedByName,
        String downloadedByEmail,
        Instant downloadedAt
) {}
