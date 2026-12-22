package com.rockskay.backend.company.dto;

import com.rockskay.backend.company.constants.CompanyMemberRole;
import com.rockskay.backend.company.constants.CompanyMemberStatus;

import java.util.UUID;

public record CompanyMemberResponse(
        UUID id,
        UUID companyId,
        UUID userId,
        String firstName,
        String lastName,
        String email,
        CompanyMemberRole memberRole,
        CompanyMemberStatus status
) {}
