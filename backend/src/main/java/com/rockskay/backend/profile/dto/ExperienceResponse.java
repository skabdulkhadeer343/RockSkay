package com.rockskay.backend.profile.dto;

import com.rockskay.backend.profile.constants.WorkMode;

import java.time.LocalDate;
import java.util.UUID;

public record ExperienceResponse(
        UUID id,
        String companyName,
        String jobTitle,
        String location,
        WorkMode workMode,
        LocalDate startDate,
        LocalDate endDate,
        boolean isCurrent,
        String description
) {}
