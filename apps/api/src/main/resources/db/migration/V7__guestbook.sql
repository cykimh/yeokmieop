-- V7__guestbook.sql : 전체 공유 방명록 (대시보드 피드)

CREATE TABLE guestbook_entries (
    id          BIGSERIAL PRIMARY KEY,
    user_id     UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    body        VARCHAR(500) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_guestbook_created_desc ON guestbook_entries (created_at DESC);
