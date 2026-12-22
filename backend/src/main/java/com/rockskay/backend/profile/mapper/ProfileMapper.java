package com.rockskay.backend.profile.mapper;

import com.rockskay.backend.profile.dto.*;
import com.rockskay.backend.profile.entity.*;
import org.springframework.stereotype.Component;

@Component
public class ProfileMapper {

    public ProfileResponse toProfileResponse(Profile profile) {
        return new ProfileResponse(
                profile.getId(),
                profile.getUser().getId(),
                profile.getUser().getFirstName(),
                profile.getUser().getLastName(),
                profile.getHeadline(),
                profile.getBio(),
                profile.getLocation(),
                profile.getProfilePictureUrl(),
                profile.isOpenToWork(),
                profile.getCompletionPercentage(),
                profile.getOnboardingStatus()
        );
    }

    public EducationResponse toEducationResponse(Education e) {
        return new EducationResponse(
                e.getId(),
                e.getInstitutionName(),
                e.getDegree(),
                e.getFieldOfStudy(),
                e.getStartDate(),
                e.getEndDate(),
                e.isOngoing(),
                e.getGrade(),
                e.getDescription()
        );
    }

    public ExperienceResponse toExperienceResponse(Experience e) {
        return new ExperienceResponse(
                e.getId(),
                e.getCompanyName(),
                e.getJobTitle(),
                e.getLocation(),
                e.getWorkMode(),
                e.getStartDate(),
                e.getEndDate(),
                e.isCurrent(),
                e.getDescription()
        );
    }

    public SkillResponse toSkillResponse(Skill s) {
        return new SkillResponse(s.getId(), s.getName(), s.getCategory());
    }

    public JobRoleResponse toJobRoleResponse(JobRole j) {
        return new JobRoleResponse(j.getId(), j.getName());
    }

    public LocationResponse toLocationResponse(Location l) {
        return new LocationResponse(l.getId(), l.getDisplayName(), l.isRemote());
    }

    public ResumeResponse toResumeResponse(Resume r) {
        return new ResumeResponse(r.getId(), r.getFileName(), r.getFileUrl(), r.getFileSize(), r.isPrimary());
    }
}
