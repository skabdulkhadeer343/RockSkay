package com.rockskay.backend.job.dto;

import com.rockskay.backend.job.constants.JobStatus;
import com.rockskay.backend.profile.constants.JobType;
import com.rockskay.backend.profile.constants.WorkMode;
import com.rockskay.backend.profile.dto.JobRoleResponse;
import com.rockskay.backend.profile.dto.LocationResponse;
import com.rockskay.backend.profile.dto.SkillResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record JobResponse(
        UUID id,
        UUID companyId,
        String companyName,
        UUID postedByUserId,
        JobRoleResponse role,
        LocationResponse location,
        String title,
        String description,
        JobType jobType,
        WorkMode workMode,
        Short minExperienceYears,
        Short maxExperienceYears,
        Integer salaryMin,
        Integer salaryMax,
        String salaryCurrency,
        JobStatus status,
        Instant applicationDeadline,
        List<SkillResponse> skills,
        Instant createdAt
) {}
