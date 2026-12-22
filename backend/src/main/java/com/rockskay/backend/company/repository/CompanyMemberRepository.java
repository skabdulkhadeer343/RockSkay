package com.rockskay.backend.company.repository;

import com.rockskay.backend.company.constants.CompanyMemberRole;
import com.rockskay.backend.company.constants.CompanyMemberStatus;
import com.rockskay.backend.company.entity.CompanyMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CompanyMemberRepository extends JpaRepository<CompanyMember, UUID> {
    Optional<CompanyMember> findByCompany_IdAndUser_Id(UUID companyId, UUID userId);
    Optional<CompanyMember> findByCompany_IdAndUser_IdAndDeletedAtIsNull(UUID companyId, UUID userId);
    Optional<CompanyMember> findByIdAndCompany_IdAndDeletedAtIsNull(UUID id, UUID companyId);
    List<CompanyMember> findByCompany_IdAndDeletedAtIsNull(UUID companyId);
    List<CompanyMember> findByCompany_IdAndStatusAndDeletedAtIsNull(UUID companyId, CompanyMemberStatus status);
    List<CompanyMember> findByUser_IdAndStatusAndDeletedAtIsNull(UUID userId, CompanyMemberStatus status);
    long countByCompany_IdAndMemberRoleAndStatusAndDeletedAtIsNull(
            UUID companyId,
            CompanyMemberRole memberRole,
            CompanyMemberStatus status
    );
}
