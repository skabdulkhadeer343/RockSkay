package com.rockskay.backend.profile.service;

import com.rockskay.backend.auth.exception.ForbiddenException;
import com.rockskay.backend.auth.exception.InvalidTokenException;
import com.rockskay.backend.common.util.HashUtil;
import com.rockskay.backend.infrastructure.config.AppProperties;
import com.rockskay.backend.infrastructure.redis.RedisKeys;
import com.rockskay.backend.infrastructure.redis.RedisService;
import com.rockskay.backend.infrastructure.storage.FileStorageService;
import com.rockskay.backend.job.repository.JobApplicationRepository;
import com.rockskay.backend.otp.constants.OtpChannel;
import com.rockskay.backend.otp.constants.OtpPurpose;
import com.rockskay.backend.otp.dto.OtpSendRequest;
import com.rockskay.backend.otp.dto.OtpVerifyRequest;
import com.rockskay.backend.otp.service.OtpService;
import com.rockskay.backend.profile.dto.ResumeDownloadTokenResponse;
import com.rockskay.backend.profile.dto.ResumeResponse;
import com.rockskay.backend.profile.entity.Profile;
import com.rockskay.backend.profile.entity.Resume;
import com.rockskay.backend.profile.entity.ResumeDownloadLog;
import com.rockskay.backend.profile.mapper.ProfileMapper;
import com.rockskay.backend.profile.repository.ProfileRepository;
import com.rockskay.backend.profile.repository.ResumeDownloadLogRepository;
import com.rockskay.backend.profile.repository.ResumeRepository;
import com.rockskay.backend.user.entity.User;
import com.rockskay.backend.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResumeServiceTest {

    @Mock private ResumeRepository resumeRepository;
    @Mock private ResumeDownloadLogRepository resumeDownloadLogRepository;
    @Mock private ProfileRepository profileRepository;
    @Mock private JobApplicationRepository jobApplicationRepository;
    @Mock private FileStorageService fileStorageService;
    @Mock private OtpService otpService;
    @Mock private RedisService redisService;
    @Mock private UserService userService;

    private ResumeService resumeService;

    private UUID ownerId;
    private UUID recruiterId;
    private UUID profileId;
    private UUID resumeId;
    private User owner;
    private User recruiter;
    private Profile profile;
    private Resume resume;

    @BeforeEach
    void setUp() {
        AppProperties appProperties = new AppProperties();
        appProperties.getStorage().setDownloadTokenTtl(Duration.ofSeconds(60));

        resumeService = new ResumeService(
                resumeRepository,
                resumeDownloadLogRepository,
                profileRepository,
                jobApplicationRepository,
                fileStorageService,
                otpService,
                redisService,
                userService,
                appProperties,
                new ProfileMapper()
        );

        ownerId = UUID.randomUUID();
        recruiterId = UUID.randomUUID();
        profileId = UUID.randomUUID();
        resumeId = UUID.randomUUID();

        owner = User.builder().id(ownerId).firstName("Jane").lastName("Doe").email("jane@ex.com").passwordHash("h").build();
        recruiter = User.builder().id(recruiterId).firstName("Sam").lastName("Rec").email("sam@co.com").passwordHash("h").build();
        profile = Profile.builder().id(profileId).user(owner).build();
        resume = Resume.builder()
                .id(resumeId)
                .profile(profile)
                .fileName("jane_resume.pdf")
                .fileUrl("stored-uuid.pdf")
                .fileSize(128L)
                .isPrimary(true)
                .build();
    }

    @Test
    void uploadResume_clearsPreviousPrimaryAndCleansUpFileOnFailure() {
        Resume oldPrimary = Resume.builder()
                .id(UUID.randomUUID())
                .profile(profile)
                .fileName("old.pdf")
                .fileUrl("old.pdf")
                .isPrimary(true)
                .build();
        MockMultipartFile file = new MockMultipartFile(
                "file", "../jane resume.pdf", "application/pdf", "%PDF-1.7".getBytes(StandardCharsets.UTF_8)
        );

        when(profileRepository.findByUser_IdAndDeletedAtIsNull(ownerId)).thenReturn(Optional.of(profile));
        when(fileStorageService.storePdf(file)).thenReturn("new-uuid.pdf");
        when(resumeRepository.findByProfile_IdAndDeletedAtIsNull(profileId)).thenReturn(List.of(oldPrimary));
        when(resumeRepository.save(any(Resume.class))).thenAnswer(inv -> inv.getArgument(0));

        ResumeResponse response = resumeService.uploadResume(ownerId, file, true);
        assertFalse(oldPrimary.isPrimary());
        assertEquals("jane_resume.pdf", response.fileName());
        assertEquals("new-uuid.pdf", response.fileUrl());

        when(resumeRepository.save(any(Resume.class))).thenThrow(new RuntimeException("DB down"));
        assertThrows(RuntimeException.class, () -> resumeService.uploadResume(ownerId, file, false));
        verify(fileStorageService).delete("new-uuid.pdf");
    }

    @Test
    void sendAndVerifyDownloadOtp_enforcesRecruiterAccessAndIssuesOneTimeToken() {
        when(resumeRepository.findByIdAndDeletedAtIsNull(resumeId)).thenReturn(Optional.of(resume));
        when(jobApplicationRepository.canRecruiterAccessResume(recruiterId, resumeId)).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> resumeService.sendDownloadOtp(recruiterId, resumeId));

        when(jobApplicationRepository.canRecruiterAccessResume(recruiterId, resumeId)).thenReturn(true);
        when(userService.findEntityById(recruiterId)).thenReturn(recruiter);

        resumeService.sendDownloadOtp(recruiterId, resumeId);
        verify(otpService).sendOtp(new OtpSendRequest(
                recruiterId.toString(),
                "sam@co.com",
                OtpPurpose.RESUME_DOWNLOAD,
                OtpChannel.EMAIL
        ));

        ResumeDownloadTokenResponse tokenRes = resumeService.verifyDownloadOtp(recruiterId, resumeId, "123456");
        verify(otpService).verifyOtp(new OtpVerifyRequest(
                recruiterId.toString(),
                OtpPurpose.RESUME_DOWNLOAD,
                OtpChannel.EMAIL,
                "123456"
        ));
        assertEquals(60, tokenRes.expiresInSeconds());
        assertTrue(tokenRes.downloadUrl().contains(tokenRes.downloadToken()));
        verify(redisService).set(
                eq(RedisKeys.resumeDownloadToken(HashUtil.sha256(tokenRes.downloadToken()))),
                eq(resumeId + ":" + recruiterId),
                eq(Duration.ofSeconds(60))
        );
    }

    @Test
    void downloadResume_allowsOwnerDirectlyAndConsumesTokenWithAuditLogForRecruiter() {
        when(resumeRepository.findByIdAndDeletedAtIsNull(resumeId)).thenReturn(Optional.of(resume));
        when(fileStorageService.loadAsResource("stored-uuid.pdf"))
                .thenReturn(new ByteArrayResource("%PDF-1.7".getBytes(StandardCharsets.UTF_8)));

        ResumeService.DownloadedResume ownerDownload = resumeService.downloadResume(ownerId, resumeId, null);
        assertEquals("jane_resume.pdf", ownerDownload.fileName());
        verify(resumeDownloadLogRepository, never()).save(any());

        assertThrows(ForbiddenException.class, () -> resumeService.downloadResume(recruiterId, resumeId, null));

        String rawToken = "one-time-token";
        String tokenKey = RedisKeys.resumeDownloadToken(HashUtil.sha256(rawToken));
        when(redisService.getAndDelete(tokenKey)).thenReturn(null);
        assertThrows(InvalidTokenException.class, () -> resumeService.downloadResume(recruiterId, resumeId, rawToken));

        when(redisService.getAndDelete(tokenKey)).thenReturn(resumeId + ":" + recruiterId);
        when(jobApplicationRepository.canRecruiterAccessResume(recruiterId, resumeId)).thenReturn(true);
        when(userService.findEntityById(recruiterId)).thenReturn(recruiter);

        ResumeService.DownloadedResume recruiterDownload = resumeService.downloadResume(recruiterId, resumeId, rawToken);
        assertEquals("jane_resume.pdf", recruiterDownload.fileName());
        verify(resumeDownloadLogRepository).save(any(ResumeDownloadLog.class));
    }

    @Test
    void getDownloadLogs_allowsOnlyOwner() {
        when(resumeRepository.findByIdAndDeletedAtIsNull(resumeId)).thenReturn(Optional.of(resume));
        assertThrows(ForbiddenException.class, () -> resumeService.getDownloadLogs(recruiterId, resumeId));

        when(resumeDownloadLogRepository.findByResume_IdOrderByDownloadedAtDesc(resumeId))
                .thenReturn(List.of(ResumeDownloadLog.builder()
                        .id(UUID.randomUUID())
                        .resume(resume)
                        .downloadedBy(recruiter)
                        .build()));

        assertEquals(1, resumeService.getDownloadLogs(ownerId, resumeId).size());
    }
}
