package com.rockskay.backend.connection.dto;

import com.rockskay.backend.connection.constants.ConnectionStatus;

import java.time.Instant;
import java.util.UUID;

public record ConnectionResponse(
        UUID id,
        UUID requesterUserId,
        String requesterFirstName,
        String requesterLastName,
        UUID recipientUserId,
        String recipientFirstName,
        String recipientLastName,
        ConnectionStatus status,
        Instant createdAt
) {}
