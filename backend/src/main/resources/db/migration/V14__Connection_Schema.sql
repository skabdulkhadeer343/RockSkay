-- ============================================================================
-- RockSkay — V14 Connections Schema
-- Professional networking connections between users.
-- One row per user pair (enforced via normalized LEAST/GREATEST unique index).
-- status IN ('PENDING', 'ACCEPTED', 'REJECTED')
-- ============================================================================

CREATE TABLE connections (
    id           UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    requester_id UUID        NOT NULL,
    recipient_id UUID        NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_by   UUID,
    deleted_at   TIMESTAMPTZ,
    deleted_by   UUID,

    CONSTRAINT fk_connections_requester  FOREIGN KEY (requester_id) REFERENCES users(id),
    CONSTRAINT fk_connections_recipient  FOREIGN KEY (recipient_id) REFERENCES users(id),
    CONSTRAINT fk_connections_created_by FOREIGN KEY (created_by)   REFERENCES users(id),
    CONSTRAINT fk_connections_updated_by FOREIGN KEY (updated_by)   REFERENCES users(id),
    CONSTRAINT fk_connections_deleted_by FOREIGN KEY (deleted_by)   REFERENCES users(id),

    CONSTRAINT chk_connections_not_self  CHECK (requester_id <> recipient_id),
    CONSTRAINT chk_connections_status    CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED'))
);

CREATE UNIQUE INDEX uq_connections_pair
    ON connections (LEAST(requester_id, recipient_id), GREATEST(requester_id, recipient_id))
    WHERE deleted_at IS NULL;

CREATE INDEX idx_connections_requester ON connections(requester_id);
CREATE INDEX idx_connections_recipient ON connections(recipient_id);
CREATE INDEX idx_connections_status    ON connections(status);
CREATE INDEX idx_connections_deleted_at ON connections(deleted_at);
