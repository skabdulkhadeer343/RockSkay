package com.rockskay.backend.profile.dto;

import com.rockskay.backend.profile.constants.OnboardingStatus;

import java.util.UUID;

public record ProfileResponse(
        UUID id,
        UUID userId,
        String firstName,
        String lastName,
        String headline,
        String bio,
        String location,
        String profilePictureUrl,
        boolean openToWork,
        short completionPercentage,
        OnboardingStatus onboardingStatus
) {}
