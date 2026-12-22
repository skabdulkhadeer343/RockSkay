-- ============================================================================
-- RockSkay — V2 Profile Schema
-- PostgreSQL
-- ============================================================================

-- ============================================================================
-- PROFILES
-- 1:1 with users. Auto-created on registration.
-- completion_percentage : backend-owned (0–100). Never accepted from client.
-- onboarding_status     : managed by onboarding service. Never accepted from client.
-- open_to_work          : user-controlled. Signals recruiter discoverability.
-- ============================================================================

CREATE TABLE profiles (
    id                    UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id               UUID         NOT NULL UNIQUE,

    headline              VARCHAR(220),
    bio                   TEXT,
    location              VARCHAR(150),
    profile_picture_url   VARCHAR(512),

    open_to_work          BOOLEAN      NOT NULL DEFAULT FALSE,
    completion_percentage SMALLINT     NOT NULL DEFAULT 0,
    onboarding_status     VARCHAR(20)  NOT NULL DEFAULT 'NOT_STARTED',

    created_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_by            UUID,
    deleted_at            TIMESTAMPTZ,
    deleted_by            UUID,

    CONSTRAINT fk_profiles_user
        FOREIGN KEY (user_id)    REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_profiles_created_by
        FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT fk_profiles_updated_by
        FOREIGN KEY (updated_by) REFERENCES users(id),
    CONSTRAINT fk_profiles_deleted_by
        FOREIGN KEY (deleted_by) REFERENCES users(id),

    CONSTRAINT chk_completion_pct
        CHECK (completion_percentage BETWEEN 0 AND 100),
    CONSTRAINT chk_onboarding_status
        CHECK (onboarding_status IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED'))
);


-- ============================================================================
-- INDEXES
-- ============================================================================

CREATE INDEX idx_profiles_user_id          ON profiles(user_id);
CREATE INDEX idx_profiles_deleted_at       ON profiles(deleted_at);
CREATE INDEX idx_profiles_onboarding       ON profiles(onboarding_status);
CREATE INDEX idx_profiles_open_to_work     ON profiles(open_to_work);
