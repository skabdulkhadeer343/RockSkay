package com.rockskay.backend.profile.entity;

import com.rockskay.backend.common.entity.SoftDeletableEntity;
import com.rockskay.backend.profile.constants.OnboardingStatus;
import com.rockskay.backend.user.entity.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.HashSet;
import java.util.Set;

/**
 * Represents a user's professional identity on RockSkay.
 * <p>
 * One profile per user — 1:1 with users, auto-created on registration.
 * Profile is role-agnostic: it is NOT a "job-seeker profile" or "recruiter profile".
 * Role-specific data lives in separate preference tables that FK directly here.
 * <p>
 * Visibility is managed at the section level via {@link ProfileVisibilitySetting}.
 * There is no global profile_visibility column.
 * <p>
 * {@code completionPercentage} is system-calculated. Never accept from a client request.
 * {@code onboardingStatus} is managed by the onboarding service, not the client.
 * {@code openToWork} is user-controlled and signals recruiter discoverability.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "profiles")
public class Profile extends SoftDeletableEntity {

    /**
     * The account this profile belongs to.
     * Profile owns the FK (user_id column is in the profiles table).
     */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "headline", length = 220)
    private String headline;

    @Column(name = "bio", columnDefinition = "TEXT")
    private String bio;

    /**
     * Current location of the person (free text, e.g. "Hyderabad, India").
     * Not the same as preferred locations stored in {@link ProfilePreferredLocation}.
     */
    @Column(name = "location", length = 150)
    private String location;

    @Column(name = "profile_picture_url", length = 512)
    private String profilePictureUrl;

    /**
     * System-calculated (0–100). Persisted by ProfileCompletionCalculator.
     * Never set from client input.
     */
    @Builder.Default
    @Column(name = "completion_percentage", nullable = false)
    private short completionPercentage = 0;

    /**
     * Tracks the user's progress through the onboarding flow.
     * Managed by the onboarding service — never accepted from client input.
     */
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "onboarding_status", nullable = false, length = 20)
    private OnboardingStatus onboardingStatus = OnboardingStatus.NOT_STARTED;

    /**
     * Signals that this user is open to recruiter discovery.
     * User-controlled. Does NOT contribute to completion_percentage.
     */
    @Builder.Default
    @Column(name = "open_to_work", nullable = false)
    private boolean openToWork = false;

    // =========================================================================
    // Relationships
    // =========================================================================

    /**
     * Section-level visibility settings. Seeded with PUBLIC for all 8 sections on creation.
     * Use ProfileVisibilitySetting to check visibility before returning fields to callers.
     */
    @Builder.Default
    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<ProfileVisibilitySetting> visibilitySettings = new HashSet<>();

    @Builder.Default
    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<Education> educations = new HashSet<>();

    @Builder.Default
    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<Experience> experiences = new HashSet<>();

    /**
     * Profile's skills. Junction to skills master table.
     * Do NOT cascade into Skill — it is a reference/master entity.
     */
    @Builder.Default
    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<ProfileSkill> profileSkills = new HashSet<>();

    // =========================================================================
    // Job-seeker preference collections
    // FK directly to profiles — no intermediary table.
    // =========================================================================

    @Builder.Default
    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<ProfilePreferredJobType> preferredJobTypes = new HashSet<>();

    @Builder.Default
    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<ProfilePreferredWorkMode> preferredWorkModes = new HashSet<>();

    @Builder.Default
    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<ProfilePreferredRole> preferredRoles = new HashSet<>();

    @Builder.Default
    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<ProfilePreferredLocation> preferredLocations = new HashSet<>();

    @Builder.Default
    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<Resume> resumes = new HashSet<>();
}
