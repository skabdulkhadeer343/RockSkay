package com.rockskay.backend.profile.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Stores the locations a job-seeker prefers to work in.
 * <p>
 * location_id is BIGINT to match locations(id) — a reference/master table.
 * FK is directly to profiles(id). Composite PK: (profile_id, location_id).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "profile_preferred_locations")
public class ProfilePreferredLocation {

    @EmbeddedId
    private ProfilePreferredLocationId id;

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
    public static class ProfilePreferredLocationId implements java.io.Serializable {

        @Column(name = "profile_id")
        private UUID profileId;

        @Column(name = "location_id")
        private Long locationId;
    }
}
