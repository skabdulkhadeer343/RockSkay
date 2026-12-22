package com.rockskay.backend.job.dto;

import com.rockskay.backend.job.constants.JobApplicationStatus;

import java.time.Instant;
import java.util.UUID;

public record JobApplicationResponse(
        UUID id,
        UUID jobId,
        String jobTitle,
        UUID companyId,
        String companyName,
        UUID applicantUserId,
        String applicantFirstName,
        String applicantLastName,
        String applicantEmail,
        UUID resumeId,
        String resumeFileName,
        String resumeFileUrl,
        String coverLetter,
        JobApplicationStatus status,
        Instant createdAt
) {}
