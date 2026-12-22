package com.rockskay.backend.profile.dto;

import com.rockskay.backend.profile.constants.WorkMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateExperienceRequest(
        @NotBlank @Size(max = 200) String companyName,
        @NotBlank @Size(max = 150) String jobTitle,
        @Size(max = 150) String location,
        WorkMode workMode,
        @NotNull LocalDate startDate,
        LocalDate endDate,
        boolean isCurrent,
        String description
) {}
