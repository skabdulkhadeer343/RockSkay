package com.rockskay.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record AccountDeleteVerifyRequest(
        @NotBlank(message = "OTP is required")
        String otp
) {}
