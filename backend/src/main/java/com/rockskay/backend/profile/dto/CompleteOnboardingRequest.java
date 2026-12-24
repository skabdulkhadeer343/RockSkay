package com.rockskay.backend.profile.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CompleteOnboardingRequest(
        @NotBlank(message = "Headline is required.")
        @Size(max = 220, message = "Headline must be 220 characters or fewer.")
        String headline,

        @NotBlank(message = "Location is required.")
        @Size(max = 150, message = "Location must be 150 characters or fewer.")
        String location,

        @Size(max = 2000, message = "Bio must be 2000 characters or fewer.")
        String bio,

        Boolean openToWork,

        @NotEmpty(message = "Please select at least one skill.")
        List<Long> skillIds
) {}
