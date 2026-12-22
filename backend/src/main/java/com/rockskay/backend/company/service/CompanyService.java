package com.rockskay.backend.company.service;

import com.rockskay.backend.auth.exception.ForbiddenException;
import com.rockskay.backend.common.dto.PaginatedResponse;
import com.rockskay.backend.common.exception.resource.DuplicateResourceException;
import com.rockskay.backend.common.exception.resource.ResourceNotFoundException;
import com.rockskay.backend.common.util.EmailUtil;
import com.rockskay.backend.company.constants.CompanyMemberRole;
import com.rockskay.backend.company.constants.CompanyMemberStatus;
import com.rockskay.backend.company.dto.*;
import com.rockskay.backend.company.entity.Company;
import com.rockskay.backend.company.entity.CompanyMember;
import com.rockskay.backend.company.mapper.CompanyMapper;
import com.rockskay.backend.company.repository.CompanyMemberRepository;
import com.rockskay.backend.company.repository.CompanyRepository;
import com.rockskay.backend.user.constants.UserRole;
import com.rockskay.backend.user.entity.User;
import com.rockskay.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final CompanyMemberRepository companyMemberRepository;
    private final UserService userService;
    private final CompanyMapper companyMapper;

    // =========================================================================
    // Company CRUD
    // =========================================================================

    @Transactional
    public CompanyResponse createCompany(UUID userId, CreateCompanyRequest req) {
        User creator = userService.findEntityById(userId);
        requireRecruiterOrAdmin(creator, "Only recruiters can create a company.");

        Company company = Company.builder()
                .name(req.name().trim())
                .website(req.website())
                .industry(req.industry())
                .description(req.description())
                .logoUrl(req.logoUrl())
                .build();

        CompanyMember owner = CompanyMember.builder()
                .company(company)
                .user(creator)
                .memberRole(CompanyMemberRole.OWNER)
                .status(CompanyMemberStatus.ACTIVE)
                .build();
        company.getMembers().add(owner);

        return companyMapper.toCompanyResponse(companyRepository.save(company));
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<CompanyResponse> listCompanies(String query, Pageable pageable) {
        Page<Company> companies = (query == null || query.isBlank())
                ? companyRepository.findByDeletedAtIsNull(pageable)
                : companyRepository.findByDeletedAtIsNullAndNameContainingIgnoreCase(query.trim(), pageable);

        Page<CompanyResponse> mapped = companies.map(companyMapper::toCompanyResponse);
        return PaginatedResponse.of(mapped, mapped.getContent());
    }

    @Transactional(readOnly = true)
    public CompanyResponse getCompany(UUID companyId) {
        return companyMapper.toCompanyResponse(findActiveCompany(companyId));
    }

    @Transactional(readOnly = true)
    public List<CompanyResponse> getMyCompanies(UUID userId) {
        return companyMemberRepository
                .findByUser_IdAndStatusAndDeletedAtIsNull(userId, CompanyMemberStatus.ACTIVE)
                .stream()
                .map(CompanyMember::getCompany)
                .filter(c -> !c.isDeleted())
                .map(companyMapper::toCompanyResponse)
                .toList();
    }

    @Transactional
    public CompanyResponse updateCompany(UUID actorUserId, UUID companyId, UpdateCompanyRequest req) {
        Company company = findActiveCompany(companyId);
        requireActiveRole(companyId, actorUserId, CompanyMemberRole.OWNER, CompanyMemberRole.ADMIN);

        if (req.name() != null && !req.name().isBlank()) company.setName(req.name().trim());
        if (req.website() != null) company.setWebsite(req.website());
        if (req.industry() != null) company.setIndustry(req.industry());
        if (req.description() != null) company.setDescription(req.description());
        if (req.logoUrl() != null) company.setLogoUrl(req.logoUrl());

        return companyMapper.toCompanyResponse(companyRepository.save(company));
    }

    @Transactional
    public void deleteCompany(UUID actorUserId, UUID companyId) {
        Company company = findActiveCompany(companyId);
        requireActiveRole(companyId, actorUserId, CompanyMemberRole.OWNER);

        company.softDelete(actorUserId);
        List<CompanyMember> members = companyMemberRepository.findByCompany_IdAndDeletedAtIsNull(companyId);
        for (CompanyMember member : members) {
            member.setStatus(CompanyMemberStatus.REMOVED);
            member.softDelete(actorUserId);
        }
        companyRepository.save(company);
    }

    // =========================================================================
    // Membership Management
    // =========================================================================

    @Transactional
    public CompanyMemberResponse requestToJoin(UUID userId, UUID companyId) {
        Company company = findActiveCompany(companyId);
        User user = userService.findEntityById(userId);
        requireRecruiterOrAdmin(user, "Only recruiters can join a company.");

        Optional<CompanyMember> existingOpt = companyMemberRepository.findByCompany_IdAndUser_Id(companyId, userId);
        if (existingOpt.isPresent()) {
            CompanyMember existing = existingOpt.get();
            if (!existing.isDeleted() && existing.getStatus() == CompanyMemberStatus.ACTIVE) {
                throw new DuplicateResourceException("You are already an active member of this company.");
            }
            if (!existing.isDeleted() && existing.getStatus() == CompanyMemberStatus.PENDING) {
                throw new DuplicateResourceException("Your join request is already pending.");
            }
            existing.restore();
            existing.setMemberRole(CompanyMemberRole.RECRUITER);
            existing.setStatus(CompanyMemberStatus.PENDING);
            return companyMapper.toMemberResponse(companyMemberRepository.save(existing));
        }

        CompanyMember member = CompanyMember.builder()
                .company(company)
                .user(user)
                .memberRole(CompanyMemberRole.RECRUITER)
                .status(CompanyMemberStatus.PENDING)
                .build();
        return companyMapper.toMemberResponse(companyMemberRepository.save(member));
    }

    @Transactional
    public CompanyMemberResponse inviteMember(UUID actorUserId, UUID companyId, InviteCompanyMemberRequest req) {
        Company company = findActiveCompany(companyId);
        CompanyMember actor = requireActiveRole(companyId, actorUserId, CompanyMemberRole.OWNER, CompanyMemberRole.ADMIN);

        if (actor.getMemberRole() == CompanyMemberRole.ADMIN && req.memberRole() != CompanyMemberRole.RECRUITER) {
            throw new ForbiddenException("Only company owners can assign ADMIN or OWNER roles.");
        }

        User target = userService.findByEmail(EmailUtil.normalize(req.email()));
        requireRecruiterOrAdmin(target, "Invited user must have a recruiter account.");

        Optional<CompanyMember> existingOpt = companyMemberRepository.findByCompany_IdAndUser_Id(companyId, target.getId());
        if (existingOpt.isPresent()) {
            CompanyMember existing = existingOpt.get();
            if (!existing.isDeleted() && existing.getStatus() == CompanyMemberStatus.ACTIVE) {
                throw new DuplicateResourceException("User is already an active member of this company.");
            }
            if (!existing.isDeleted() && existing.getStatus() == CompanyMemberStatus.PENDING) {
                existing.setMemberRole(req.memberRole());
                existing.setStatus(CompanyMemberStatus.ACTIVE);
                return companyMapper.toMemberResponse(companyMemberRepository.save(existing));
            }
            existing.restore();
            existing.setMemberRole(req.memberRole());
            existing.setStatus(CompanyMemberStatus.ACTIVE);
            return companyMapper.toMemberResponse(companyMemberRepository.save(existing));
        }

        CompanyMember member = CompanyMember.builder()
                .company(company)
                .user(target)
                .memberRole(req.memberRole())
                .status(CompanyMemberStatus.ACTIVE)
                .build();
        return companyMapper.toMemberResponse(companyMemberRepository.save(member));
    }

    @Transactional(readOnly = true)
    public List<CompanyMemberResponse> getMembers(UUID actorUserId, UUID companyId, CompanyMemberStatus status) {
        findActiveCompany(companyId);
        requireActiveRole(
                companyId,
                actorUserId,
                CompanyMemberRole.OWNER,
                CompanyMemberRole.ADMIN,
                CompanyMemberRole.RECRUITER
        );

        List<CompanyMember> members = (status == null)
                ? companyMemberRepository.findByCompany_IdAndDeletedAtIsNull(companyId)
                : companyMemberRepository.findByCompany_IdAndStatusAndDeletedAtIsNull(companyId, status);

        return members.stream().map(companyMapper::toMemberResponse).toList();
    }

    @Transactional
    public CompanyMemberResponse approveMember(UUID actorUserId, UUID companyId, UUID memberId) {
        findActiveCompany(companyId);
        requireActiveRole(companyId, actorUserId, CompanyMemberRole.OWNER, CompanyMemberRole.ADMIN);

        CompanyMember target = findActiveCompanyMember(companyId, memberId);
        if (target.getStatus() != CompanyMemberStatus.PENDING) {
            throw new ForbiddenException("Only pending membership requests can be approved.");
        }

        target.setStatus(CompanyMemberStatus.ACTIVE);
        return companyMapper.toMemberResponse(companyMemberRepository.save(target));
    }

    @Transactional
    public CompanyMemberResponse rejectMember(UUID actorUserId, UUID companyId, UUID memberId) {
        findActiveCompany(companyId);
        requireActiveRole(companyId, actorUserId, CompanyMemberRole.OWNER, CompanyMemberRole.ADMIN);

        CompanyMember target = findActiveCompanyMember(companyId, memberId);
        if (target.getStatus() != CompanyMemberStatus.PENDING) {
            throw new ForbiddenException("Only pending membership requests can be rejected.");
        }

        target.setStatus(CompanyMemberStatus.REJECTED);
        target.softDelete(actorUserId);
        return companyMapper.toMemberResponse(companyMemberRepository.save(target));
    }

    @Transactional
    public CompanyMemberResponse updateMemberRole(
            UUID actorUserId,
            UUID companyId,
            UUID memberId,
            UpdateCompanyMemberRoleRequest req
    ) {
        findActiveCompany(companyId);
        requireActiveRole(companyId, actorUserId, CompanyMemberRole.OWNER);

        CompanyMember target = findActiveCompanyMember(companyId, memberId);
        if (target.getStatus() != CompanyMemberStatus.ACTIVE) {
            throw new ForbiddenException("Can only change roles of active members.");
        }

        if (target.getMemberRole() == CompanyMemberRole.OWNER && req.memberRole() != CompanyMemberRole.OWNER) {
            ensureAnotherActiveOwnerExists(companyId);
        }

        target.setMemberRole(req.memberRole());
        return companyMapper.toMemberResponse(companyMemberRepository.save(target));
    }

    @Transactional
    public void removeMember(UUID actorUserId, UUID companyId, UUID memberId) {
        findActiveCompany(companyId);
        CompanyMember actor = requireActiveRole(
                companyId,
                actorUserId,
                CompanyMemberRole.OWNER,
                CompanyMemberRole.ADMIN,
                CompanyMemberRole.RECRUITER
        );
        CompanyMember target = findActiveCompanyMember(companyId, memberId);
        boolean isSelfRemoval = target.getUser().getId().equals(actorUserId);

        if (!isSelfRemoval) {
            if (actor.getMemberRole() == CompanyMemberRole.RECRUITER) {
                throw new ForbiddenException("Recruiters cannot remove other members.");
            }
            if (actor.getMemberRole() == CompanyMemberRole.ADMIN && target.getMemberRole() != CompanyMemberRole.RECRUITER) {
                throw new ForbiddenException("Admins can only remove recruiter members.");
            }
        }

        if (target.getMemberRole() == CompanyMemberRole.OWNER && target.getStatus() == CompanyMemberStatus.ACTIVE) {
            ensureAnotherActiveOwnerExists(companyId);
        }

        target.setStatus(CompanyMemberStatus.REMOVED);
        target.softDelete(actorUserId);
        companyMemberRepository.save(target);
    }

    // =========================================================================
    // Internal Helpers
    // =========================================================================

    private Company findActiveCompany(UUID companyId) {
        return companyRepository.findByIdAndDeletedAtIsNull(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found."));
    }

    private CompanyMember findActiveCompanyMember(UUID companyId, UUID memberId) {
        return companyMemberRepository.findByIdAndCompany_IdAndDeletedAtIsNull(memberId, companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company member not found."));
    }

    private CompanyMember requireActiveRole(UUID companyId, UUID userId, CompanyMemberRole... allowedRoles) {
        CompanyMember member = companyMemberRepository
                .findByCompany_IdAndUser_IdAndDeletedAtIsNull(companyId, userId)
                .orElseThrow(() -> new ForbiddenException("You are not a member of this company."));

        if (member.getStatus() != CompanyMemberStatus.ACTIVE) {
            throw new ForbiddenException("Your company membership is not active.");
        }

        for (CompanyMemberRole role : allowedRoles) {
            if (member.getMemberRole() == role) {
                return member;
            }
        }
        throw new ForbiddenException("Insufficient company permissions for this action.");
    }

    private void requireRecruiterOrAdmin(User user, String message) {
        boolean allowed = user.getRoles().contains(UserRole.ROLE_RECRUITER)
                || user.getRoles().contains(UserRole.ROLE_ADMIN);
        if (!allowed) {
            throw new ForbiddenException(message);
        }
    }

    private void ensureAnotherActiveOwnerExists(UUID companyId) {
        long activeOwners = companyMemberRepository.countByCompany_IdAndMemberRoleAndStatusAndDeletedAtIsNull(
                companyId,
                CompanyMemberRole.OWNER,
                CompanyMemberStatus.ACTIVE
        );
        if (activeOwners <= 1) {
            throw new ForbiddenException("Company must have at least one active owner.");
        }
    }
}
