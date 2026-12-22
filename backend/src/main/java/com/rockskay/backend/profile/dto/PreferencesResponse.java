package com.rockskay.backend.profile.dto;

import com.rockskay.backend.profile.constants.JobType;
import com.rockskay.backend.profile.constants.WorkMode;

import java.util.List;
import java.util.Set;

public record PreferencesResponse(
        Set<JobType> jobTypes,
        Set<WorkMode> workModes,
        List<JobRoleResponse> roles,
        List<LocationResponse> locations
) {}
