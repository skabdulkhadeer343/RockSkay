package com.rockskay.backend.job.service;

import com.rockskay.backend.auth.exception.ForbiddenException;
import com.rockskay.backend.common.dto.PaginatedResponse;
import com.rockskay.backend.common.exception.resource.DuplicateResourceException;
import com.rockskay.backend.common.exception.resource.ResourceNotFoundException;
import com.rockskay.backend.company.constants.CompanyMemberStatus;
import com.rockskay.backend.company.entity.Company;
import com.rockskay.backend.company.entity.CompanyMember;
import com.rockskay.backend.company.repository.CompanyMemberRepository;
import com.rockskay.backend.company.repository.CompanyRepository;
import com.rockskay.backend.job.constants.JobApplicationStatus;
import com.rockskay.backend.job.constants.JobStatus;
import com.rockskay.backend.job.dto.*;
import com.rockskay.backend.job.entity.Job;
import com.rockskay.backend.job.entity.JobApplication;
import com.rockskay.backend.job.entity.JobSkill;
import com.rockskay.backend.job.mapper.JobMapper;
import com.rockskay.backend.job.repository.JobApplicationRepository;
import com.rockskay.backend.job.repository.JobRepository;
import com.rockskay.backend.profile.constants.JobType;
import com.rockskay.backend.profile.constants.WorkMode;
import com.rockskay.backend.profile.dto.SkillResponse;
import com.rockskay.backend.profile.entity.*;
import com.rockskay.backend.profile.mapper.ProfileMapper;
import com.rockskay.backend.profile.repository.*;
import com.rockskay.backend.user.entity.User;
import com.rockskay.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class JobService {

    private final JobRepository jobRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final CompanyRepository companyRepository;
    private final CompanyMemberRepository companyMemberRepository;
    private final JobRoleRepository jobRoleRepository;
    private final LocationRepository locationRepository;
    private final SkillRepository skillRepository;
    private final ProfileRepository profileRepository;
    private final ResumeRepository resumeRepository;
    private final UserService userService;
    private final JobMapper jobMapper;
    private final ProfileMapper profileMapper;

    // =========================================================================
    // Jobs — Recruiter Management
    // =========================================================================

    @Transactional
    public JobResponse createJob(UUID userId, CreateJobRequest req) {
        Company company = companyRepository.findByIdAndDeletedAtIsNull(req.companyId())
                .orElseThrow(() -> new ResourceNotFoundException("Company not found."));
        requireActiveCompanyMember(company.getId(), userId);

        validateRanges(req.minExperienceYears(), req.maxExperienceYears(), req.salaryMin(), req.salaryMax());

        User poster = userService.findEntityById(userId);
        JobRole role = resolveJobRole(req.roleId());
        Location location = resolveLocation(req.locationId());

        Job job = Job.builder()
                .company(company)
                .postedBy(poster)
                .role(role)
                .location(location)
                .title(req.title().trim())
                .description(req.description().trim())
                .jobType(req.jobType())
                .workMode(req.workMode())
                .minExperienceYears(req.minExperienceYears())
                .maxExperienceYears(req.maxExperienceYears())
                .salaryMin(req.salaryMin())
                .salaryMax(req.salaryMax())
                .salaryCurrency(req.salaryCurrency())
                .status(req.status() != null ? req.status() : JobStatus.OPEN)
                .applicationDeadline(req.applicationDeadline())
                .build();

        Map<Long, Skill> skillsById = syncJobSkills(job, req.skillIds());
        Job saved = jobRepository.save(job);
        return toResponseWithSkillMap(saved, skillsById);
    }

    @Transactional
    public JobResponse updateJob(UUID userId, UUID jobId, UpdateJobRequest req) {
        Job job = findActiveJob(jobId);
        requireActiveCompanyMember(job.getCompany().getId(), userId);

        if (req.roleId() != null) job.setRole(resolveJobRole(req.roleId()));
        if (req.locationId() != null) job.setLocation(resolveLocation(req.locationId()));
        if (req.title() != null && !req.title().isBlank()) job.setTitle(req.title().trim());
        if (req.description() != null && !req.description().isBlank()) job.setDescription(req.description().trim());
        if (req.jobType() != null) job.setJobType(req.jobType());
        if (req.workMode() != null) job.setWorkMode(req.workMode());
        if (req.minExperienceYears() != null) job.setMinExperienceYears(req.minExperienceYears());
        if (req.maxExperienceYears() != null) job.setMaxExperienceYears(req.maxExperienceYears());
        if (req.salaryMin() != null) job.setSalaryMin(req.salaryMin());
        if (req.salaryMax() != null) job.setSalaryMax(req.salaryMax());
        if (req.salaryCurrency() != null) job.setSalaryCurrency(req.salaryCurrency());
        if (req.applicationDeadline() != null) job.setApplicationDeadline(req.applicationDeadline());

        validateRanges(
                job.getMinExperienceYears(),
                job.getMaxExperienceYears(),
                job.getSalaryMin(),
                job.getSalaryMax()
        );

        Map<Long, Skill> skillsById = req.skillIds() != null
                ? syncJobSkills(job, req.skillIds())
                : loadSkillsForJobs(List.of(job));

        Job saved = jobRepository.save(job);
        return toResponseWithSkillMap(saved, skillsById);
    }

    @Transactional
    public JobResponse updateJobStatus(UUID userId, UUID jobId, UpdateJobStatusRequest req) {
        Job job = findActiveJob(jobId);
        requireActiveCompanyMember(job.getCompany().getId(), userId);

        job.setStatus(req.status());
        Job saved = jobRepository.save(job);
        return toResponseWithSkillMap(saved, loadSkillsForJobs(List.of(saved)));
    }

    @Transactional
    public void deleteJob(UUID userId, UUID jobId) {
        Job job = findActiveJob(jobId);
        requireActiveCompanyMember(job.getCompany().getId(), userId);

        job.softDelete(userId);
        jobRepository.save(job);
    }

    // =========================================================================
    // Jobs — Search & View
    // =========================================================================

    @Transactional(readOnly = true)
    public PaginatedResponse<JobResponse> searchOpenJobs(
            String query,
            UUID companyId,
            Long roleId,
            Long locationId,
            JobType jobType,
            WorkMode workMode,
            Pageable pageable
    ) {
        String normalizedQuery = query == null ? "" : query.trim();
        Page<Job> jobPage = jobRepository.searchJobs(
                JobStatus.OPEN,
                companyId,
                roleId,
                locationId,
                jobType,
                workMode,
                normalizedQuery,
                pageable
        );

        Map<Long, Skill> skillsById = loadSkillsForJobs(jobPage.getContent());
        Page<JobResponse> mapped = jobPage.map(job -> toResponseWithSkillMap(job, skillsById));
        return PaginatedResponse.of(mapped, mapped.getContent());
    }

    @Transactional(readOnly = true)
    public JobResponse getJob(UUID viewerUserId, UUID jobId) {
        Job job = findActiveJob(jobId);
        if (job.getStatus() != JobStatus.OPEN && !isActiveCompanyMember(job.getCompany().getId(), viewerUserId)) {
            throw new ResourceNotFoundException("Job not found.");
        }
        return toResponseWithSkillMap(job, loadSkillsForJobs(List.of(job)));
    }

    // =========================================================================
    // Job Applications
    // =========================================================================

    @Transactional
    public JobApplicationResponse applyToJob(UUID userId, UUID jobId, ApplyJobRequest req) {
        Job job = findActiveJob(jobId);
        if (job.getStatus() != JobStatus.OPEN) {
            throw new ForbiddenException("This job is not accepting applications.");
        }
        if (job.getApplicationDeadline() != null && job.getApplicationDeadline().isBefore(Instant.now())) {
            throw new ForbiddenException("The application deadline for this job has passed.");
        }

        User applicant = userService.findEntityById(userId);
        Resume resume = resolveApplicantResume(userId, req != null ? req.resumeId() : null);
        String coverLetter = req != null ? req.coverLetter() : null;

        Optional<JobApplication> existingOpt = jobApplicationRepository.findByJob_IdAndApplicant_Id(jobId, userId);
        if (existingOpt.isPresent()) {
            JobApplication existing = existingOpt.get();
            if (!existing.isDeleted() && existing.getStatus() != JobApplicationStatus.WITHDRAWN) {
                throw new DuplicateResourceException("You have already applied to this job.");
            }
            existing.restore();
            existing.setResume(resume);
            existing.setCoverLetter(coverLetter);
            existing.setStatus(JobApplicationStatus.APPLIED);
            return jobMapper.toApplicationResponse(jobApplicationRepository.save(existing));
        }

        JobApplication application = JobApplication.builder()
                .job(job)
                .applicant(applicant)
                .resume(resume)
                .coverLetter(coverLetter)
                .status(JobApplicationStatus.APPLIED)
                .build();

        return jobMapper.toApplicationResponse(jobApplicationRepository.save(application));
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<JobApplicationResponse> getMyApplications(UUID userId, Pageable pageable) {
        Page<JobApplication> page = jobApplicationRepository.findByApplicant_IdAndDeletedAtIsNull(userId, pageable);
        Page<JobApplicationResponse> mapped = page.map(jobMapper::toApplicationResponse);
        return PaginatedResponse.of(mapped, mapped.getContent());
    }

    @Transactional
    public JobApplicationResponse withdrawApplication(UUID userId, UUID applicationId) {
        JobApplication application = jobApplicationRepository.findByIdAndDeletedAtIsNull(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found."));

        if (!application.getApplicant().getId().equals(userId)) {
            throw new ForbiddenException("You can only withdraw your own application.");
        }
        if (application.getStatus() == JobApplicationStatus.WITHDRAWN
                || application.getStatus() == JobApplicationStatus.REJECTED) {
            throw new ForbiddenException("This application can no longer be withdrawn.");
        }

        application.setStatus(JobApplicationStatus.WITHDRAWN);
        return jobMapper.toApplicationResponse(jobApplicationRepository.save(application));
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<JobApplicationResponse> getJobApplications(
            UUID actorUserId,
            UUID jobId,
            JobApplicationStatus status,
            Pageable pageable
    ) {
        Job job = findActiveJob(jobId);
        requireActiveCompanyMember(job.getCompany().getId(), actorUserId);

        Page<JobApplication> page = (status == null)
                ? jobApplicationRepository.findByJob_IdAndDeletedAtIsNull(jobId, pageable)
                : jobApplicationRepository.findByJob_IdAndStatusAndDeletedAtIsNull(jobId, status, pageable);

        Page<JobApplicationResponse> mapped = page.map(jobMapper::toApplicationResponse);
        return PaginatedResponse.of(mapped, mapped.getContent());
    }

    @Transactional
    public JobApplicationResponse updateApplicationStatus(
            UUID actorUserId,
            UUID jobId,
            UUID applicationId,
            UpdateApplicationStatusRequest req
    ) {
        Job job = findActiveJob(jobId);
        requireActiveCompanyMember(job.getCompany().getId(), actorUserId);

        if (req.status() == JobApplicationStatus.WITHDRAWN) {
            throw new ForbiddenException("Recruiters cannot mark an application as withdrawn.");
        }

        JobApplication application = jobApplicationRepository.findByIdAndDeletedAtIsNull(applicationId)
                .filter(app -> app.getJob().getId().equals(jobId))
                .orElseThrow(() -> new ResourceNotFoundException("Application not found."));

        if (application.getStatus() == JobApplicationStatus.WITHDRAWN) {
            throw new ForbiddenException("Cannot update a withdrawn application.");
        }

        application.setStatus(req.status());
        return jobMapper.toApplicationResponse(jobApplicationRepository.save(application));
    }

    // =========================================================================
    // Internal Helpers
    // =========================================================================

    private Job findActiveJob(UUID jobId) {
        return jobRepository.findByIdAndDeletedAtIsNull(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found."));
    }

    private void requireActiveCompanyMember(UUID companyId, UUID userId) {
        if (!isActiveCompanyMember(companyId, userId)) {
            throw new ForbiddenException("You must be an active member of this company.");
        }
    }

    private boolean isActiveCompanyMember(UUID companyId, UUID userId) {
        if (userId == null) {
            return false;
        }
        Optional<CompanyMember> member = companyMemberRepository
                .findByCompany_IdAndUser_IdAndDeletedAtIsNull(companyId, userId);
        return member.isPresent() && member.get().getStatus() == CompanyMemberStatus.ACTIVE;
    }

    private JobRole resolveJobRole(Long roleId) {
        if (roleId == null) return null;
        return jobRoleRepository.findById(roleId)
                .filter(JobRole::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Job role not found with id: " + roleId));
    }

    private Location resolveLocation(Long locationId) {
        if (locationId == null) return null;
        return locationRepository.findById(locationId)
                .filter(Location::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Location not found with id: " + locationId));
    }

    private Resume resolveApplicantResume(UUID userId, UUID resumeId) {
        if (resumeId == null) return null;
        Profile profile = profileRepository.findByUser_IdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found."));
        return resumeRepository.findByIdAndProfile_IdAndDeletedAtIsNull(resumeId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found."));
    }

    private void validateRanges(Short minExp, Short maxExp, Integer minSal, Integer maxSal) {
        if (minExp != null && maxExp != null && minExp > maxExp) {
            throw new IllegalArgumentException("minExperienceYears cannot be greater than maxExperienceYears.");
        }
        if (minSal != null && maxSal != null && minSal > maxSal) {
            throw new IllegalArgumentException("salaryMin cannot be greater than salaryMax.");
        }
    }

    private Map<Long, Skill> syncJobSkills(Job job, List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            job.getJobSkills().clear();
            return Map.of();
        }

        Set<Long> requestedIds = new LinkedHashSet<>(skillIds);
        Map<Long, Skill> skillsById = skillRepository.findAllById(requestedIds).stream()
                .filter(Skill::isActive)
                .collect(Collectors.toMap(Skill::getId, Function.identity()));

        for (Long id : requestedIds) {
            if (!skillsById.containsKey(id)) {
                throw new ResourceNotFoundException("Skill not found with id: " + id);
            }
        }

        job.getJobSkills().removeIf(js -> !requestedIds.contains(js.getId().getSkillId()));
        Set<Long> existingIds = job.getJobSkills().stream()
                .map(js -> js.getId().getSkillId())
                .collect(Collectors.toSet());

        for (Long skillId : requestedIds) {
            if (!existingIds.contains(skillId)) {
                job.getJobSkills().add(JobSkill.builder()
                        .id(JobSkill.JobSkillId.builder()
                                .jobId(job.getId())
                                .skillId(skillId)
                                .build())
                        .job(job)
                        .build());
            }
        }
        return skillsById;
    }

    private Map<Long, Skill> loadSkillsForJobs(List<Job> jobs) {
        Set<Long> skillIds = jobs.stream()
                .flatMap(j -> j.getJobSkills().stream())
                .map(js -> js.getId().getSkillId())
                .collect(Collectors.toSet());
        if (skillIds.isEmpty()) {
            return Map.of();
        }
        return skillRepository.findAllById(skillIds).stream()
                .collect(Collectors.toMap(Skill::getId, Function.identity()));
    }

    private JobResponse toResponseWithSkillMap(Job job, Map<Long, Skill> skillsById) {
        List<SkillResponse> skills = job.getJobSkills().stream()
                .map(js -> skillsById.get(js.getId().getSkillId()))
                .filter(Objects::nonNull)
                .map(profileMapper::toSkillResponse)
                .toList();
        return jobMapper.toJobResponse(job, skills);
    }
}
