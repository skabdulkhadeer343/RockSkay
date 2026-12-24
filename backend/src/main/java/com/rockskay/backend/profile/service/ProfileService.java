package com.rockskay.backend.profile.service;

import com.rockskay.backend.common.dto.PaginatedResponse;
import com.rockskay.backend.common.exception.resource.ResourceNotFoundException;
import com.rockskay.backend.connection.constants.ConnectionStatus;
import com.rockskay.backend.connection.entity.Connection;
import com.rockskay.backend.connection.repository.ConnectionRepository;
import com.rockskay.backend.profile.constants.JobType;
import com.rockskay.backend.profile.constants.OnboardingStatus;
import com.rockskay.backend.profile.constants.ProfileSection;
import com.rockskay.backend.profile.constants.ProfileVisibility;
import com.rockskay.backend.profile.constants.WorkMode;
import com.rockskay.backend.profile.dto.*;
import com.rockskay.backend.profile.entity.*;
import com.rockskay.backend.profile.mapper.ProfileMapper;
import com.rockskay.backend.profile.repository.*;
import com.rockskay.backend.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final ProfileRepository profileRepository;
    private final EducationRepository educationRepository;
    private final ExperienceRepository experienceRepository;
    private final SkillRepository skillRepository;
    private final JobRoleRepository jobRoleRepository;
    private final LocationRepository locationRepository;
    private final ResumeRepository resumeRepository;
    private final ConnectionRepository connectionRepository;
    private final ProfileMapper profileMapper;

    // =========================================================================
    // Profile creation (called on user registration)
    // =========================================================================

    /**
     * Creates a Profile for a newly registered user and seeds all 8 section
     * visibility settings with PUBLIC. Called inside AuthService.register()
     * which is already @Transactional.
     */
    @Transactional
    public Profile createProfile(User user) {
        return profileRepository.findByUser_IdAndDeletedAtIsNull(user.getId())
                .orElseGet(() -> {
                    Profile profile = Profile.builder()
                            .user(user)
                            .build();

                    for (ProfileSection section : ProfileSection.values()) {
                        ProfileVisibilitySetting setting = ProfileVisibilitySetting.builder()
                                .id(ProfileVisibilitySetting.ProfileVisibilityId.builder()
                                        .section(section)
                                        .build())
                                .profile(profile)
                                .visibility(ProfileVisibility.PUBLIC)
                                .build();
                        profile.getVisibilitySettings().add(setting);
                    }

                    return profileRepository.save(profile);
                });
    }

    @Transactional
    public void softDeleteByUserId(UUID userId) {
        profileRepository.findByUser_IdAndDeletedAtIsNull(userId).ifPresent(profile -> {
            profile.softDelete(userId);
            profileRepository.save(profile);
        });
    }

    // =========================================================================
    // Profile — read / update
    // =========================================================================

    @Transactional(readOnly = true)
    public ProfileResponse getMyProfile(UUID userId) {
        Profile profile = findProfileByUserId(userId);
        return profileMapper.toProfileResponse(profile);
    }

    @Transactional
    public ProfileResponse updateMyProfile(UUID userId, UpdateProfileRequest req) {
        Profile profile = findProfileByUserId(userId);

        if (req.headline() != null) profile.setHeadline(req.headline());
        if (req.bio() != null) profile.setBio(req.bio());
        if (req.location() != null) profile.setLocation(req.location());
        if (req.profilePictureUrl() != null) profile.setProfilePictureUrl(req.profilePictureUrl());
        if (req.openToWork() != null) profile.setOpenToWork(req.openToWork());

        recalculateCompletion(profile);
        return profileMapper.toProfileResponse(profileRepository.save(profile));
    }

    @Transactional
    public ProfileResponse completeOnboarding(UUID userId, CompleteOnboardingRequest req) {
        Profile profile = findProfileByUserId(userId);

        profile.setHeadline(req.headline().trim());
        profile.setLocation(req.location().trim());
        if (req.bio() != null && !req.bio().isBlank()) {
            profile.setBio(req.bio().trim());
        }
        if (req.openToWork() != null) {
            profile.setOpenToWork(req.openToWork());
        }

        // Apply skills using the same validation/diff logic as updateSkills
        updateSkills(userId, new UpdateProfileSkillsRequest(req.skillIds()));

        recalculateCompletion(profile);
        profile.setOnboardingStatus(OnboardingStatus.COMPLETED);
        return profileMapper.toProfileResponse(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<DiscoverProfileResponse> discoverProfiles(
            UUID viewerUserId,
            String query,
            Pageable pageable
    ) {
        String normalizedQuery = query == null ? "" : query.trim();
        Page<Profile> page = profileRepository.findDiscoverableProfiles(viewerUserId, normalizedQuery, pageable);

        Map<UUID, Connection> sentPending = connectionRepository
                .findByRequester_IdAndStatusAndDeletedAtIsNull(viewerUserId, ConnectionStatus.PENDING)
                .stream()
                .collect(Collectors.toMap(c -> c.getRecipient().getId(), Function.identity(), (a, b) -> a));

        Map<UUID, Connection> receivedPending = connectionRepository
                .findByRecipient_IdAndStatusAndDeletedAtIsNull(viewerUserId, ConnectionStatus.PENDING)
                .stream()
                .collect(Collectors.toMap(c -> c.getRequester().getId(), Function.identity(), (a, b) -> a));

        Page<DiscoverProfileResponse> mapped = page.map(profile -> {
            UUID targetUserId = profile.getUser().getId();
            Map<ProfileSection, ProfileVisibility> visibilityMap = profile.getVisibilitySettings().stream()
                    .collect(Collectors.toMap(
                            vs -> vs.getId().getSection(),
                            ProfileVisibilitySetting::getVisibility,
                            (a, b) -> a
                    ));

            String highlight = resolveHighlightLabel(profile, visibilityMap);

            String connectionState = "NONE";
            UUID connectionId = null;
            if (sentPending.containsKey(targetUserId)) {
                connectionState = "PENDING_SENT";
                connectionId = sentPending.get(targetUserId).getId();
            } else if (receivedPending.containsKey(targetUserId)) {
                connectionState = "PENDING_RECEIVED";
                connectionId = receivedPending.get(targetUserId).getId();
            }

            return new DiscoverProfileResponse(
                    profile.getId(),
                    targetUserId,
                    profile.getUser().getFirstName(),
                    profile.getUser().getLastName(),
                    isVisibleToViewer(visibilityMap, ProfileSection.HEADLINE, false) ? profile.getHeadline() : null,
                    isVisibleToViewer(visibilityMap, ProfileSection.LOCATION, false) ? profile.getLocation() : null,
                    isVisibleToViewer(visibilityMap, ProfileSection.PROFILE_PICTURE, false) ? profile.getProfilePictureUrl() : null,
                    highlight,
                    profile.isOpenToWork(),
                    connectionState,
                    connectionId
            );
        });

        return PaginatedResponse.of(mapped, mapped.getContent());
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfileById(UUID profileId, UUID viewerUserId) {
        Profile profile = profileRepository.findByIdAndDeletedAtIsNull(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found."));

        if (profile.getUser().getId().equals(viewerUserId)) {
            return profileMapper.toProfileResponse(profile);
        }

        Map<ProfileSection, ProfileVisibility> visibilityMap = profile.getVisibilitySettings().stream()
                .collect(Collectors.toMap(
                        vs -> vs.getId().getSection(),
                        ProfileVisibilitySetting::getVisibility,
                        (a, b) -> a
                ));

        boolean isConnected = viewerUserId != null
                && connectionRepository.areConnected(profile.getUser().getId(), viewerUserId);

        return new ProfileResponse(
                profile.getId(),
                profile.getUser().getId(),
                profile.getUser().getFirstName(),
                profile.getUser().getLastName(),
                isVisibleToViewer(visibilityMap, ProfileSection.HEADLINE, isConnected) ? profile.getHeadline() : null,
                isVisibleToViewer(visibilityMap, ProfileSection.BIO, isConnected) ? profile.getBio() : null,
                isVisibleToViewer(visibilityMap, ProfileSection.LOCATION, isConnected) ? profile.getLocation() : null,
                isVisibleToViewer(visibilityMap, ProfileSection.PROFILE_PICTURE, isConnected) ? profile.getProfilePictureUrl() : null,
                profile.isOpenToWork(),
                profile.getCompletionPercentage(),
                profile.getOnboardingStatus()
        );
    }

    // =========================================================================
    // Education
    // =========================================================================

    @Transactional(readOnly = true)
    public List<EducationResponse> getEducations(UUID userId) {
        Profile profile = findProfileByUserId(userId);
        return educationRepository.findByProfile_IdAndDeletedAtIsNull(profile.getId())
                .stream()
                .map(profileMapper::toEducationResponse)
                .toList();
    }

    @Transactional
    public EducationResponse addEducation(UUID userId, CreateEducationRequest req) {
        Profile profile = findProfileByUserId(userId);

        Education education = Education.builder()
                .profile(profile)
                .institutionName(req.institutionName())
                .degree(req.degree())
                .fieldOfStudy(req.fieldOfStudy())
                .startDate(req.startDate())
                .endDate(req.endDate())
                .isOngoing(req.isOngoing())
                .grade(req.grade())
                .description(req.description())
                .build();

        Education saved = educationRepository.save(education);
        recalculateCompletion(profile);
        profileRepository.save(profile);
        return profileMapper.toEducationResponse(saved);
    }

    @Transactional(readOnly = true)
    public EducationResponse getEducation(UUID userId, UUID educationId) {
        Profile profile = findProfileByUserId(userId);
        Education education = educationRepository
                .findByIdAndProfile_IdAndDeletedAtIsNull(educationId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Education entry not found."));
        return profileMapper.toEducationResponse(education);
    }

    @Transactional
    public EducationResponse updateEducation(UUID userId, UUID educationId, UpdateEducationRequest req) {
        Profile profile = findProfileByUserId(userId);
        Education education = educationRepository
                .findByIdAndProfile_IdAndDeletedAtIsNull(educationId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Education entry not found."));

        if (req.institutionName() != null) education.setInstitutionName(req.institutionName());
        if (req.degree() != null) education.setDegree(req.degree());
        if (req.fieldOfStudy() != null) education.setFieldOfStudy(req.fieldOfStudy());
        if (req.startDate() != null) education.setStartDate(req.startDate());
        if (req.endDate() != null) education.setEndDate(req.endDate());
        if (req.isOngoing() != null) education.setOngoing(req.isOngoing());
        if (req.grade() != null) education.setGrade(req.grade());
        if (req.description() != null) education.setDescription(req.description());

        Education saved = educationRepository.save(education);
        recalculateCompletion(profile);
        profileRepository.save(profile);
        return profileMapper.toEducationResponse(saved);
    }

    @Transactional
    public void deleteEducation(UUID userId, UUID educationId) {
        Profile profile = findProfileByUserId(userId);
        Education education = educationRepository
                .findByIdAndProfile_IdAndDeletedAtIsNull(educationId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Education entry not found."));

        education.softDelete(userId);
        educationRepository.save(education);
        recalculateCompletion(profile);
        profileRepository.save(profile);
    }

    // =========================================================================
    // Experience
    // =========================================================================

    @Transactional(readOnly = true)
    public List<ExperienceResponse> getExperiences(UUID userId) {
        Profile profile = findProfileByUserId(userId);
        return experienceRepository.findByProfile_IdAndDeletedAtIsNull(profile.getId())
                .stream()
                .map(profileMapper::toExperienceResponse)
                .toList();
    }

    @Transactional
    public ExperienceResponse addExperience(UUID userId, CreateExperienceRequest req) {
        Profile profile = findProfileByUserId(userId);

        Experience experience = Experience.builder()
                .profile(profile)
                .companyName(req.companyName())
                .jobTitle(req.jobTitle())
                .location(req.location())
                .workMode(req.workMode())
                .startDate(req.startDate())
                .endDate(req.endDate())
                .isCurrent(req.isCurrent())
                .description(req.description())
                .build();

        Experience saved = experienceRepository.save(experience);
        recalculateCompletion(profile);
        profileRepository.save(profile);
        return profileMapper.toExperienceResponse(saved);
    }

    @Transactional(readOnly = true)
    public ExperienceResponse getExperience(UUID userId, UUID experienceId) {
        Profile profile = findProfileByUserId(userId);
        Experience experience = experienceRepository
                .findByIdAndProfile_IdAndDeletedAtIsNull(experienceId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Experience entry not found."));
        return profileMapper.toExperienceResponse(experience);
    }

    @Transactional
    public ExperienceResponse updateExperience(UUID userId, UUID experienceId, UpdateExperienceRequest req) {
        Profile profile = findProfileByUserId(userId);
        Experience experience = experienceRepository
                .findByIdAndProfile_IdAndDeletedAtIsNull(experienceId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Experience entry not found."));

        if (req.companyName() != null) experience.setCompanyName(req.companyName());
        if (req.jobTitle() != null) experience.setJobTitle(req.jobTitle());
        if (req.location() != null) experience.setLocation(req.location());
        if (req.workMode() != null) experience.setWorkMode(req.workMode());
        if (req.startDate() != null) experience.setStartDate(req.startDate());
        if (req.endDate() != null) experience.setEndDate(req.endDate());
        if (req.isCurrent() != null) experience.setCurrent(req.isCurrent());
        if (req.description() != null) experience.setDescription(req.description());

        Experience saved = experienceRepository.save(experience);
        recalculateCompletion(profile);
        profileRepository.save(profile);
        return profileMapper.toExperienceResponse(saved);
    }

    @Transactional
    public void deleteExperience(UUID userId, UUID experienceId) {
        Profile profile = findProfileByUserId(userId);
        Experience experience = experienceRepository
                .findByIdAndProfile_IdAndDeletedAtIsNull(experienceId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Experience entry not found."));

        experience.softDelete(userId);
        experienceRepository.save(experience);
        recalculateCompletion(profile);
        profileRepository.save(profile);
    }

    // =========================================================================
    // Skills
    // =========================================================================

    @Transactional(readOnly = true)
    public ProfileSkillsResponse getSkills(UUID userId) {
        Profile profile = findProfileByUserId(userId);
        List<Long> skillIds = profile.getProfileSkills().stream()
                .map(ps -> ps.getId().getSkillId())
                .toList();

        if (skillIds.isEmpty()) {
            return new ProfileSkillsResponse(List.of());
        }

        List<SkillResponse> skills = skillRepository.findAllById(skillIds).stream()
                .map(profileMapper::toSkillResponse)
                .toList();
        return new ProfileSkillsResponse(skills);
    }

    @Transactional
    public ProfileSkillsResponse updateSkills(UUID userId, UpdateProfileSkillsRequest req) {
        Profile profile = findProfileByUserId(userId);
        Set<Long> requestedIds = new LinkedHashSet<>(req.skillIds());

        Map<Long, Skill> skillsById = skillRepository.findAllById(requestedIds).stream()
                .filter(Skill::isActive)
                .collect(Collectors.toMap(Skill::getId, Function.identity()));

        for (Long id : requestedIds) {
            if (!skillsById.containsKey(id)) {
                throw new ResourceNotFoundException("Skill not found with id: " + id);
            }
        }

        profile.getProfileSkills().removeIf(ps -> !requestedIds.contains(ps.getId().getSkillId()));

        Set<Long> existingSkillIds = profile.getProfileSkills().stream()
                .map(ps -> ps.getId().getSkillId())
                .collect(Collectors.toSet());

        for (Long skillId : requestedIds) {
            if (!existingSkillIds.contains(skillId)) {
                ProfileSkill ps = ProfileSkill.builder()
                        .id(ProfileSkill.ProfileSkillId.builder()
                                .profileId(profile.getId())
                                .skillId(skillId)
                                .build())
                        .profile(profile)
                        .build();
                profile.getProfileSkills().add(ps);
            }
        }

        recalculateCompletion(profile);
        profileRepository.save(profile);

        List<SkillResponse> responses = requestedIds.stream()
                .map(skillsById::get)
                .map(profileMapper::toSkillResponse)
                .toList();
        return new ProfileSkillsResponse(responses);
    }

    // =========================================================================
    // Preferences
    // =========================================================================

    @Transactional(readOnly = true)
    public PreferencesResponse getPreferences(UUID userId) {
        Profile profile = findProfileByUserId(userId);

        Set<JobType> jobTypes = profile.getPreferredJobTypes()
                .stream().map(pjt -> pjt.getId().getJobType()).collect(Collectors.toSet());

        Set<WorkMode> workModes = profile.getPreferredWorkModes()
                .stream().map(pwm -> pwm.getId().getWorkMode()).collect(Collectors.toSet());

        List<Long> roleIds = profile.getPreferredRoles().stream()
                .map(pr -> pr.getId().getRoleId())
                .toList();
        List<JobRoleResponse> roles = roleIds.isEmpty()
                ? List.of()
                : jobRoleRepository.findAllById(roleIds).stream()
                        .map(profileMapper::toJobRoleResponse)
                        .toList();

        List<Long> locationIds = profile.getPreferredLocations().stream()
                .map(pl -> pl.getId().getLocationId())
                .toList();
        List<LocationResponse> locations = locationIds.isEmpty()
                ? List.of()
                : locationRepository.findAllById(locationIds).stream()
                        .map(profileMapper::toLocationResponse)
                        .toList();

        return new PreferencesResponse(jobTypes, workModes, roles, locations);
    }

    @Transactional
    public PreferencesResponse updatePreferences(UUID userId, UpdatePreferencesRequest req) {
        Profile profile = findProfileByUserId(userId);

        Set<Long> requestedRoleIds = new LinkedHashSet<>(req.roleIds());
        Set<Long> requestedLocationIds = new LinkedHashSet<>(req.locationIds());

        Map<Long, JobRole> rolesById = jobRoleRepository.findAllById(requestedRoleIds).stream()
                .filter(JobRole::isActive)
                .collect(Collectors.toMap(JobRole::getId, Function.identity()));
        for (Long id : requestedRoleIds) {
            if (!rolesById.containsKey(id)) {
                throw new ResourceNotFoundException("Job role not found with id: " + id);
            }
        }

        Map<Long, Location> locationsById = locationRepository.findAllById(requestedLocationIds).stream()
                .filter(Location::isActive)
                .collect(Collectors.toMap(Location::getId, Function.identity()));
        for (Long id : requestedLocationIds) {
            if (!locationsById.containsKey(id)) {
                throw new ResourceNotFoundException("Location not found with id: " + id);
            }
        }

        UUID profileId = profile.getId();

        // Diff-update job types
        profile.getPreferredJobTypes().removeIf(jt -> !req.jobTypes().contains(jt.getId().getJobType()));
        Set<JobType> existingJobTypes = profile.getPreferredJobTypes().stream()
                .map(jt -> jt.getId().getJobType()).collect(Collectors.toSet());
        req.jobTypes().stream()
                .filter(jt -> !existingJobTypes.contains(jt))
                .forEach(jt -> profile.getPreferredJobTypes().add(
                        ProfilePreferredJobType.builder()
                                .id(ProfilePreferredJobType.ProfilePreferredJobTypeId.builder()
                                        .profileId(profileId).jobType(jt).build())
                                .profile(profile)
                                .build()));

        // Diff-update work modes
        profile.getPreferredWorkModes().removeIf(wm -> !req.workModes().contains(wm.getId().getWorkMode()));
        Set<WorkMode> existingWorkModes = profile.getPreferredWorkModes().stream()
                .map(wm -> wm.getId().getWorkMode()).collect(Collectors.toSet());
        req.workModes().stream()
                .filter(wm -> !existingWorkModes.contains(wm))
                .forEach(wm -> profile.getPreferredWorkModes().add(
                        ProfilePreferredWorkMode.builder()
                                .id(ProfilePreferredWorkMode.ProfilePreferredWorkModeId.builder()
                                        .profileId(profileId).workMode(wm).build())
                                .profile(profile)
                                .build()));

        // Diff-update roles
        profile.getPreferredRoles().removeIf(pr -> !requestedRoleIds.contains(pr.getId().getRoleId()));
        Set<Long> existingRoleIds = profile.getPreferredRoles().stream()
                .map(pr -> pr.getId().getRoleId()).collect(Collectors.toSet());
        requestedRoleIds.stream()
                .filter(roleId -> !existingRoleIds.contains(roleId))
                .forEach(roleId -> profile.getPreferredRoles().add(
                        ProfilePreferredRole.builder()
                                .id(ProfilePreferredRole.ProfilePreferredRoleId.builder()
                                        .profileId(profileId).roleId(roleId).build())
                                .profile(profile)
                                .build()));

        // Diff-update locations
        profile.getPreferredLocations().removeIf(pl -> !requestedLocationIds.contains(pl.getId().getLocationId()));
        Set<Long> existingLocationIds = profile.getPreferredLocations().stream()
                .map(pl -> pl.getId().getLocationId()).collect(Collectors.toSet());
        requestedLocationIds.stream()
                .filter(locId -> !existingLocationIds.contains(locId))
                .forEach(locId -> profile.getPreferredLocations().add(
                        ProfilePreferredLocation.builder()
                                .id(ProfilePreferredLocation.ProfilePreferredLocationId.builder()
                                        .profileId(profileId).locationId(locId).build())
                                .profile(profile)
                                .build()));

        profileRepository.save(profile);

        return new PreferencesResponse(
                req.jobTypes(),
                req.workModes(),
                requestedRoleIds.stream().map(rolesById::get).map(profileMapper::toJobRoleResponse).toList(),
                requestedLocationIds.stream().map(locationsById::get).map(profileMapper::toLocationResponse).toList()
        );
    }

    // =========================================================================
    // Privacy / Visibility
    // =========================================================================

    @Transactional(readOnly = true)
    public PrivacyResponse getPrivacy(UUID userId) {
        Profile profile = findProfileByUserId(userId);
        List<VisibilitySettingResponse> settings = profile.getVisibilitySettings()
                .stream()
                .map(vs -> new VisibilitySettingResponse(vs.getId().getSection(), vs.getVisibility()))
                .toList();
        return new PrivacyResponse(settings);
    }

    @Transactional
    public PrivacyResponse updatePrivacy(UUID userId, UpdatePrivacyRequest req) {
        Profile profile = findProfileByUserId(userId);

        Map<ProfileSection, ProfileVisibilitySetting> settingsBySection = profile.getVisibilitySettings()
                .stream()
                .collect(Collectors.toMap(vs -> vs.getId().getSection(), Function.identity()));

        req.settings().forEach(s -> {
            ProfileVisibilitySetting setting = settingsBySection.get(s.section());
            if (setting != null) {
                setting.setVisibility(s.visibility());
            } else {
                profile.getVisibilitySettings().add(ProfileVisibilitySetting.builder()
                        .id(ProfileVisibilitySetting.ProfileVisibilityId.builder()
                                .profileId(profile.getId())
                                .section(s.section())
                                .build())
                        .profile(profile)
                        .visibility(s.visibility())
                        .build());
            }
        });

        profileRepository.save(profile);
        return getPrivacy(userId);
    }

    // =========================================================================
    // Resumes
    // =========================================================================

    @Transactional(readOnly = true)
    public List<ResumeResponse> getResumes(UUID userId) {
        Profile profile = findProfileByUserId(userId);
        return resumeRepository.findByProfile_IdAndDeletedAtIsNull(profile.getId())
                .stream()
                .map(profileMapper::toResumeResponse)
                .toList();
    }

    @Transactional
    public ResumeResponse addResume(UUID userId, CreateResumeRequest req) {
        Profile profile = findProfileByUserId(userId);

        if (req.isPrimary()) {
            clearPrimaryResume(profile.getId());
        }

        Resume resume = Resume.builder()
                .profile(profile)
                .fileName(req.fileName())
                .fileUrl(req.fileUrl())
                .fileSize(req.fileSize())
                .isPrimary(req.isPrimary())
                .build();

        return profileMapper.toResumeResponse(resumeRepository.save(resume));
    }

    @Transactional(readOnly = true)
    public ResumeResponse getResume(UUID userId, UUID resumeId) {
        Profile profile = findProfileByUserId(userId);
        Resume resume = resumeRepository
                .findByIdAndProfile_IdAndDeletedAtIsNull(resumeId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found."));
        return profileMapper.toResumeResponse(resume);
    }

    @Transactional
    public ResumeResponse setPrimaryResume(UUID userId, UUID resumeId) {
        Profile profile = findProfileByUserId(userId);
        Resume resume = resumeRepository
                .findByIdAndProfile_IdAndDeletedAtIsNull(resumeId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found."));

        clearPrimaryResume(profile.getId());
        resume.setPrimary(true);
        return profileMapper.toResumeResponse(resumeRepository.save(resume));
    }

    @Transactional
    public void deleteResume(UUID userId, UUID resumeId) {
        Profile profile = findProfileByUserId(userId);
        Resume resume = resumeRepository
                .findByIdAndProfile_IdAndDeletedAtIsNull(resumeId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found."));
        resume.softDelete(userId);
        resumeRepository.save(resume);
    }

    // =========================================================================
    // Master Metadata Lookup
    // =========================================================================

    @Transactional(readOnly = true)
    public List<SkillResponse> searchSkills(String query) {
        List<Skill> skills = (query == null || query.isBlank())
                ? skillRepository.findByIsActiveTrue()
                : skillRepository.findByIsActiveTrueAndNameContainingIgnoreCase(query.trim());
        return skills.stream().map(profileMapper::toSkillResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<JobRoleResponse> searchJobRoles(String query) {
        List<JobRole> roles = (query == null || query.isBlank())
                ? jobRoleRepository.findByIsActiveTrue()
                : jobRoleRepository.findByIsActiveTrueAndNameContainingIgnoreCase(query.trim());
        return roles.stream().map(profileMapper::toJobRoleResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<LocationResponse> searchLocations(String query) {
        List<Location> locations = (query == null || query.isBlank())
                ? locationRepository.findByIsActiveTrue()
                : locationRepository.findByIsActiveTrueAndDisplayNameContainingIgnoreCase(query.trim());
        return locations.stream().map(profileMapper::toLocationResponse).toList();
    }

    // =========================================================================
    // Internal helpers
    // =========================================================================

    private Profile findProfileByUserId(UUID userId) {
        return profileRepository.findByUser_IdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found."));
    }

    private void clearPrimaryResume(UUID profileId) {
        List<Resume> existing = resumeRepository.findByProfile_IdAndDeletedAtIsNull(profileId);
        for (Resume r : existing) {
            if (r.isPrimary()) {
                r.setPrimary(false);
                resumeRepository.save(r);
            }
        }
    }

    private String resolveHighlightLabel(
            Profile profile,
            Map<ProfileSection, ProfileVisibility> visibilityMap
    ) {
        if (isVisibleToViewer(visibilityMap, ProfileSection.EXPERIENCE, false)) {
            Optional<Experience> exp = profile.getExperiences().stream()
                    .filter(e -> !e.isDeleted())
                    .sorted(Comparator
                            .comparing(Experience::isCurrent).reversed()
                            .thenComparing(Experience::getStartDate, Comparator.nullsLast(Comparator.reverseOrder())))
                    .findFirst();
            if (exp.isPresent()) {
                return "Works at " + exp.get().getCompanyName();
            }
        }
        if (isVisibleToViewer(visibilityMap, ProfileSection.EDUCATION, false)) {
            Optional<Education> edu = profile.getEducations().stream()
                    .filter(e -> !e.isDeleted())
                    .sorted(Comparator
                            .comparing(Education::isOngoing).reversed()
                            .thenComparing(Education::getStartDate, Comparator.nullsLast(Comparator.reverseOrder())))
                    .findFirst();
            if (edu.isPresent()) {
                return "Student at " + edu.get().getInstitutionName();
            }
        }
        return null;
    }

    private boolean isVisibleToViewer(
            Map<ProfileSection, ProfileVisibility> visibilityMap,
            ProfileSection section,
            boolean isConnected
    ) {
        ProfileVisibility visibility = visibilityMap.getOrDefault(section, ProfileVisibility.PUBLIC);
        return switch (visibility) {
            case PUBLIC -> true;
            case CONNECTIONS_ONLY -> isConnected;
            case PRIVATE -> false;
        };
    }

    /**
     * Recalculates the profile's completionPercentage and onboardingStatus.
     *
     * Section weights (total possible = 85):
     *   headline            10
     *   bio                 10
     *   location             5
     *   profilePictureUrl   10
     *   educations > 0      15
     *   experiences > 0     20
     *   skills > 0          15
     *
     * Scaled to 0-100: Math.round(score / 85.0 * 100).
     * openToWork is user preference, NOT a completion indicator.
     */
    private void recalculateCompletion(Profile profile) {
        int score = 0;

        if (profile.getHeadline() != null && !profile.getHeadline().isBlank()) score += 10;
        if (profile.getBio() != null && !profile.getBio().isBlank()) score += 10;
        if (profile.getLocation() != null && !profile.getLocation().isBlank()) score += 5;
        if (profile.getProfilePictureUrl() != null && !profile.getProfilePictureUrl().isBlank()) score += 10;

        long educationCount = educationRepository
                .findByProfile_IdAndDeletedAtIsNull(profile.getId()).size();
        if (educationCount > 0) score += 15;

        long experienceCount = experienceRepository
                .findByProfile_IdAndDeletedAtIsNull(profile.getId()).size();
        if (experienceCount > 0) score += 20;

        if (!profile.getProfileSkills().isEmpty()) score += 15;

        int percentage = Math.min((int) Math.round(score / 85.0 * 100), 100);
        profile.setCompletionPercentage((short) percentage);

        if (profile.getOnboardingStatus() == OnboardingStatus.COMPLETED) {
            return;
        }
        if (percentage == 0) {
            profile.setOnboardingStatus(OnboardingStatus.NOT_STARTED);
        } else if (percentage < 100) {
            profile.setOnboardingStatus(OnboardingStatus.IN_PROGRESS);
        } else {
            profile.setOnboardingStatus(OnboardingStatus.COMPLETED);
        }
    }
}
