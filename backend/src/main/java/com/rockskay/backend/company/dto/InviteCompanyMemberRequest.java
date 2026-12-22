package com.rockskay.backend.company.dto;

import com.rockskay.backend.company.constants.CompanyMemberRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record InviteCompanyMemberRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        String email,

        @NotNull(message = "Member role is required")
        CompanyMemberRole memberRole
) {}
