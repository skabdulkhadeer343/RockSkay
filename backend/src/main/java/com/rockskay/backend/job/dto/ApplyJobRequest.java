package com.rockskay.backend.job.dto;

import java.util.UUID;

public record ApplyJobRequest(
        UUID resumeId,
        String coverLetter
) {}
