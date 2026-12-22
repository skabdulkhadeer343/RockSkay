-- ============================================================================
-- RockSkay — V11 Profile Visibility Settings
-- Section-level visibility replaces the removed global profile_visibility column.
-- One row per (profile_id, section) pair.
-- Defaults to PUBLIC for all sections.
-- The backend seeds 8 rows on profile creation.
-- ============================================================================

CREATE TABLE profile_visibility_settings (
    profile_id UUID        NOT NULL,
    section    VARCHAR(30) NOT NULL,
    visibility VARCHAR(30) NOT NULL DEFAULT 'PUBLIC',

    PRIMARY KEY (profile_id, section),

    CONSTRAINT fk_pvs_profile
        FOREIGN KEY (profile_id) REFERENCES profiles(id) ON DELETE CASCADE,

    CONSTRAINT chk_pvs_section
        CHECK (section IN (
            'HEADLINE', 'BIO', 'LOCATION', 'PROFILE_PICTURE',
            'EDUCATION', 'EXPERIENCE', 'SKILLS', 'CONTACT'
        )),

    CONSTRAINT chk_pvs_visibility
        CHECK (visibility IN ('PUBLIC', 'CONNECTIONS_ONLY', 'PRIVATE'))
);


-- ============================================================================
-- INDEXES
-- ============================================================================

CREATE INDEX idx_pvs_profile_id ON profile_visibility_settings(profile_id);
