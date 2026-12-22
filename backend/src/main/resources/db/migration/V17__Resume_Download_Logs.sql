-- ============================================================================
-- RockSkay — V17 Resume Download Audit Logs
-- Tracks who downloaded which resume and when (recruiter OTP-verified downloads).
-- ============================================================================

CREATE TABLE resume_download_logs (
    id                    UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    resume_id             UUID        NOT NULL,
    downloaded_by_user_id UUID        NOT NULL,
    downloaded_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_rdl_resume        FOREIGN KEY (resume_id)             REFERENCES resumes(id) ON DELETE CASCADE,
    CONSTRAINT fk_rdl_downloaded_by FOREIGN KEY (downloaded_by_user_id) REFERENCES users(id)
);

CREATE INDEX idx_rdl_resume_id     ON resume_download_logs(resume_id);
CREATE INDEX idx_rdl_downloaded_at ON resume_download_logs(downloaded_at DESC);
