-- ============================================================================
-- RockSkay — V9 Preferences Schema
-- All preference tables FK directly to profiles(id).
-- No job_seeker_preferences intermediary table.
-- ============================================================================


-- ============================================================================
-- PROFILE_PREFERRED_JOB_TYPES
-- Controlled vocabulary: FULL_TIME, PART_TIME, CONTRACT, INTERNSHIP, FREELANCE
-- ============================================================================

CREATE TABLE profile_preferred_job_types (
    profile_id UUID        NOT NULL,
    job_type   VARCHAR(30) NOT NULL,

    PRIMARY KEY (profile_id, job_type),

    CONSTRAINT fk_ppjt_profile
        FOREIGN KEY (profile_id) REFERENCES profiles(id) ON DELETE CASCADE,

    CONSTRAINT chk_ppjt_job_type
        CHECK (job_type IN ('FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERNSHIP', 'FREELANCE'))
);


-- ============================================================================
-- PROFILE_PREFERRED_WORK_MODES
-- Controlled vocabulary: REMOTE, HYBRID, ONSITE
-- ============================================================================

CREATE TABLE profile_preferred_work_modes (
    profile_id UUID        NOT NULL,
    work_mode  VARCHAR(10) NOT NULL,

    PRIMARY KEY (profile_id, work_mode),

    CONSTRAINT fk_ppwm_profile
        FOREIGN KEY (profile_id) REFERENCES profiles(id) ON DELETE CASCADE,

    CONSTRAINT chk_ppwm_work_mode
        CHECK (work_mode IN ('REMOTE', 'HYBRID', 'ONSITE'))
);


-- ============================================================================
-- PROFILE_PREFERRED_ROLES
-- role_id is BIGINT to match job_roles(id).
-- ============================================================================

CREATE TABLE profile_preferred_roles (
    profile_id UUID   NOT NULL,
    role_id    BIGINT NOT NULL,

    PRIMARY KEY (profile_id, role_id),

    CONSTRAINT fk_ppr_profile
        FOREIGN KEY (profile_id) REFERENCES profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_ppr_role
        FOREIGN KEY (role_id) REFERENCES job_roles(id)
);


-- ============================================================================
-- PROFILE_PREFERRED_LOCATIONS
-- location_id is BIGINT to match locations(id).
-- ============================================================================

CREATE TABLE profile_preferred_locations (
    profile_id  UUID   NOT NULL,
    location_id BIGINT NOT NULL,

    PRIMARY KEY (profile_id, location_id),

    CONSTRAINT fk_ppl_profile
        FOREIGN KEY (profile_id) REFERENCES profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_ppl_location
        FOREIGN KEY (location_id) REFERENCES locations(id)
);
