package com.rockskay.backend.profile.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Junction entity for profile N:M skills.
 * <p>
 * skill_id is BIGINT to match skills(id) — a reference/master table.
 * Does NOT cascade into the Skill master entity.
 * Composite PK: (profile_id, skill_id).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "profile_skills")
public class ProfileSkill {

    @EmbeddedId
    private ProfileSkillId id;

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
    public static class ProfileSkillId implements java.io.Serializable {

        @Column(name = "profile_id")
        private UUID profileId;

        @Column(name = "skill_id")
        private Long skillId;
    }
}
