package com.rockskay.backend.job.service;

import com.rockskay.backend.auth.exception.ForbiddenException;
import com.rockskay.backend.common.exception.resource.DuplicateResourceException;
import com.rockskay.backend.company.constants.CompanyMemberRole;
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
import com.rockskay.backend.job.mapper.JobMapper;
import com.rockskay.backend.job.repository.JobApplicationRepository;
import com.rockskay.backend.job.repository.JobRepository;
import com.rockskay.backend.profile.constants.JobType;
import com.rockskay.backend.profile.constants.WorkMode;
import com.rockskay.backend.profile.entity.Skill;
import com.rockskay.backend.profile.mapper.ProfileMapper;
import com.rockskay.backend.profile.repository.*;
import com.rockskay.backend.user.entity.User;
import com.rockskay.backend.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock private JobRepository jobRepository;
    @Mock private JobApplicationRepository jobApplicationRepository;
    @Mock private CompanyRepository companyRepository;
    @Mock private CompanyMemberRepository companyMemberRepository;
    @Mock private JobRoleRepository jobRoleRepository;
    @Mock private LocationRepository locationRepository;
    @Mock private SkillRepository skillRepository;
    @Mock private ProfileRepository profileRepository;
    @Mock private ResumeRepository resumeRepository;
    @Mock private UserService userService;

    private JobService jobService;

    private UUID recruiterId;
    private UUID applicantId;
    private UUID companyId;
    private UUID jobId;
    private Company company;
    private User recruiter;
    private User applicant;
    private CompanyMember activeMember;

    @BeforeEach
    void setUp() {
        ProfileMapper profileMapper = new ProfileMapper();
        jobService = new JobService(
                jobRepository,
                jobApplicationRepository,
                companyRepository,
                companyMemberRepository,
                jobRoleRepository,
                locationRepository,
                skillRepository,
                profileRepository,
                resumeRepository,
                userService,
                new JobMapper(profileMapper),
                profileMapper
        );

        recruiterId = UUID.randomUUID();
        applicantId = UUID.randomUUID();
        companyId = UUID.randomUUID();
        jobId = UUID.randomUUID();

        company = Company.builder().id(companyId).name("RockSkay Labs").build();
        recruiter = User.builder().id(recruiterId).firstName("Rec").lastName("One").email("r@ex.com").passwordHash("h").build();
        applicant = User.builder().id(applicantId).firstName("App").lastName("Two").email("a@ex.com").passwordHash("h").build();
        activeMember = CompanyMember.builder()
                .id(UUID.randomUUID())
                .company(company)
                .user(recruiter)
                .memberRole(CompanyMemberRole.RECRUITER)
                .status(CompanyMemberStatus.ACTIVE)
                .build();
    }

    @Test
    void createJob_requiresActiveCompanyMemberAndValidRanges() {
        CreateJobRequest request = new CreateJobRequest(
                companyId,
                null,
                null,
                "Senior Java Engineer",
                "Build Spring Boot services",
                JobType.FULL_TIME,
                WorkMode.REMOTE,
                (short) 3,
                (short) 6,
                100000,
                150000,
                "USD",
                JobStatus.OPEN,
                Instant.now().plus(30, ChronoUnit.DAYS),
                List.of(1L)
        );

        when(companyRepository.findByIdAndDeletedAtIsNull(companyId)).thenReturn(Optional.of(company));
        when(companyMemberRepository.findByCompany_IdAndUser_IdAndDeletedAtIsNull(companyId, applicantId))
                .thenReturn(Optional.empty());

        assertThrows(ForbiddenException.class, () -> jobService.createJob(applicantId, request));

        Skill java = Skill.builder().id(1L).name("Java").category("Programming").isActive(true).build();
        when(companyMemberRepository.findByCompany_IdAndUser_IdAndDeletedAtIsNull(companyId, recruiterId))
                .thenReturn(Optional.of(activeMember));
        when(userService.findEntityById(recruiterId)).thenReturn(recruiter);
        when(skillRepository.findAllById(Set.of(1L))).thenReturn(List.of(java));
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> {
            Job j = inv.getArgument(0);
            j.setId(jobId);
            return j;
        });

        JobResponse created = jobService.createJob(recruiterId, request);
        assertEquals("Senior Java Engineer", created.title());
        assertEquals(1, created.skills().size());
    }

    @Test
    void applyToJob_rejectsClosedOrDuplicateAndAllowsReapplyingAfterWithdraw() {
        Job closedJob = Job.builder()
                .id(jobId)
                .company(company)
                .postedBy(recruiter)
                .title("Java Dev")
                .description("Desc")
                .jobType(JobType.FULL_TIME)
                .workMode(WorkMode.REMOTE)
                .status(JobStatus.CLOSED)
                .build();

        when(jobRepository.findByIdAndDeletedAtIsNull(jobId)).thenReturn(Optional.of(closedJob));
        assertThrows(ForbiddenException.class, () -> jobService.applyToJob(applicantId, jobId, null));

        closedJob.setStatus(JobStatus.OPEN);
        JobApplication activeApp = JobApplication.builder()
                .id(UUID.randomUUID())
                .job(closedJob)
                .applicant(applicant)
                .status(JobApplicationStatus.APPLIED)
                .build();

        when(userService.findEntityById(applicantId)).thenReturn(applicant);
        when(jobApplicationRepository.findByJob_IdAndApplicant_Id(jobId, applicantId))
                .thenReturn(Optional.of(activeApp));

        assertThrows(DuplicateResourceException.class, () -> jobService.applyToJob(applicantId, jobId, null));

        activeApp.setStatus(JobApplicationStatus.WITHDRAWN);
        when(jobApplicationRepository.save(any(JobApplication.class))).thenAnswer(inv -> inv.getArgument(0));

        JobApplicationResponse reapplied = jobService.applyToJob(applicantId, jobId, new ApplyJobRequest(null, "Cover"));
        assertEquals(JobApplicationStatus.APPLIED, reapplied.status());
        assertEquals("Cover", reapplied.coverLetter());
    }
}
