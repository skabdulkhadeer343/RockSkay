package com.rockskay.backend.profile.service;

import com.rockskay.backend.common.exception.resource.ResourceNotFoundException;
import com.rockskay.backend.connection.repository.ConnectionRepository;
import com.rockskay.backend.profile.constants.OnboardingStatus;
import com.rockskay.backend.profile.constants.ProfileSection;
import com.rockskay.backend.profile.constants.ProfileVisibility;
import com.rockskay.backend.profile.dto.*;
import com.rockskay.backend.profile.entity.*;
import com.rockskay.backend.profile.mapper.ProfileMapper;
import com.rockskay.backend.profile.repository.*;
import com.rockskay.backend.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock private ProfileRepository profileRepository;
    @Mock private EducationRepository educationRepository;
    @Mock private ExperienceRepository experienceRepository;
    @Mock private SkillRepository skillRepository;
    @Mock private JobRoleRepository jobRoleRepository;
    @Mock private LocationRepository locationRepository;
    @Mock private ResumeRepository resumeRepository;
    @Mock private ConnectionRepository connectionRepository;

    private ProfileService profileService;

    private UUID userId;
    private UUID profileId;
    private User user;
    private Profile profile;

    @BeforeEach
    void setUp() {
        profileService = new ProfileService(
                profileRepository,
                educationRepository,
                experienceRepository,
                skillRepository,
                jobRoleRepository,
                locationRepository,
                resumeRepository,
                connectionRepository,
                new ProfileMapper()
        );

        userId = UUID.randomUUID();
        profileId = UUID.randomUUID();
        user = User.builder()
                .id(userId)
                .firstName("Jane")
                .lastName("Doe")
                .email("jane@example.com")
                .passwordHash("hash")
                .build();
        profile = Profile.builder()
                .id(profileId)
                .user(user)
                .headline("Backend Engineer")
                .bio("Java & Spring Boot")
                .location("Hyderabad, India")
                .profilePictureUrl("https://cdn.example.com/pic.png")
                .build();
    }

    @Test
    void createProfile_seedsAllEightSectionsWithPublicVisibility() {
        when(profileRepository.findByUser_IdAndDeletedAtIsNull(userId)).thenReturn(Optional.empty());
        when(profileRepository.save(any(Profile.class))).thenAnswer(inv -> inv.getArgument(0));

        Profile created = profileService.createProfile(user);

        assertEquals(ProfileSection.values().length, created.getVisibilitySettings().size());
        assertTrue(created.getVisibilitySettings().stream()
                .allMatch(vs -> vs.getVisibility() == ProfileVisibility.PUBLIC && vs.getProfile() == created));
    }

    @Test
    void updateMyProfile_updatesCompletionAndOnboardingStatus() {
        when(profileRepository.findByUser_IdAndDeletedAtIsNull(userId)).thenReturn(Optional.of(profile));
        when(educationRepository.findByProfile_IdAndDeletedAtIsNull(profileId)).thenReturn(List.of());
        when(experienceRepository.findByProfile_IdAndDeletedAtIsNull(profileId)).thenReturn(List.of());
        when(profileRepository.save(any(Profile.class))).thenAnswer(inv -> inv.getArgument(0));

        ProfileResponse response = profileService.updateMyProfile(
                userId,
                new UpdateProfileRequest("Senior Backend Engineer", null, null, null, true)
        );

        assertEquals("Senior Backend Engineer", response.headline());
        assertTrue(response.openToWork());
        assertEquals(41, response.completionPercentage());
        assertEquals(OnboardingStatus.IN_PROGRESS, response.onboardingStatus());
    }

    @Test
    void getProfileById_masksPrivateAndConnectionsOnlySectionsForOtherViewers() {
        profile.getVisibilitySettings().add(ProfileVisibilitySetting.builder()
                .id(ProfileVisibilitySetting.ProfileVisibilityId.builder()
                        .profileId(profileId).section(ProfileSection.HEADLINE).build())
                .profile(profile).visibility(ProfileVisibility.PUBLIC).build());
        profile.getVisibilitySettings().add(ProfileVisibilitySetting.builder()
                .id(ProfileVisibilitySetting.ProfileVisibilityId.builder()
                        .profileId(profileId).section(ProfileSection.BIO).build())
                .profile(profile).visibility(ProfileVisibility.PRIVATE).build());
        profile.getVisibilitySettings().add(ProfileVisibilitySetting.builder()
                .id(ProfileVisibilitySetting.ProfileVisibilityId.builder()
                        .profileId(profileId).section(ProfileSection.LOCATION).build())
                .profile(profile).visibility(ProfileVisibility.CONNECTIONS_ONLY).build());

        UUID strangerId = UUID.randomUUID();
        UUID connectedUserId = UUID.randomUUID();
        when(profileRepository.findByIdAndDeletedAtIsNull(profileId)).thenReturn(Optional.of(profile));
        when(connectionRepository.areConnected(userId, strangerId)).thenReturn(false);
        when(connectionRepository.areConnected(userId, connectedUserId)).thenReturn(true);

        ProfileResponse viewerResponse = profileService.getProfileById(profileId, strangerId);
        assertEquals("Backend Engineer", viewerResponse.headline());
        assertNull(viewerResponse.bio());
        assertNull(viewerResponse.location());

        ProfileResponse connectedResponse = profileService.getProfileById(profileId, connectedUserId);
        assertEquals("Backend Engineer", connectedResponse.headline());
        assertNull(connectedResponse.bio());
        assertEquals("Hyderabad, India", connectedResponse.location());

        ProfileResponse ownerResponse = profileService.getProfileById(profileId, userId);
        assertEquals("Java & Spring Boot", ownerResponse.bio());
        assertEquals("Hyderabad, India", ownerResponse.location());
    }

    @Test
    void updateSkills_diffUpdatesAndRejectsUnknownSkill() {
        Skill java = Skill.builder().id(1L).name("Java").category("Programming").isActive(true).build();
        Skill spring = Skill.builder().id(2L).name("Spring Boot").category("Framework").isActive(true).build();

        profile.getProfileSkills().add(ProfileSkill.builder()
                .id(ProfileSkill.ProfileSkillId.builder().profileId(profileId).skillId(1L).build())
                .profile(profile)
                .build());

        when(profileRepository.findByUser_IdAndDeletedAtIsNull(userId)).thenReturn(Optional.of(profile));
        when(skillRepository.findAllById(Set.of(1L, 2L))).thenReturn(List.of(java, spring));
        when(educationRepository.findByProfile_IdAndDeletedAtIsNull(profileId)).thenReturn(List.of());
        when(experienceRepository.findByProfile_IdAndDeletedAtIsNull(profileId)).thenReturn(List.of());
        when(profileRepository.save(any(Profile.class))).thenAnswer(inv -> inv.getArgument(0));

        ProfileSkillsResponse updated = profileService.updateSkills(
                userId,
                new UpdateProfileSkillsRequest(List.of(1L, 2L))
        );

        assertEquals(2, updated.skills().size());
        assertEquals(2, profile.getProfileSkills().size());

        when(skillRepository.findAllById(Set.of(999L))).thenReturn(List.of());
        assertThrows(ResourceNotFoundException.class,
                () -> profileService.updateSkills(userId, new UpdateProfileSkillsRequest(List.of(999L))));
    }

    @Test
    void addResume_clearsPreviousPrimaryWhenNewResumeIsPrimary() {
        Resume oldPrimary = Resume.builder()
                .id(UUID.randomUUID())
                .profile(profile)
                .fileName("old.pdf")
                .fileUrl("https://cdn.example.com/old.pdf")
                .isPrimary(true)
                .build();

        when(profileRepository.findByUser_IdAndDeletedAtIsNull(userId)).thenReturn(Optional.of(profile));
        when(resumeRepository.findByProfile_IdAndDeletedAtIsNull(profileId)).thenReturn(List.of(oldPrimary));
        when(resumeRepository.save(any(Resume.class))).thenAnswer(inv -> inv.getArgument(0));

        ResumeResponse saved = profileService.addResume(
                userId,
                new CreateResumeRequest("new.pdf", "https://cdn.example.com/new.pdf", 1024L, true)
        );

        assertFalse(oldPrimary.isPrimary());
        assertTrue(saved.isPrimary());
        assertEquals("new.pdf", saved.fileName());
    }

    @Test
    void completeOnboarding_setsStatusCompletedEvenWithOptionalFieldsEmpty() {
        Skill java = Skill.builder().id(1L).name("Java").category("Programming").isActive(true).build();
        profile.setBio(null);
        profile.setProfilePictureUrl(null);
        profile.setOnboardingStatus(OnboardingStatus.NOT_STARTED);

        when(profileRepository.findByUser_IdAndDeletedAtIsNull(userId)).thenReturn(Optional.of(profile));
        when(skillRepository.findAllById(Set.of(1L))).thenReturn(List.of(java));
        when(educationRepository.findByProfile_IdAndDeletedAtIsNull(profileId)).thenReturn(List.of());
        when(experienceRepository.findByProfile_IdAndDeletedAtIsNull(profileId)).thenReturn(List.of());
        when(profileRepository.save(any(Profile.class))).thenAnswer(inv -> inv.getArgument(0));

        ProfileResponse response = profileService.completeOnboarding(
                userId,
                new CompleteOnboardingRequest("Full Stack Developer", "Hyderabad, India", null, true, List.of(1L))
        );

        assertEquals(OnboardingStatus.COMPLETED, response.onboardingStatus());
        assertEquals("Full Stack Developer", response.headline());
        assertEquals("Hyderabad, India", response.location());
        assertTrue(response.openToWork());
        assertEquals(1, profile.getProfileSkills().size());
    }

    @Test
    void updateMyProfile_doesNotDowngradeCompletedOnboardingStatus() {
        profile.setOnboardingStatus(OnboardingStatus.COMPLETED);
        profile.setBio(null);
        when(profileRepository.findByUser_IdAndDeletedAtIsNull(userId)).thenReturn(Optional.of(profile));
        when(educationRepository.findByProfile_IdAndDeletedAtIsNull(profileId)).thenReturn(List.of());
        when(experienceRepository.findByProfile_IdAndDeletedAtIsNull(profileId)).thenReturn(List.of());
        when(profileRepository.save(any(Profile.class))).thenAnswer(inv -> inv.getArgument(0));

        ProfileResponse response = profileService.updateMyProfile(
                userId,
                new UpdateProfileRequest("Updated Headline", null, null, null, null)
        );

        assertEquals(OnboardingStatus.COMPLETED, response.onboardingStatus());
    }
}
