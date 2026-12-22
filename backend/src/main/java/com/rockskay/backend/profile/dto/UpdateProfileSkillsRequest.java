package com.rockskay.backend.profile.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record UpdateProfileSkillsRequest(@NotNull List<Long> skillIds) {}
