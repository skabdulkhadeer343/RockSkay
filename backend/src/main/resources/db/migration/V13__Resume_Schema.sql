-- ============================================================================
-- RockSkay — V13 Resume Schema
-- profile 1:N resumes. Soft-deletable.
-- File storage is external (S3 / GCS). This table stores metadata only.
-- Resume parsing is NOT implemented here — extensible for later.
-- ============================================================================

CREATE TABLE resumes (
    id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    profile_id   UUID         NOT NULL,

    file_name    VARCHAR(255) NOT NULL,
    file_url     VARCHAR(512) NOT NULL,
    file_size    BIGINT,
    is_primary   BOOLEAN      NOT NULL DEFAULT FALSE,

    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_by   UUID,
    deleted_at   TIMESTAMPTZ,
    deleted_by   UUID,

    CONSTRAINT fk_resumes_profile
        FOREIGN KEY (profile_id) REFERENCES profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_resumes_created_by
        FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT fk_resumes_updated_by
        FOREIGN KEY (updated_by) REFERENCES users(id),
    CONSTRAINT fk_resumes_deleted_by
        FOREIGN KEY (deleted_by) REFERENCES users(id)
);

-- ============================================================================
-- INDEXES
-- ============================================================================

CREATE INDEX idx_resumes_profile_id ON resumes(profile_id);
CREATE INDEX idx_resumes_deleted_at ON resumes(deleted_at);
