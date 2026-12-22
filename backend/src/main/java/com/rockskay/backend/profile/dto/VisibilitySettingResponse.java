package com.rockskay.backend.profile.dto;

import com.rockskay.backend.profile.constants.ProfileSection;
import com.rockskay.backend.profile.constants.ProfileVisibility;

public record VisibilitySettingResponse(ProfileSection section, ProfileVisibility visibility) {}
