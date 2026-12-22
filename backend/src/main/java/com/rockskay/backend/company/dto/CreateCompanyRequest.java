package com.rockskay.backend.company.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCompanyRequest(
        @NotBlank(message = "Company name is required")
        @Size(max = 200)
        String name,

        @Size(max = 512)
        String website,

        @Size(max = 100)
        String industry,

        String description,

        @Size(max = 512)
        String logoUrl
) {}
