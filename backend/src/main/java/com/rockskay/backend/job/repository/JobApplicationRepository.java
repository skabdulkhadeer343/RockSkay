package com.rockskay.backend.job.repository;

import com.rockskay.backend.job.constants.JobApplicationStatus;
import com.rockskay.backend.job.entity.JobApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface JobApplicationRepository extends JpaRepository<JobApplication, UUID> {

    Optional<JobApplication> findByIdAndDeletedAtIsNull(UUID id);

    Optional<JobApplication> findByJob_IdAndApplicant_Id(UUID jobId, UUID applicantUserId);

    Page<JobApplication> findByJob_IdAndDeletedAtIsNull(UUID jobId, Pageable pageable);

    Page<JobApplication> findByJob_IdAndStatusAndDeletedAtIsNull(
            UUID jobId,
            JobApplicationStatus status,
            Pageable pageable
    );

    Page<JobApplication> findByApplicant_IdAndDeletedAtIsNull(UUID applicantUserId, Pageable pageable);

    @Query("""
            SELECT COUNT(a) > 0 FROM JobApplication a
            JOIN CompanyMember m ON m.company.id = a.job.company.id
            WHERE a.deletedAt IS NULL
              AND a.job.deletedAt IS NULL
              AND a.job.company.deletedAt IS NULL
              AND m.deletedAt IS NULL
              AND a.resume.id = :resumeId
              AND a.status <> com.rockskay.backend.job.constants.JobApplicationStatus.WITHDRAWN
              AND m.user.id = :recruiterUserId
              AND m.status = com.rockskay.backend.company.constants.CompanyMemberStatus.ACTIVE
            """)
    boolean canRecruiterAccessResume(
            @Param("recruiterUserId") UUID recruiterUserId,
            @Param("resumeId") UUID resumeId
    );
}
