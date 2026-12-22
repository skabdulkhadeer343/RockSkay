
-- ============================================================================
-- EDUCATIONS
-- profile 1:N educations.
-- Soft-deletable. Both job seekers and recruiters can have education.
-- ============================================================================

CREATE TABLE educations (
                            id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
                            profile_id       UUID         NOT NULL,

                            institution_name VARCHAR(200) NOT NULL,
                            degree           VARCHAR(150),
                            field_of_study   VARCHAR(150),

                            start_date       DATE,
                            end_date         DATE,
                            is_ongoing       BOOLEAN      NOT NULL DEFAULT FALSE,

                            grade            VARCHAR(20),
                            description      TEXT,

                            created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                            created_by       UUID,
                            updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                            updated_by       UUID,
                            deleted_at       TIMESTAMPTZ,
                            deleted_by       UUID,

                            CONSTRAINT fk_educations_profile
                                FOREIGN KEY (profile_id)  REFERENCES profiles(id) ON DELETE CASCADE,
                            CONSTRAINT fk_educations_created_by
                                FOREIGN KEY (created_by)  REFERENCES users(id),
                            CONSTRAINT fk_educations_updated_by
                                FOREIGN KEY (updated_by)  REFERENCES users(id),
                            CONSTRAINT fk_educations_deleted_by
                                FOREIGN KEY (deleted_by)  REFERENCES users(id)
);

-- ============================================================================
-- INDEXES
-- ============================================================================


-- educations
CREATE INDEX idx_educations_profile_id ON educations(profile_id);
CREATE INDEX idx_educations_deleted_at ON educations(deleted_at);
