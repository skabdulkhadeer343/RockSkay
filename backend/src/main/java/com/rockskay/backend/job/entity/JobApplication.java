package com.rockskay.backend.job.entity;

import com.rockskay.backend.common.entity.SoftDeletableEntity;
import com.rockskay.backend.job.constants.JobApplicationStatus;
import com.rockskay.backend.profile.entity.Resume;
import com.rockskay.backend.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "job_applications",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_job_applications_job_applicant",
                columnNames = {"job_id", "applicant_user_id"}
        )
)
public class JobApplication extends SoftDeletableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "applicant_user_id", nullable = false)
    private User applicant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resume_id")
    private Resume resume;

    @Column(name = "cover_letter", columnDefinition = "TEXT")
    private String coverLetter;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private JobApplicationStatus status = JobApplicationStatus.APPLIED;
}
