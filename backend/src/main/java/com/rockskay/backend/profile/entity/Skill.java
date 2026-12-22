package com.rockskay.backend.profile.entity;

import com.rockskay.backend.common.entity.AuditableEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Master/reference table for skills.
 * Uses BIGINT GENERATED ALWAYS AS IDENTITY — not a domain/security entity.
 * Managed by admins; users select from this list or suggest new entries.
 * Do NOT cascade from profile-level entities into Skill.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "skills")
public class Skill extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "category", length = 50)
    private String category;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;
}
