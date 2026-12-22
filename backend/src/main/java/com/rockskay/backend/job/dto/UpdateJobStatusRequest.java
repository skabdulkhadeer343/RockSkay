package com.rockskay.backend.job.dto;

import com.rockskay.backend.job.constants.JobStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateJobStatusRequest(
        @NotNull(message = "Job status is required")
        JobStatus status
) {}
