package com.rockskay.backend.company.mapper;

import com.rockskay.backend.company.dto.CompanyMemberResponse;
import com.rockskay.backend.company.dto.CompanyResponse;
import com.rockskay.backend.company.entity.Company;
import com.rockskay.backend.company.entity.CompanyMember;
import org.springframework.stereotype.Component;

@Component
public class CompanyMapper {

    public CompanyResponse toCompanyResponse(Company company) {
        return new CompanyResponse(
                company.getId(),
                company.getName(),
                company.getWebsite(),
                company.getIndustry(),
                company.getDescription(),
                company.getLogoUrl(),
                company.getCreatedAt()
        );
    }

    public CompanyMemberResponse toMemberResponse(CompanyMember member) {
        return new CompanyMemberResponse(
                member.getId(),
                member.getCompany().getId(),
                member.getUser().getId(),
                member.getUser().getFirstName(),
                member.getUser().getLastName(),
                member.getUser().getEmail(),
                member.getMemberRole(),
                member.getStatus()
        );
    }
}
