package com.rockskay.backend.profile.controller;

import com.rockskay.backend.common.constants.ApiEndpoints;
import com.rockskay.backend.common.dto.ApiResponse;
import com.rockskay.backend.common.dto.EmptyResponse;
import com.rockskay.backend.common.dto.PaginatedResponse;
import com.rockskay.backend.infrastructure.security.user.CustomUserDetails;
import com.rockskay.backend.profile.dto.*;
import com.rockskay.backend.profile.service.ProfileService;
import com.rockskay.backend.profile.service.ResumeParserService;
import com.rockskay.backend.profile.service.ResumeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiEndpoints.PROFILES)
public class ProfileController {

    private final ProfileService profileService;
    private final ResumeService resumeService;
    private final ResumeParserService resumeParserService;

    // =========================================================================
    // Profile
    // =========================================================================

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<ProfileResponse>> getMyProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.getMyProfile(userDetails.getUserId()),
                "Profile fetched successfully."
        ));
    }

    @PatchMapping("/me")
    public ResponseEntity<ApiResponse<ProfileResponse>> updateMyProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.updateMyProfile(userDetails.getUserId(), request),
                "Profile updated successfully."
        ));
    }

    @PostMapping("/me/onboarding/complete")
    public ResponseEntity<ApiResponse<ProfileResponse>> completeOnboarding(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody CompleteOnboardingRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.completeOnboarding(userDetails.getUserId(), request),
                "Onboarding completed successfully."
        ));
    }

    @GetMapping("/discover")
    public ResponseEntity<PaginatedResponse<DiscoverProfileResponse>> discoverProfiles(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 12) Pageable pageable
    ) {
        return ResponseEntity.ok(
                profileService.discoverProfiles(userDetails.getUserId(), q, pageable)
        );
    }

    @GetMapping("/{profileId}")
    public ResponseEntity<ApiResponse<ProfileResponse>> getProfileById(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID profileId
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.getProfileById(profileId, userDetails.getUserId()),
                "Profile fetched successfully."
        ));
    }

    // =========================================================================
    // Education
    // =========================================================================

    @GetMapping("/me/educations")
    public ResponseEntity<ApiResponse<List<EducationResponse>>> getEducations(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.getEducations(userDetails.getUserId()),
                "Educations fetched successfully."
        ));
    }

    @PostMapping("/me/educations")
    public ResponseEntity<ApiResponse<EducationResponse>> addEducation(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody CreateEducationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(
                profileService.addEducation(userDetails.getUserId(), request),
                "Education added successfully."
        ));
    }

    @GetMapping("/me/educations/{educationId}")
    public ResponseEntity<ApiResponse<EducationResponse>> getEducation(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID educationId
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.getEducation(userDetails.getUserId(), educationId),
                "Education fetched successfully."
        ));
    }

    @PatchMapping("/me/educations/{educationId}")
    public ResponseEntity<ApiResponse<EducationResponse>> updateEducation(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID educationId,
            @Valid @RequestBody UpdateEducationRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.updateEducation(userDetails.getUserId(), educationId, request),
                "Education updated successfully."
        ));
    }

    @DeleteMapping("/me/educations/{educationId}")
    public ResponseEntity<EmptyResponse> deleteEducation(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID educationId
    ) {
        profileService.deleteEducation(userDetails.getUserId(), educationId);
        return ResponseEntity.ok(EmptyResponse.of("Education deleted successfully."));
    }

    // =========================================================================
    // Experience
    // =========================================================================

    @GetMapping("/me/experiences")
    public ResponseEntity<ApiResponse<List<ExperienceResponse>>> getExperiences(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.getExperiences(userDetails.getUserId()),
                "Experiences fetched successfully."
        ));
    }

    @PostMapping("/me/experiences")
    public ResponseEntity<ApiResponse<ExperienceResponse>> addExperience(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody CreateExperienceRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(
                profileService.addExperience(userDetails.getUserId(), request),
                "Experience added successfully."
        ));
    }

    @GetMapping("/me/experiences/{experienceId}")
    public ResponseEntity<ApiResponse<ExperienceResponse>> getExperience(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID experienceId
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.getExperience(userDetails.getUserId(), experienceId),
                "Experience fetched successfully."
        ));
    }

    @PatchMapping("/me/experiences/{experienceId}")
    public ResponseEntity<ApiResponse<ExperienceResponse>> updateExperience(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID experienceId,
            @Valid @RequestBody UpdateExperienceRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.updateExperience(userDetails.getUserId(), experienceId, request),
                "Experience updated successfully."
        ));
    }

    @DeleteMapping("/me/experiences/{experienceId}")
    public ResponseEntity<EmptyResponse> deleteExperience(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID experienceId
    ) {
        profileService.deleteExperience(userDetails.getUserId(), experienceId);
        return ResponseEntity.ok(EmptyResponse.of("Experience deleted successfully."));
    }

    // =========================================================================
    // Skills
    // =========================================================================

    @GetMapping("/me/skills")
    public ResponseEntity<ApiResponse<ProfileSkillsResponse>> getSkills(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.getSkills(userDetails.getUserId()),
                "Skills fetched successfully."
        ));
    }

    @PutMapping("/me/skills")
    public ResponseEntity<ApiResponse<ProfileSkillsResponse>> updateSkills(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateProfileSkillsRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.updateSkills(userDetails.getUserId(), request),
                "Skills updated successfully."
        ));
    }

    // =========================================================================
    // Preferences
    // =========================================================================

    @GetMapping("/me/preferences")
    public ResponseEntity<ApiResponse<PreferencesResponse>> getPreferences(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.getPreferences(userDetails.getUserId()),
                "Preferences fetched successfully."
        ));
    }

    @PutMapping("/me/preferences")
    public ResponseEntity<ApiResponse<PreferencesResponse>> updatePreferences(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdatePreferencesRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.updatePreferences(userDetails.getUserId(), request),
                "Preferences updated successfully."
        ));
    }

    // =========================================================================
    // Privacy / Visibility
    // =========================================================================

    @GetMapping("/me/privacy")
    public ResponseEntity<ApiResponse<PrivacyResponse>> getPrivacy(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.getPrivacy(userDetails.getUserId()),
                "Privacy settings fetched successfully."
        ));
    }

    @PutMapping("/me/privacy")
    public ResponseEntity<ApiResponse<PrivacyResponse>> updatePrivacy(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdatePrivacyRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.updatePrivacy(userDetails.getUserId(), request),
                "Privacy settings updated successfully."
        ));
    }

    // =========================================================================
    // Resumes
    // =========================================================================

    @GetMapping("/me/resumes")
    public ResponseEntity<ApiResponse<List<ResumeResponse>>> getResumes(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.getResumes(userDetails.getUserId()),
                "Resumes fetched successfully."
        ));
    }

    @PostMapping("/me/resumes")
    public ResponseEntity<ApiResponse<ResumeResponse>> addResume(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody CreateResumeRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(
                profileService.addResume(userDetails.getUserId(), request),
                "Resume added successfully."
        ));
    }

    @PostMapping(value = "/me/resumes/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ResumeResponse>> uploadResume(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "false") boolean isPrimary
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(
                resumeService.uploadResume(userDetails.getUserId(), file, isPrimary),
                "Resume uploaded successfully."
        ));
    }

    @PostMapping(value = "/me/resumes/parse", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ParsedResumeResponse>> parseResume(
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                resumeParserService.parseResume(file),
                "Resume parsed successfully."
        ));
    }

    @GetMapping("/me/resumes/{resumeId}")
    public ResponseEntity<ApiResponse<ResumeResponse>> getResume(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID resumeId
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.getResume(userDetails.getUserId(), resumeId),
                "Resume fetched successfully."
        ));
    }

    @PatchMapping("/me/resumes/{resumeId}/primary")
    public ResponseEntity<ApiResponse<ResumeResponse>> setPrimaryResume(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID resumeId
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                profileService.setPrimaryResume(userDetails.getUserId(), resumeId),
                "Primary resume updated successfully."
        ));
    }

    @DeleteMapping("/me/resumes/{resumeId}")
    public ResponseEntity<EmptyResponse> deleteResume(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID resumeId
    ) {
        profileService.deleteResume(userDetails.getUserId(), resumeId);
        return ResponseEntity.ok(EmptyResponse.of("Resume deleted successfully."));
    }
}
