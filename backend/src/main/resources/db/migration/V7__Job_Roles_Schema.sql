
-- ============================================================================
-- JOB_ROLES  (master / reference table)
-- BIGINT IDENTITY — reference data, not a domain entity.
-- Seeded in V3. Used for preferred roles in job-seeker preferences.
-- ============================================================================

CREATE TABLE job_roles (
                           id         BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                           name       VARCHAR(100) NOT NULL UNIQUE,
                           is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
                           created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                           created_by UUID,
                           updated_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                           updated_by UUID
);



-- ============================================================================
-- INDEXES
-- ============================================================================

-- job_roles
CREATE INDEX idx_job_roles_name      ON job_roles(name);
CREATE INDEX idx_job_roles_is_active ON job_roles(is_active);



-- ============================================================================
-- SEED
-- ============================================================================

INSERT INTO job_roles (name) VALUES
                                 ('Backend Developer'),
                                 ('Frontend Developer'),
                                 ('Full Stack Developer'),
                                 ('Android Developer'),
                                 ('iOS Developer'),
                                 ('Mobile Developer'),
                                 ('Data Engineer'),
                                 ('Data Scientist'),
                                 ('ML Engineer'),
                                 ('AI Engineer'),
                                 ('DevOps Engineer'),
                                 ('Cloud Engineer'),
                                 ('Site Reliability Engineer'),
                                 ('QA Engineer'),
                                 ('Security Engineer'),
                                 ('UI/UX Designer'),
                                 ('Product Manager'),
                                 ('Project Manager'),
                                 ('Technical Recruiter'),
                                 ('Engineering Manager'),
                                 ('Software Architect'),
                                 ('Tech Lead');
