package com.rockskay.backend.job.dto;

import com.rockskay.backend.job.constants.JobStatus;
import com.rockskay.backend.profile.constants.JobType;
import com.rockskay.backend.profile.constants.WorkMode;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CreateJobRequest(
        @NotNull(message = "Company ID is required") UUID companyId,
        Long roleId,
        Long locationId,
        @NotBlank(message = "Job title is required") @Size(max = 200) String title,
        @NotBlank(message = "Job description is required") String description,
        @NotNull(message = "Job type is required") JobType jobType,
        @NotNull(message = "Work mode is required") WorkMode workMode,
        @Min(0) Short minExperienceYears,
        @Min(0) Short maxExperienceYears,
        @Min(0) Integer salaryMin,
        @Min(0) Integer salaryMax,
        @Size(max = 10) String salaryCurrency,
        JobStatus status,
        Instant applicationDeadline,
        List<Long> skillIds
) {}
