-- ============================================================================
-- RockSkay — V16 Posts, Likes & Comments Schema
-- ============================================================================

CREATE TABLE posts (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    author_user_id  UUID         NOT NULL,
    content         TEXT         NOT NULL,
    media_url       VARCHAR(512),
    visibility      VARCHAR(30)  NOT NULL DEFAULT 'PUBLIC',
    likes_count     INTEGER      NOT NULL DEFAULT 0,
    comments_count  INTEGER      NOT NULL DEFAULT 0,

    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_by      UUID,
    deleted_at      TIMESTAMPTZ,
    deleted_by      UUID,

    CONSTRAINT fk_posts_author     FOREIGN KEY (author_user_id) REFERENCES users(id),
    CONSTRAINT fk_posts_created_by FOREIGN KEY (created_by)     REFERENCES users(id),
    CONSTRAINT fk_posts_updated_by FOREIGN KEY (updated_by)     REFERENCES users(id),
    CONSTRAINT fk_posts_deleted_by FOREIGN KEY (deleted_by)     REFERENCES users(id),

    CONSTRAINT chk_posts_visibility CHECK (visibility IN ('PUBLIC', 'CONNECTIONS_ONLY'))
);

CREATE TABLE post_likes (
    post_id    UUID        NOT NULL,
    user_id    UUID        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    PRIMARY KEY (post_id, user_id),

    CONSTRAINT fk_post_likes_post FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
    CONSTRAINT fk_post_likes_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE post_comments (
    id             UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    post_id        UUID        NOT NULL,
    author_user_id UUID        NOT NULL,
    content        TEXT        NOT NULL,

    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_by     UUID,
    deleted_at     TIMESTAMPTZ,
    deleted_by     UUID,

    CONSTRAINT fk_pc_post       FOREIGN KEY (post_id)        REFERENCES posts(id) ON DELETE CASCADE,
    CONSTRAINT fk_pc_author     FOREIGN KEY (author_user_id) REFERENCES users(id),
    CONSTRAINT fk_pc_created_by FOREIGN KEY (created_by)     REFERENCES users(id),
    CONSTRAINT fk_pc_updated_by FOREIGN KEY (updated_by)     REFERENCES users(id),
    CONSTRAINT fk_pc_deleted_by FOREIGN KEY (deleted_by)     REFERENCES users(id)
);

CREATE INDEX idx_posts_author_id      ON posts(author_user_id);
CREATE INDEX idx_posts_created_at     ON posts(created_at DESC);
CREATE INDEX idx_posts_deleted_at     ON posts(deleted_at);
CREATE INDEX idx_pc_post_id           ON post_comments(post_id);
CREATE INDEX idx_pc_deleted_at        ON post_comments(deleted_at);
