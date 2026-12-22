package com.rockskay.backend.job.dto;

import com.rockskay.backend.job.constants.JobApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateApplicationStatusRequest(
        @NotNull(message = "Application status is required")
        JobApplicationStatus status
) {}
