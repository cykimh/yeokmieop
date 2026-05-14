-- V1__init.sql : 역미업 v1 초기 스키마
-- PostgreSQL 17

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ===== users =====
CREATE TABLE users (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email           VARCHAR(255) NOT NULL UNIQUE,
    nickname        VARCHAR(40)  NOT NULL UNIQUE,
    password_hash   VARCHAR(100) NOT NULL,
    level           INTEGER      NOT NULL DEFAULT 1,
    exp             INTEGER      NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ===== user_stats =====
CREATE TABLE user_stats (
    user_id         UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    str             SMALLINT NOT NULL DEFAULT 10,
    intelligence    SMALLINT NOT NULL DEFAULT 10,
    vit             SMALLINT NOT NULL DEFAULT 10,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT user_stats_range CHECK (
        str BETWEEN 0 AND 100
        AND intelligence BETWEEN 0 AND 100
        AND vit BETWEEN 0 AND 100
    )
);

-- ===== streaks =====
CREATE TABLE streaks (
    user_id           UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    current_streak    SMALLINT NOT NULL DEFAULT 0,
    longest_streak    SMALLINT NOT NULL DEFAULT 0,
    last_active_date  DATE
);

-- ===== categories =====
CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    code        VARCHAR(30)  NOT NULL UNIQUE,
    name        VARCHAR(100) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ===== questions =====
CREATE TABLE questions (
    id            BIGSERIAL PRIMARY KEY,
    category_id   BIGINT       NOT NULL REFERENCES categories(id) ON DELETE RESTRICT,
    content       TEXT         NOT NULL,
    options       JSONB        NOT NULL,
    answer_idx    SMALLINT     NOT NULL,
    explanation   TEXT,
    difficulty    SMALLINT     NOT NULL CHECK (difficulty BETWEEN 1 AND 5),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_questions_category_difficulty ON questions(category_id, difficulty);

-- ===== quiz_sessions =====
CREATE TABLE quiz_sessions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category_id     BIGINT NOT NULL REFERENCES categories(id),
    question_count  SMALLINT NOT NULL,
    correct_count   SMALLINT,
    total_time_ms   INTEGER,
    exp_gained      INTEGER,
    started_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at    TIMESTAMPTZ
);
CREATE INDEX idx_quiz_sessions_user_completed ON quiz_sessions(user_id, completed_at DESC);

-- ===== attempt_logs =====
CREATE TABLE attempt_logs (
    id             BIGSERIAL PRIMARY KEY,
    session_id     UUID    NOT NULL REFERENCES quiz_sessions(id) ON DELETE CASCADE,
    user_id        UUID    NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    question_id    BIGINT  NOT NULL REFERENCES questions(id),
    selected_idx   SMALLINT NOT NULL,
    is_correct     BOOLEAN  NOT NULL,
    time_spent_ms  INTEGER  NOT NULL,
    attempted_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_attempt_logs_user_time ON attempt_logs(user_id, attempted_at DESC);
CREATE INDEX idx_attempt_logs_question  ON attempt_logs(question_id);

-- ===== badges =====
CREATE TABLE badges (
    id          BIGSERIAL PRIMARY KEY,
    code        VARCHAR(40) NOT NULL UNIQUE,
    name        VARCHAR(100) NOT NULL,
    icon        VARCHAR(100),
    description TEXT,
    criteria    JSONB NOT NULL
);

-- ===== user_badges =====
CREATE TABLE user_badges (
    user_id   UUID   NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    badge_id  BIGINT NOT NULL REFERENCES badges(id) ON DELETE CASCADE,
    earned_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, badge_id)
);
CREATE INDEX idx_user_badges_user ON user_badges(user_id);

-- ===== seed: 카테고리 =====
INSERT INTO categories (code, name) VALUES
    ('KH_INTRO', '한국사 기초'),
    ('KH_ADV',   '한국사 심화');

-- ===== seed: 뱃지 v1 =====
INSERT INTO badges (code, name, icon, description, criteria) VALUES
    ('FIRST_QUIZ', '첫 발걸음',     'footprints',  '첫 퀴즈 세션 완료',                   '{"type":"FIRST_SESSION"}'),
    ('STREAK_7',   '일주일 동행',   'flame',       'streak 7일 달성',                     '{"type":"STREAK","days":7}'),
    ('PERFECT_10', '만점의 맛',     'star',        '10문항 세션 100% 정답',               '{"type":"PERFECT_SESSION","size":10}'),
    ('STR_70',     '역사 박사',     'graduation',  'STR 70 도달',                          '{"type":"STAT_THRESHOLD","stat":"STR","value":70}'),
    ('NIGHT_OWL',  '야행성 학습자', 'moon',        '자정~새벽 4시 사이 퀴즈 3회',         '{"type":"TIME_OF_DAY","start":"00:00","end":"04:00","count":3}');
