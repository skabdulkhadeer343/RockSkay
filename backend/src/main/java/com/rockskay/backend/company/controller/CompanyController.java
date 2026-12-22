package com.rockskay.backend.company.controller;

import com.rockskay.backend.common.constants.ApiEndpoints;
import com.rockskay.backend.common.dto.ApiResponse;
import com.rockskay.backend.common.dto.EmptyResponse;
import com.rockskay.backend.common.dto.PaginatedResponse;
import com.rockskay.backend.company.constants.CompanyMemberStatus;
import com.rockskay.backend.company.dto.*;
import com.rockskay.backend.company.service.CompanyService;
import com.rockskay.backend.infrastructure.security.user.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiEndpoints.COMPANIES)
public class CompanyController {

    private final CompanyService companyService;

    // =========================================================================
    // Companies
    // =========================================================================

    @PostMapping
    public ResponseEntity<ApiResponse<CompanyResponse>> createCompany(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody CreateCompanyRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(
                companyService.createCompany(userDetails.getUserId(), request),
                "Company created successfully."
        ));
    }

    @GetMapping
    public ResponseEntity<PaginatedResponse<CompanyResponse>> listCompanies(
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(companyService.listCompanies(q, pageable));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<List<CompanyResponse>>> getMyCompanies(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                companyService.getMyCompanies(userDetails.getUserId()),
                "Companies fetched successfully."
        ));
    }

    @GetMapping("/{companyId}")
    public ResponseEntity<ApiResponse<CompanyResponse>> getCompany(
            @PathVariable UUID companyId
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                companyService.getCompany(companyId),
                "Company fetched successfully."
        ));
    }

    @PatchMapping("/{companyId}")
    public ResponseEntity<ApiResponse<CompanyResponse>> updateCompany(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID companyId,
            @Valid @RequestBody UpdateCompanyRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                companyService.updateCompany(userDetails.getUserId(), companyId, request),
                "Company updated successfully."
        ));
    }

    @DeleteMapping("/{companyId}")
    public ResponseEntity<EmptyResponse> deleteCompany(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID companyId
    ) {
        companyService.deleteCompany(userDetails.getUserId(), companyId);
        return ResponseEntity.ok(EmptyResponse.of("Company deleted successfully."));
    }

    // =========================================================================
    // Company Members
    // =========================================================================

    @PostMapping("/{companyId}/join-requests")
    public ResponseEntity<ApiResponse<CompanyMemberResponse>> requestToJoin(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID companyId
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(
                companyService.requestToJoin(userDetails.getUserId(), companyId),
                "Join request submitted successfully."
        ));
    }

    @GetMapping("/{companyId}/members")
    public ResponseEntity<ApiResponse<List<CompanyMemberResponse>>> getMembers(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID companyId,
            @RequestParam(required = false) CompanyMemberStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                companyService.getMembers(userDetails.getUserId(), companyId, status),
                "Company members fetched successfully."
        ));
    }

    @PostMapping("/{companyId}/members")
    public ResponseEntity<ApiResponse<CompanyMemberResponse>> inviteMember(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID companyId,
            @Valid @RequestBody InviteCompanyMemberRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(
                companyService.inviteMember(userDetails.getUserId(), companyId, request),
                "Member added successfully."
        ));
    }

    @PatchMapping("/{companyId}/members/{memberId}/approve")
    public ResponseEntity<ApiResponse<CompanyMemberResponse>> approveMember(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID companyId,
            @PathVariable UUID memberId
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                companyService.approveMember(userDetails.getUserId(), companyId, memberId),
                "Member approved successfully."
        ));
    }

    @PatchMapping("/{companyId}/members/{memberId}/reject")
    public ResponseEntity<ApiResponse<CompanyMemberResponse>> rejectMember(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID companyId,
            @PathVariable UUID memberId
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                companyService.rejectMember(userDetails.getUserId(), companyId, memberId),
                "Member rejected successfully."
        ));
    }

    @PatchMapping("/{companyId}/members/{memberId}/role")
    public ResponseEntity<ApiResponse<CompanyMemberResponse>> updateMemberRole(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID companyId,
            @PathVariable UUID memberId,
            @Valid @RequestBody UpdateCompanyMemberRoleRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                companyService.updateMemberRole(userDetails.getUserId(), companyId, memberId, request),
                "Member role updated successfully."
        ));
    }

    @DeleteMapping("/{companyId}/members/{memberId}")
    public ResponseEntity<EmptyResponse> removeMember(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID companyId,
            @PathVariable UUID memberId
    ) {
        companyService.removeMember(userDetails.getUserId(), companyId, memberId);
        return ResponseEntity.ok(EmptyResponse.of("Member removed successfully."));
    }
}
