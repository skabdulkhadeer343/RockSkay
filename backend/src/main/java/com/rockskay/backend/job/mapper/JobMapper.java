package com.rockskay.backend.job.mapper;

import com.rockskay.backend.job.dto.JobApplicationResponse;
import com.rockskay.backend.job.dto.JobResponse;
import com.rockskay.backend.job.entity.Job;
import com.rockskay.backend.job.entity.JobApplication;
import com.rockskay.backend.profile.dto.SkillResponse;
import com.rockskay.backend.profile.mapper.ProfileMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class JobMapper {

    private final ProfileMapper profileMapper;

    public JobResponse toJobResponse(Job job, List<SkillResponse> skills) {
        return new JobResponse(
                job.getId(),
                job.getCompany().getId(),
                job.getCompany().getName(),
                job.getPostedBy().getId(),
                job.getRole() != null ? profileMapper.toJobRoleResponse(job.getRole()) : null,
                job.getLocation() != null ? profileMapper.toLocationResponse(job.getLocation()) : null,
                job.getTitle(),
                job.getDescription(),
                job.getJobType(),
                job.getWorkMode(),
                job.getMinExperienceYears(),
                job.getMaxExperienceYears(),
                job.getSalaryMin(),
                job.getSalaryMax(),
                job.getSalaryCurrency(),
                job.getStatus(),
                job.getApplicationDeadline(),
                skills,
                job.getCreatedAt()
        );
    }

    public JobApplicationResponse toApplicationResponse(JobApplication app) {
        return new JobApplicationResponse(
                app.getId(),
                app.getJob().getId(),
                app.getJob().getTitle(),
                app.getJob().getCompany().getId(),
                app.getJob().getCompany().getName(),
                app.getApplicant().getId(),
                app.getApplicant().getFirstName(),
                app.getApplicant().getLastName(),
                app.getApplicant().getEmail(),
                app.getResume() != null ? app.getResume().getId() : null,
                app.getResume() != null ? app.getResume().getFileName() : null,
                app.getResume() != null ? app.getResume().getFileUrl() : null,
                app.getCoverLetter(),
                app.getStatus(),
                app.getCreatedAt()
        );
    }
}
