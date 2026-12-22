package com.rockskay.backend.job.dto;

import com.rockskay.backend.profile.constants.JobType;
import com.rockskay.backend.profile.constants.WorkMode;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public record UpdateJobRequest(
        Long roleId,
        Long locationId,
        @Size(max = 200) String title,
        String description,
        JobType jobType,
        WorkMode workMode,
        @Min(0) Short minExperienceYears,
        @Min(0) Short maxExperienceYears,
        @Min(0) Integer salaryMin,
        @Min(0) Integer salaryMax,
        @Size(max = 10) String salaryCurrency,
        Instant applicationDeadline,
        List<Long> skillIds
) {}
