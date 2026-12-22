package com.rockskay.backend.company.dto;

import com.rockskay.backend.company.constants.CompanyMemberRole;
import jakarta.validation.constraints.NotNull;

public record UpdateCompanyMemberRoleRequest(
        @NotNull(message = "Member role is required")
        CompanyMemberRole memberRole
) {}
