package com.rockskay.backend.profile.dto;

import com.rockskay.backend.profile.constants.WorkMode;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateExperienceRequest(
        @Size(max = 200) String companyName,
        @Size(max = 150) String jobTitle,
        @Size(max = 150) String location,
        WorkMode workMode,
        LocalDate startDate,
        LocalDate endDate,
        Boolean isCurrent,
        String description
) {}
