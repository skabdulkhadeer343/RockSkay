package com.rockskay.backend.company.dto;

import java.time.Instant;
import java.util.UUID;

public record CompanyResponse(
        UUID id,
        String name,
        String website,
        String industry,
        String description,
        String logoUrl,
        Instant createdAt
) {}
