package com.rockskay.backend.profile.service;

import com.rockskay.backend.auth.exception.ForbiddenException;
import com.rockskay.backend.auth.exception.InvalidTokenException;
import com.rockskay.backend.common.constants.ApiEndpoints;
import com.rockskay.backend.common.exception.resource.ResourceNotFoundException;
import com.rockskay.backend.common.util.HashUtil;
import com.rockskay.backend.common.util.RandomUtil;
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
import com.rockskay.backend.profile.dto.ResumeDownloadLogResponse;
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
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final ResumeDownloadLogRepository resumeDownloadLogRepository;
    private final ProfileRepository profileRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final FileStorageService fileStorageService;
    private final OtpService otpService;
    private final RedisService redisService;
    private final UserService userService;
    private final AppProperties appProperties;
    private final ProfileMapper profileMapper;

    @Transactional
    public ResumeResponse uploadResume(UUID userId, MultipartFile file, boolean isPrimary) {
        Profile profile = profileRepository.findByUser_IdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found."));

        String storageKey = fileStorageService.storePdf(file);
        try {
            if (isPrimary) {
                List<Resume> existing = resumeRepository.findByProfile_IdAndDeletedAtIsNull(profile.getId());
                for (Resume r : existing) {
                    if (r.isPrimary()) {
                        r.setPrimary(false);
                        resumeRepository.save(r);
                    }
                }
            }

            Resume resume = Resume.builder()
                    .profile(profile)
                    .fileName(sanitizeFileName(file.getOriginalFilename()))
                    .fileUrl(storageKey)
                    .fileSize(file.getSize())
                    .isPrimary(isPrimary)
                    .build();

            return profileMapper.toResumeResponse(resumeRepository.save(resume));
        } catch (RuntimeException ex) {
            fileStorageService.delete(storageKey);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public void sendDownloadOtp(UUID requesterUserId, UUID resumeId) {
        Resume resume = findActiveResume(resumeId);
        ensureNotExternalUrl(resume);

        if (isOwner(resume, requesterUserId)) {
            throw new IllegalArgumentException("You own this resume and can download it directly.");
        }
        requireRecruiterAccess(requesterUserId, resumeId);

        User recruiter = userService.findEntityById(requesterUserId);
        otpService.sendOtp(new OtpSendRequest(
                requesterUserId.toString(),
                recruiter.getEmail(),
                OtpPurpose.RESUME_DOWNLOAD,
                OtpChannel.EMAIL
        ));
    }

    @Transactional(readOnly = true)
    public ResumeDownloadTokenResponse verifyDownloadOtp(UUID requesterUserId, UUID resumeId, String otp) {
        Resume resume = findActiveResume(resumeId);
        ensureNotExternalUrl(resume);

        if (isOwner(resume, requesterUserId)) {
            throw new IllegalArgumentException("You own this resume and can download it directly.");
        }
        requireRecruiterAccess(requesterUserId, resumeId);

        otpService.verifyOtp(new OtpVerifyRequest(
                requesterUserId.toString(),
                OtpPurpose.RESUME_DOWNLOAD,
                OtpChannel.EMAIL,
                otp
        ));

        String rawToken = RandomUtil.generateSecureToken();
        String tokenHash = HashUtil.sha256(rawToken);
        Duration ttl = appProperties.getStorage().getDownloadTokenTtl();
        String payload = resumeId + ":" + requesterUserId;

        redisService.set(RedisKeys.resumeDownloadToken(tokenHash), payload, ttl);

        String downloadUrl = ApiEndpoints.RESUMES + "/" + resumeId + "/download?token=" + rawToken;
        return new ResumeDownloadTokenResponse(rawToken, ttl.toSeconds(), downloadUrl);
    }

    @Transactional
    public DownloadedResume downloadResume(UUID requesterUserId, UUID resumeId, String downloadToken) {
        Resume resume = findActiveResume(resumeId);
        ensureNotExternalUrl(resume);

        boolean owner = isOwner(resume, requesterUserId);
        if (!owner) {
            if (downloadToken == null || downloadToken.isBlank()) {
                throw new ForbiddenException("OTP verification is required to download this resume.");
            }

            String tokenHash = HashUtil.sha256(downloadToken);
            String payload = redisService.getAndDelete(RedisKeys.resumeDownloadToken(tokenHash));
            String expectedPayload = resumeId + ":" + requesterUserId;

            if (payload == null || !expectedPayload.equals(payload)) {
                throw new InvalidTokenException("Invalid or expired download token.");
            }

            requireRecruiterAccess(requesterUserId, resumeId);

            User downloader = userService.findEntityById(requesterUserId);
            resumeDownloadLogRepository.save(ResumeDownloadLog.builder()
                    .resume(resume)
                    .downloadedBy(downloader)
                    .build());
        }

        Resource resource = fileStorageService.loadAsResource(resume.getFileUrl());
        return new DownloadedResume(sanitizeFileName(resume.getFileName()), resource);
    }

    @Transactional(readOnly = true)
    public List<ResumeDownloadLogResponse> getDownloadLogs(UUID ownerUserId, UUID resumeId) {
        Resume resume = findActiveResume(resumeId);
        if (!isOwner(resume, ownerUserId)) {
            throw new ForbiddenException("Only the resume owner can view download logs.");
        }

        return resumeDownloadLogRepository.findByResume_IdOrderByDownloadedAtDesc(resumeId)
                .stream()
                .map(log -> new ResumeDownloadLogResponse(
                        log.getId(),
                        resumeId,
                        log.getDownloadedBy().getId(),
                        log.getDownloadedBy().getFirstName() + " " + log.getDownloadedBy().getLastName(),
                        log.getDownloadedBy().getEmail(),
                        log.getDownloadedAt()
                ))
                .toList();
    }

    private Resume findActiveResume(UUID resumeId) {
        return resumeRepository.findByIdAndDeletedAtIsNull(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found."));
    }

    private boolean isOwner(Resume resume, UUID userId) {
        return resume.getProfile().getUser().getId().equals(userId);
    }

    private void requireRecruiterAccess(UUID recruiterUserId, UUID resumeId) {
        if (!jobApplicationRepository.canRecruiterAccessResume(recruiterUserId, resumeId)) {
            throw new ForbiddenException("You are not authorized to access this resume.");
        }
    }

    private void ensureNotExternalUrl(Resume resume) {
        String url = resume.getFileUrl();
        if (url != null && (url.startsWith("http://") || url.startsWith("https://"))) {
            throw new IllegalArgumentException("This resume is stored externally at a URL and cannot be streamed locally.");
        }
    }

    private String sanitizeFileName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            return "resume.pdf";
        }
        String baseName = originalName.replace("\\", "/");
        int lastSlash = baseName.lastIndexOf('/');
        if (lastSlash >= 0) {
            baseName = baseName.substring(lastSlash + 1);
        }
        String cleaned = baseName.replaceAll("[^a-zA-Z0-9._-]", "_");
        return cleaned.isBlank() ? "resume.pdf" : cleaned;
    }

    public record DownloadedResume(String fileName, Resource resource) {}
}
