package com.rockskay.backend.profile.dto;

import java.util.List;

public record ParsedResumeResponse(
        String parserUsed,
        String suggestedHeadline,
        String suggestedBio,
        String suggestedLocation,
        List<SkillResponse> matchedSkills,
        List<String> unmatchedSkills,
        List<ParsedEducation> educations,
        List<ParsedExperience> experiences,
        List<String> warnings
) {
    public record ParsedEducation(
            String institutionName,
            String degree,
            String fieldOfStudy,
            String startYear,
            String endYear,
            boolean isOngoing,
            String grade,
            String description
    ) {}

    public record ParsedExperience(
            String companyName,
            String jobTitle,
            String startYear,
            String endYear,
            boolean isCurrent,
            String description
    ) {}
}
