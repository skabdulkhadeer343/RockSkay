
-- ============================================================================
-- EXPERIENCES
-- profile 1:N experiences.
-- Soft-deletable. Common to all profile types.
-- ============================================================================

CREATE TABLE experiences (
                             id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
                             profile_id   UUID         NOT NULL,

                             company_name VARCHAR(200) NOT NULL,
                             job_title    VARCHAR(150) NOT NULL,
                             location     VARCHAR(150),
                             work_mode    VARCHAR(10),

                             start_date   DATE         NOT NULL,
                             end_date     DATE,
                             is_current   BOOLEAN      NOT NULL DEFAULT FALSE,

                             description  TEXT,

                             created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                             created_by   UUID,
                             updated_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                             updated_by   UUID,
                             deleted_at   TIMESTAMPTZ,
                             deleted_by   UUID,

                             CONSTRAINT fk_experiences_profile
                                 FOREIGN KEY (profile_id) REFERENCES profiles(id) ON DELETE CASCADE,
                             CONSTRAINT fk_experiences_created_by
                                 FOREIGN KEY (created_by) REFERENCES users(id),
                             CONSTRAINT fk_experiences_updated_by
                                 FOREIGN KEY (updated_by) REFERENCES users(id),
                             CONSTRAINT fk_experiences_deleted_by
                                 FOREIGN KEY (deleted_by) REFERENCES users(id),

                             CONSTRAINT chk_experience_work_mode
                                 CHECK (work_mode IN ('REMOTE', 'HYBRID', 'ONSITE'))
);

-- ============================================================================
-- INDEXES
-- ============================================================================


-- experiences
CREATE INDEX idx_experiences_profile_id ON experiences(profile_id);
CREATE INDEX idx_experiences_deleted_at ON experiences(deleted_at);
