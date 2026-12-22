package com.rockskay.backend.profile.dto;

import java.util.List;

public record PrivacyResponse(List<VisibilitySettingResponse> settings) {}
