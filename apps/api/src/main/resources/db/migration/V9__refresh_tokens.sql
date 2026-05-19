-- V9__refresh_tokens.sql : refresh 토큰 서버측 폐기/회전 지원
-- 만료된 row 정리(scheduled purge)는 후속 백로그. 현재는 expires_at 인덱스로 대비만.

CREATE TABLE refresh_tokens (
    jti         UUID        PRIMARY KEY,
    user_id     UUID        NOT NULL REFERENCES users(id),
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked_at  TIMESTAMPTZ NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_refresh_tokens_user_id    ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_expires_at ON refresh_tokens(expires_at);
