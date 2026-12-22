package com.rockskay.backend.profile.dto;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(max = 220) String headline,
        String bio,
        @Size(max = 150) String location,
        @Size(max = 512) String profilePictureUrl,
        Boolean openToWork
) {}
