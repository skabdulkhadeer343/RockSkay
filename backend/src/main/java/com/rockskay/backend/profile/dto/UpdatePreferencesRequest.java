package com.rockskay.backend.profile.dto;

import com.rockskay.backend.profile.constants.JobType;
import com.rockskay.backend.profile.constants.WorkMode;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Set;

public record UpdatePreferencesRequest(
        @NotNull Set<JobType> jobTypes,
        @NotNull Set<WorkMode> workModes,
        @NotNull List<Long> roleIds,
        @NotNull List<Long> locationIds
) {}
