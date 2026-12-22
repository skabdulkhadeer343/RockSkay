package com.rockskay.backend.company.service;

import com.rockskay.backend.auth.exception.ForbiddenException;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CompanyServiceTest {

    @Mock private CompanyRepository companyRepository;
    @Mock private CompanyMemberRepository companyMemberRepository;
    @Mock private UserService userService;

    private CompanyService companyService;

    private UUID recruiterId;
    private UUID regularUserId;
    private UUID companyId;
    private User recruiter;
    private User regularUser;
    private Company company;

    @BeforeEach
    void setUp() {
        companyService = new CompanyService(
                companyRepository,
                companyMemberRepository,
                userService,
                new CompanyMapper()
        );

        recruiterId = UUID.randomUUID();
        regularUserId = UUID.randomUUID();
        companyId = UUID.randomUUID();

        recruiter = User.builder()
                .id(recruiterId)
                .firstName("Recruiter")
                .lastName("One")
                .email("recruiter@example.com")
                .passwordHash("hash")
                .roles(Set.of(UserRole.ROLE_USER, UserRole.ROLE_RECRUITER))
                .build();

        regularUser = User.builder()
                .id(regularUserId)
                .firstName("Job")
                .lastName("Seeker")
                .email("seeker@example.com")
                .passwordHash("hash")
                .roles(Set.of(UserRole.ROLE_USER))
                .build();

        company = Company.builder()
                .id(companyId)
                .name("RockSkay Labs")
                .industry("Software")
                .build();
    }

    @Test
    void createCompany_rejectsNonRecruiterAndAllowsRecruiterAsOwner() {
        CreateCompanyRequest request = new CreateCompanyRequest(
                "RockSkay Labs", "https://rockskay.com", "Software", "Hiring platform", null
        );

        when(userService.findEntityById(regularUserId)).thenReturn(regularUser);
        assertThrows(ForbiddenException.class, () -> companyService.createCompany(regularUserId, request));
        verify(companyRepository, never()).save(any());

        when(userService.findEntityById(recruiterId)).thenReturn(recruiter);
        when(companyRepository.save(any(Company.class))).thenAnswer(inv -> {
            Company saved = inv.getArgument(0);
            saved.setId(companyId);
            return saved;
        });

        CompanyResponse response = companyService.createCompany(recruiterId, request);
        assertEquals("RockSkay Labs", response.name());
        verify(companyRepository).save(argThat(c ->
                c.getMembers().size() == 1
                        && c.getMembers().iterator().next().getMemberRole() == CompanyMemberRole.OWNER
                        && c.getMembers().iterator().next().getStatus() == CompanyMemberStatus.ACTIVE
        ));
    }

    @Test
    void requestToJoin_restoresPreviouslyRemovedMemberToPending() {
        CompanyMember removed = CompanyMember.builder()
                .id(UUID.randomUUID())
                .company(company)
                .user(recruiter)
                .memberRole(CompanyMemberRole.RECRUITER)
                .status(CompanyMemberStatus.REMOVED)
                .build();
        removed.softDelete(recruiterId);

        when(companyRepository.findByIdAndDeletedAtIsNull(companyId)).thenReturn(Optional.of(company));
        when(userService.findEntityById(recruiterId)).thenReturn(recruiter);
        when(companyMemberRepository.findByCompany_IdAndUser_Id(companyId, recruiterId))
                .thenReturn(Optional.of(removed));
        when(companyMemberRepository.save(any(CompanyMember.class))).thenAnswer(inv -> inv.getArgument(0));

        CompanyMemberResponse response = companyService.requestToJoin(recruiterId, companyId);

        assertEquals(CompanyMemberStatus.PENDING, response.status());
        assertFalse(removed.isDeleted());
    }

    @Test
    void inviteMember_preventsAdminFromAssigningAdminOrOwner() {
        CompanyMember adminMember = CompanyMember.builder()
                .id(UUID.randomUUID())
                .company(company)
                .user(recruiter)
                .memberRole(CompanyMemberRole.ADMIN)
                .status(CompanyMemberStatus.ACTIVE)
                .build();

        when(companyRepository.findByIdAndDeletedAtIsNull(companyId)).thenReturn(Optional.of(company));
        when(companyMemberRepository.findByCompany_IdAndUser_IdAndDeletedAtIsNull(companyId, recruiterId))
                .thenReturn(Optional.of(adminMember));

        assertThrows(ForbiddenException.class, () -> companyService.inviteMember(
                recruiterId,
                companyId,
                new InviteCompanyMemberRequest("other@example.com", CompanyMemberRole.ADMIN)
        ));
    }

    @Test
    void updateMemberRole_blocksDemotingLastActiveOwner() {
        UUID memberId = UUID.randomUUID();
        CompanyMember owner = CompanyMember.builder()
                .id(memberId)
                .company(company)
                .user(recruiter)
                .memberRole(CompanyMemberRole.OWNER)
                .status(CompanyMemberStatus.ACTIVE)
                .build();

        when(companyRepository.findByIdAndDeletedAtIsNull(companyId)).thenReturn(Optional.of(company));
        when(companyMemberRepository.findByCompany_IdAndUser_IdAndDeletedAtIsNull(companyId, recruiterId))
                .thenReturn(Optional.of(owner));
        when(companyMemberRepository.findByIdAndCompany_IdAndDeletedAtIsNull(memberId, companyId))
                .thenReturn(Optional.of(owner));
        when(companyMemberRepository.countByCompany_IdAndMemberRoleAndStatusAndDeletedAtIsNull(
                companyId, CompanyMemberRole.OWNER, CompanyMemberStatus.ACTIVE
        )).thenReturn(1L);

        assertThrows(ForbiddenException.class, () -> companyService.updateMemberRole(
                recruiterId,
                companyId,
                memberId,
                new UpdateCompanyMemberRoleRequest(CompanyMemberRole.ADMIN)
        ));
    }

    @Test
    void removeMember_allowsSelfLeaveAndBlocksRecruiterRemovingOthers() {
        UUID selfMemberId = UUID.randomUUID();
        UUID otherMemberId = UUID.randomUUID();

        CompanyMember actor = CompanyMember.builder()
                .id(selfMemberId)
                .company(company)
                .user(recruiter)
                .memberRole(CompanyMemberRole.RECRUITER)
                .status(CompanyMemberStatus.ACTIVE)
                .build();

        CompanyMember other = CompanyMember.builder()
                .id(otherMemberId)
                .company(company)
                .user(regularUser)
                .memberRole(CompanyMemberRole.RECRUITER)
                .status(CompanyMemberStatus.ACTIVE)
                .build();

        when(companyRepository.findByIdAndDeletedAtIsNull(companyId)).thenReturn(Optional.of(company));
        when(companyMemberRepository.findByCompany_IdAndUser_IdAndDeletedAtIsNull(companyId, recruiterId))
                .thenReturn(Optional.of(actor));
        when(companyMemberRepository.findByIdAndCompany_IdAndDeletedAtIsNull(otherMemberId, companyId))
                .thenReturn(Optional.of(other));
        when(companyMemberRepository.findByIdAndCompany_IdAndDeletedAtIsNull(selfMemberId, companyId))
                .thenReturn(Optional.of(actor));

        assertThrows(ForbiddenException.class,
                () -> companyService.removeMember(recruiterId, companyId, otherMemberId));

        companyService.removeMember(recruiterId, companyId, selfMemberId);
        assertEquals(CompanyMemberStatus.REMOVED, actor.getStatus());
        assertTrue(actor.isDeleted());
    }
}
