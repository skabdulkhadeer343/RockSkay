package com.rockskay.backend.profile.dto;

import com.rockskay.backend.profile.constants.ProfileSection;
import com.rockskay.backend.profile.constants.ProfileVisibility;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record UpdatePrivacyRequest(@NotNull @Valid List<VisibilitySettingRequest> settings) {

    public record VisibilitySettingRequest(
            @NotNull ProfileSection section,
            @NotNull ProfileVisibility visibility
    ) {}
}
