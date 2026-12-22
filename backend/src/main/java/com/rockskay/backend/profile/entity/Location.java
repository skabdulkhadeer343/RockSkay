package com.rockskay.backend.profile.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Master/reference table for locations used in job-seeker preferences.
 * Uses BIGINT GENERATED ALWAYS AS IDENTITY — not a domain/security entity.
 * No audit fields in schema. Do NOT cascade from profile-level entities into Location.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "locations")
public class Location {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "country", nullable = false, length = 100)
    private String country;

    /**
     * Human-readable label shown in the UI (e.g. "Hyderabad, India" or "Remote").
     */
    @Column(name = "display_name", nullable = false, unique = true, length = 200)
    private String displayName;

    @Builder.Default
    @Column(name = "is_remote", nullable = false)
    private boolean isRemote = false;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;
}
