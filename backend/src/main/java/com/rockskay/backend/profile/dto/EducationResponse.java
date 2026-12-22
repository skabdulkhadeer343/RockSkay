package com.rockskay.backend.profile.dto;

import java.time.LocalDate;
import java.util.UUID;

public record EducationResponse(
        UUID id,
        String institutionName,
        String degree,
        String fieldOfStudy,
        LocalDate startDate,
        LocalDate endDate,
        boolean isOngoing,
        String grade,
        String description
) {}
