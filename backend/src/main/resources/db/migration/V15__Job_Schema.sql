-- ============================================================================
-- RockSkay — V15 Jobs & Job Applications Schema
-- ============================================================================

CREATE TABLE jobs (
    id                   UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id           UUID         NOT NULL,
    posted_by_user_id    UUID         NOT NULL,
    role_id              BIGINT,
    location_id          BIGINT,

    title                VARCHAR(200) NOT NULL,
    description          TEXT         NOT NULL,
    job_type             VARCHAR(30)  NOT NULL,
    work_mode            VARCHAR(10)  NOT NULL,

    min_experience_years SMALLINT,
    max_experience_years SMALLINT,
    salary_min           INTEGER,
    salary_max           INTEGER,
    salary_currency      VARCHAR(10),

    status               VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
    application_deadline TIMESTAMPTZ,

    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by           UUID,
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_by           UUID,
    deleted_at           TIMESTAMPTZ,
    deleted_by           UUID,

    CONSTRAINT fk_jobs_company    FOREIGN KEY (company_id)        REFERENCES companies(id),
    CONSTRAINT fk_jobs_posted_by  FOREIGN KEY (posted_by_user_id) REFERENCES users(id),
    CONSTRAINT fk_jobs_role       FOREIGN KEY (role_id)           REFERENCES job_roles(id),
    CONSTRAINT fk_jobs_location   FOREIGN KEY (location_id)       REFERENCES locations(id),
    CONSTRAINT fk_jobs_created_by FOREIGN KEY (created_by)        REFERENCES users(id),
    CONSTRAINT fk_jobs_updated_by FOREIGN KEY (updated_by)        REFERENCES users(id),
    CONSTRAINT fk_jobs_deleted_by FOREIGN KEY (deleted_by)        REFERENCES users(id),

    CONSTRAINT chk_jobs_job_type  CHECK (job_type IN ('FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERNSHIP', 'FREELANCE')),
    CONSTRAINT chk_jobs_work_mode CHECK (work_mode IN ('REMOTE', 'HYBRID', 'ONSITE')),
    CONSTRAINT chk_jobs_status    CHECK (status IN ('DRAFT', 'OPEN', 'CLOSED'))
);

CREATE TABLE job_skills (
    job_id   UUID   NOT NULL,
    skill_id BIGINT NOT NULL,

    PRIMARY KEY (job_id, skill_id),

    CONSTRAINT fk_job_skills_job   FOREIGN KEY (job_id)   REFERENCES jobs(id)   ON DELETE CASCADE,
    CONSTRAINT fk_job_skills_skill FOREIGN KEY (skill_id) REFERENCES skills(id)
);

CREATE TABLE job_applications (
    id                UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id            UUID        NOT NULL,
    applicant_user_id UUID        NOT NULL,
    resume_id         UUID,
    cover_letter      TEXT,
    status            VARCHAR(20) NOT NULL DEFAULT 'APPLIED',

    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by        UUID,
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_by        UUID,
    deleted_at        TIMESTAMPTZ,
    deleted_by        UUID,

    CONSTRAINT uq_job_applications_job_applicant UNIQUE (job_id, applicant_user_id),

    CONSTRAINT fk_ja_job        FOREIGN KEY (job_id)            REFERENCES jobs(id)    ON DELETE CASCADE,
    CONSTRAINT fk_ja_applicant  FOREIGN KEY (applicant_user_id) REFERENCES users(id),
    CONSTRAINT fk_ja_resume     FOREIGN KEY (resume_id)         REFERENCES resumes(id),
    CONSTRAINT fk_ja_created_by FOREIGN KEY (created_by)        REFERENCES users(id),
    CONSTRAINT fk_ja_updated_by FOREIGN KEY (updated_by)        REFERENCES users(id),
    CONSTRAINT fk_ja_deleted_by FOREIGN KEY (deleted_by)        REFERENCES users(id),

    CONSTRAINT chk_ja_status CHECK (status IN (
        'APPLIED', 'REVIEWING', 'SHORTLISTED', 'INTERVIEW', 'OFFERED', 'REJECTED', 'WITHDRAWN'
    ))
);

CREATE INDEX idx_jobs_company_id  ON jobs(company_id);
CREATE INDEX idx_jobs_status      ON jobs(status);
CREATE INDEX idx_jobs_job_type    ON jobs(job_type);
CREATE INDEX idx_jobs_work_mode   ON jobs(work_mode);
CREATE INDEX idx_jobs_role_id     ON jobs(role_id);
CREATE INDEX idx_jobs_location_id ON jobs(location_id);
CREATE INDEX idx_jobs_deleted_at  ON jobs(deleted_at);

CREATE INDEX idx_ja_job_id        ON job_applications(job_id);
CREATE INDEX idx_ja_applicant_id  ON job_applications(applicant_user_id);
CREATE INDEX idx_ja_status        ON job_applications(status);
CREATE INDEX idx_ja_deleted_at    ON job_applications(deleted_at);
