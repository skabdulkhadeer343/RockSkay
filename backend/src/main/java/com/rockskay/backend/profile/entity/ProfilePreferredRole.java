package com.rockskay.backend.profile.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Stores the job roles a job-seeker is interested in.
 * <p>
 * role_id is BIGINT to match job_roles(id) — a reference/master table.
 * FK is directly to profiles(id). Composite PK: (profile_id, role_id).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "profile_preferred_roles")
public class ProfilePreferredRole {

    @EmbeddedId
    private ProfilePreferredRoleId id;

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
    public static class ProfilePreferredRoleId implements java.io.Serializable {

        @Column(name = "profile_id")
        private UUID profileId;

        @Column(name = "role_id")
        private Long roleId;
    }
}
