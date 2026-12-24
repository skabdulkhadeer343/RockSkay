package com.rockskay.backend.profile.dto;

import java.util.UUID;

public record DiscoverProfileResponse(
        UUID profileId,
        UUID userId,
        String firstName,
        String lastName,
        String headline,
        String location,
        String profilePictureUrl,
        String highlightLabel,
        boolean openToWork,
        String connectionState,
        UUID connectionId
) {}
