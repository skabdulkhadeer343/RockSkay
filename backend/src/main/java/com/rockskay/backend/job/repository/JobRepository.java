package com.rockskay.backend.job.repository;

import com.rockskay.backend.job.constants.JobStatus;
import com.rockskay.backend.job.entity.Job;
import com.rockskay.backend.profile.constants.JobType;
import com.rockskay.backend.profile.constants.WorkMode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface JobRepository extends JpaRepository<Job, UUID> {

    Optional<Job> findByIdAndDeletedAtIsNull(UUID id);

    @Query("""
            SELECT j FROM Job j
            WHERE j.deletedAt IS NULL
              AND j.status = :status
              AND (:companyId IS NULL OR j.company.id = :companyId)
              AND (:roleId IS NULL OR j.role.id = :roleId)
              AND (:locationId IS NULL OR j.location.id = :locationId)
              AND (:jobType IS NULL OR j.jobType = :jobType)
              AND (:workMode IS NULL OR j.workMode = :workMode)
              AND (:query = '' OR LOWER(j.title) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(j.description) LIKE LOWER(CONCAT('%', :query, '%')))
            """)
    Page<Job> searchJobs(
            @Param("status") JobStatus status,
            @Param("companyId") UUID companyId,
            @Param("roleId") Long roleId,
            @Param("locationId") Long locationId,
            @Param("jobType") JobType jobType,
            @Param("workMode") WorkMode workMode,
            @Param("query") String query,
            Pageable pageable
    );
}
