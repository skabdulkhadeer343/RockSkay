-- ============================================================================
-- RockSkay — V12 Company Schema
-- companies     : Recruiter-created company pages.
-- company_members: Maps users to companies with a role and status.
-- member_role IN ('OWNER', 'ADMIN', 'RECRUITER')
-- status      IN ('PENDING', 'ACTIVE', 'REJECTED', 'REMOVED')
-- ============================================================================


-- ============================================================================
-- COMPANIES
-- ============================================================================

CREATE TABLE companies (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(200) NOT NULL,
    website     VARCHAR(512),
    industry    VARCHAR(100),
    description TEXT,
    logo_url    VARCHAR(512),

    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_by  UUID,
    deleted_at  TIMESTAMPTZ,
    deleted_by  UUID,

    CONSTRAINT fk_companies_created_by FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT fk_companies_updated_by FOREIGN KEY (updated_by) REFERENCES users(id),
    CONSTRAINT fk_companies_deleted_by FOREIGN KEY (deleted_by) REFERENCES users(id)
);


-- ============================================================================
-- COMPANY_MEMBERS
-- ============================================================================

CREATE TABLE company_members (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id  UUID        NOT NULL,
    user_id     UUID        NOT NULL,
    member_role VARCHAR(30) NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  UUID,
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_by  UUID,
    deleted_at  TIMESTAMPTZ,
    deleted_by  UUID,

    CONSTRAINT uq_company_members       UNIQUE (company_id, user_id),

    CONSTRAINT fk_cm_company            FOREIGN KEY (company_id)  REFERENCES companies(id) ON DELETE CASCADE,
    CONSTRAINT fk_cm_user               FOREIGN KEY (user_id)     REFERENCES users(id),
    CONSTRAINT fk_cm_created_by         FOREIGN KEY (created_by)  REFERENCES users(id),
    CONSTRAINT fk_cm_updated_by         FOREIGN KEY (updated_by)  REFERENCES users(id),
    CONSTRAINT fk_cm_deleted_by         FOREIGN KEY (deleted_by)  REFERENCES users(id),

    CONSTRAINT chk_cm_member_role
        CHECK (member_role IN ('OWNER', 'ADMIN', 'RECRUITER')),

    CONSTRAINT chk_cm_status
        CHECK (status IN ('PENDING', 'ACTIVE', 'REJECTED', 'REMOVED'))
);


-- ============================================================================
-- INDEXES
-- ============================================================================

CREATE INDEX idx_companies_name         ON companies(name);
CREATE INDEX idx_companies_deleted_at   ON companies(deleted_at);

CREATE INDEX idx_cm_company_id          ON company_members(company_id);
CREATE INDEX idx_cm_user_id             ON company_members(user_id);
CREATE INDEX idx_cm_status              ON company_members(status);
CREATE INDEX idx_cm_deleted_at          ON company_members(deleted_at);
