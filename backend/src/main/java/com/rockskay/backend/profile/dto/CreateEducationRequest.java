package com.rockskay.backend.profile.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateEducationRequest(
        @NotBlank @Size(max = 200) String institutionName,
        @Size(max = 150) String degree,
        @Size(max = 150) String fieldOfStudy,
        LocalDate startDate,
        LocalDate endDate,
        boolean isOngoing,
        @Size(max = 20) String grade,
        String description
) {}
