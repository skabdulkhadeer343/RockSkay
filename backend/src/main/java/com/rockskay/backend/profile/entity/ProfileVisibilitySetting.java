package com.rockskay.backend.profile.entity;

import com.rockskay.backend.profile.constants.ProfileSection;
import com.rockskay.backend.profile.constants.ProfileVisibility;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Stores per-section visibility for a profile.
 * <p>
 * One row per (profile_id, section) pair. The backend seeds all 8 sections
 * with PUBLIC visibility when a profile is first created.
 * <p>
 * This replaces the old single-column profile_visibility approach.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "profile_visibility_settings")
public class ProfileVisibilitySetting {

    @EmbeddedId
    private ProfileVisibilityId id;

    @MapsId("profileId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    private Profile profile;

    /**
     * Visibility level for this section.
     * Defaults to PUBLIC. Never null.
     */
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 30)
    private ProfileVisibility visibility = ProfileVisibility.PUBLIC;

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
    public static class ProfileVisibilityId implements java.io.Serializable {

        @Column(name = "profile_id")
        private UUID profileId;

        @Enumerated(EnumType.STRING)
        @Column(name = "section", length = 30)
        private ProfileSection section;
    }
}
