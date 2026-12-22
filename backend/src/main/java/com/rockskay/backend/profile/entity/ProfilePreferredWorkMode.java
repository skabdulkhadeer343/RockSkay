package com.rockskay.backend.profile.entity;

import com.rockskay.backend.profile.constants.WorkMode;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Stores the work modes (REMOTE, HYBRID, ONSITE) a job-seeker prefers.
 * <p>
 * FK is directly to profiles(id). Composite PK: (profile_id, work_mode).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "profile_preferred_work_modes")
public class ProfilePreferredWorkMode {

    @EmbeddedId
    private ProfilePreferredWorkModeId id;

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
    public static class ProfilePreferredWorkModeId implements java.io.Serializable {

        @Column(name = "profile_id")
        private UUID profileId;

        @Enumerated(EnumType.STRING)
        @Column(name = "work_mode", length = 10)
        private WorkMode workMode;
    }
}
