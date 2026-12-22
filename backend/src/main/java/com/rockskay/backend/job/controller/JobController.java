package com.rockskay.backend.job.controller;

import com.rockskay.backend.common.constants.ApiEndpoints;
import com.rockskay.backend.common.dto.ApiResponse;
import com.rockskay.backend.common.dto.EmptyResponse;
import com.rockskay.backend.common.dto.PaginatedResponse;
import com.rockskay.backend.infrastructure.security.user.CustomUserDetails;
import com.rockskay.backend.job.constants.JobApplicationStatus;
import com.rockskay.backend.job.dto.*;
import com.rockskay.backend.job.service.JobService;
import com.rockskay.backend.profile.constants.JobType;
import com.rockskay.backend.profile.constants.WorkMode;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiEndpoints.JOBS)
public class JobController {

    private final JobService jobService;

    // =========================================================================
    // Jobs
    // =========================================================================

    @PostMapping
    public ResponseEntity<ApiResponse<JobResponse>> createJob(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody CreateJobRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(
                jobService.createJob(userDetails.getUserId(), request),
                "Job created successfully."
        ));
    }

    @GetMapping
    public ResponseEntity<PaginatedResponse<JobResponse>> searchJobs(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UUID companyId,
            @RequestParam(required = false) Long roleId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) JobType jobType,
            @RequestParam(required = false) WorkMode workMode,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(jobService.searchOpenJobs(
                q, companyId, roleId, locationId, jobType, workMode, pageable
        ));
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<ApiResponse<JobResponse>> getJob(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID jobId
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                jobService.getJob(userDetails.getUserId(), jobId),
                "Job fetched successfully."
        ));
    }

    @PatchMapping("/{jobId}")
    public ResponseEntity<ApiResponse<JobResponse>> updateJob(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID jobId,
            @Valid @RequestBody UpdateJobRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                jobService.updateJob(userDetails.getUserId(), jobId, request),
                "Job updated successfully."
        ));
    }

    @PatchMapping("/{jobId}/status")
    public ResponseEntity<ApiResponse<JobResponse>> updateJobStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID jobId,
            @Valid @RequestBody UpdateJobStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                jobService.updateJobStatus(userDetails.getUserId(), jobId, request),
                "Job status updated successfully."
        ));
    }

    @DeleteMapping("/{jobId}")
    public ResponseEntity<EmptyResponse> deleteJob(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID jobId
    ) {
        jobService.deleteJob(userDetails.getUserId(), jobId);
        return ResponseEntity.ok(EmptyResponse.of("Job deleted successfully."));
    }

    // =========================================================================
    // Applications
    // =========================================================================

    @PostMapping("/{jobId}/apply")
    public ResponseEntity<ApiResponse<JobApplicationResponse>> applyToJob(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID jobId,
            @RequestBody(required = false) ApplyJobRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(
                jobService.applyToJob(userDetails.getUserId(), jobId, request),
                "Application submitted successfully."
        ));
    }

    @GetMapping("/applications/me")
    public ResponseEntity<PaginatedResponse<JobApplicationResponse>> getMyApplications(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(jobService.getMyApplications(userDetails.getUserId(), pageable));
    }

    @PatchMapping("/applications/{applicationId}/withdraw")
    public ResponseEntity<ApiResponse<JobApplicationResponse>> withdrawApplication(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID applicationId
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                jobService.withdrawApplication(userDetails.getUserId(), applicationId),
                "Application withdrawn successfully."
        ));
    }

    @GetMapping("/{jobId}/applications")
    public ResponseEntity<PaginatedResponse<JobApplicationResponse>> getJobApplications(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID jobId,
            @RequestParam(required = false) JobApplicationStatus status,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(jobService.getJobApplications(
                userDetails.getUserId(), jobId, status, pageable
        ));
    }

    @PatchMapping("/{jobId}/applications/{applicationId}/status")
    public ResponseEntity<ApiResponse<JobApplicationResponse>> updateApplicationStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID jobId,
            @PathVariable UUID applicationId,
            @Valid @RequestBody UpdateApplicationStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                jobService.updateApplicationStatus(userDetails.getUserId(), jobId, applicationId, request),
                "Application status updated successfully."
        ));
    }
}
