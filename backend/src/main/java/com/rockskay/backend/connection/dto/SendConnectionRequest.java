package com.rockskay.backend.connection.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record SendConnectionRequest(
        @NotNull(message = "Recipient user ID is required")
        UUID recipientUserId
) {}
