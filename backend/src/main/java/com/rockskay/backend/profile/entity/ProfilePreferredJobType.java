package com.rockskay.backend.profile.entity;

import com.rockskay.backend.profile.constants.JobType;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Stores the job types a job-seeker is interested in.
 * <p>
 * FK is directly to profiles(id) — no intermediary job_seeker_preferences table.
 * Composite PK: (profile_id, job_type).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "profile_preferred_job_types")
public class ProfilePreferredJobType {

    @EmbeddedId
    private ProfilePreferredJobTypeId id;

    @MapsId("profileId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    private Profile profile;

    // =========================================================================
    // Composite PK
    // =========================================================================

    @Embeddable
    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class ProfilePreferredJobTypeId implements java.io.Serializable {

        @Column(name = "profile_id")
        private UUID profileId;

        @Enumerated(EnumType.STRING)
        @Column(name = "job_type", length = 30)
        private JobType jobType;
    }
}
