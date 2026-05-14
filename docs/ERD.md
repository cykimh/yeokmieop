# ERD — 역미업(yeokmieop) v1

> 작성 주체: Architect Agent (Opus). PostgreSQL 17 기준. Flyway 마이그레이션의 단일 소스로 활용.

## 1. 다이어그램

```mermaid
erDiagram
    USERS ||--|| USER_STATS : has
    USERS ||--o{ ATTEMPT_LOGS : makes
    USERS ||--|| STREAKS : maintains
    USERS ||--o{ USER_BADGES : earns
    BADGES ||--o{ USER_BADGES : awarded
    CATEGORIES ||--o{ QUESTIONS : contains
    QUESTIONS ||--o{ ATTEMPT_LOGS : answered
    QUIZ_SESSIONS ||--o{ ATTEMPT_LOGS : groups
    USERS ||--o{ QUIZ_SESSIONS : starts

    USERS {
        uuid id PK
        string email UK
        string nickname UK
        string password_hash
        int level
        int exp
        timestamp created_at
        timestamp updated_at
    }
    USER_STATS {
        uuid user_id PK_FK
        smallint str
        smallint intelligence
        smallint vit
        timestamp updated_at
    }
    CATEGORIES {
        bigserial id PK
        string code UK
        string name
        timestamp created_at
    }
    QUESTIONS {
        bigserial id PK
        bigint category_id FK
        text content
        jsonb options
        smallint answer_idx
        text explanation
        smallint difficulty
        timestamp created_at
    }
    QUIZ_SESSIONS {
        uuid id PK
        uuid user_id FK
        bigint category_id FK
        smallint question_count
        smallint correct_count
        int total_time_ms
        int exp_gained
        timestamp started_at
        timestamp completed_at
    }
    ATTEMPT_LOGS {
        bigserial id PK
        uuid session_id FK
        uuid user_id FK
        bigint question_id FK
        smallint selected_idx
        bool is_correct
        int time_spent_ms
        timestamp attempted_at
    }
    STREAKS {
        uuid user_id PK_FK
        smallint current_streak
        smallint longest_streak
        date last_active_date
    }
    BADGES {
        bigserial id PK
        string code UK
        string name
        string icon
        text description
        jsonb criteria
    }
    USER_BADGES {
        uuid user_id PK_FK
        bigint badge_id PK_FK
        timestamp earned_at
    }
```

## 2. 테이블 명세 (요약)

| 테이블 | 비고 |
| --- | --- |
| `users` | 사용자 계정, 레벨/경험치. `password_hash`는 bcrypt cost=10 |
| `user_stats` | 1:1 분리 (PvP/길드 v2 대비). 컬럼명 `intelligence`는 SQL 예약어 `INT` 회피 |
| `categories` | 자격증 분류. v1엔 `KH_INTRO`(한국사 기초), `KH_ADV`(심화) 2개 시드 |
| `questions` | `options`는 `["선택지1","선택지2","선택지3","선택지4"]` 형태 jsonb. `answer_idx`는 0-base |
| `quiz_sessions` | 10문항 세션 묶음. 결과 리포트의 단위 |
| `attempt_logs` | 개별 풀이 기록. 세션 종료 시 배치 insert |
| `streaks` | 일자 단위 학습 연속성. 매일 자정 배치로 미접속자 정리 |
| `badges` / `user_badges` | 뱃지 마스터/획득 매핑. `criteria`는 jsonb (룰 엔진 입력) |

## 3. 인덱스 전략

- `attempt_logs (user_id, attempted_at desc)` — 사용자별 최근 풀이 조회
- `attempt_logs (question_id)` — 문항별 통계
- `questions (category_id, difficulty)` — 출제 시 필터
- `quiz_sessions (user_id, completed_at desc)` — 대시보드 7일 그래프
- `user_badges (user_id)` — 프로필 뱃지 그리드

## 4. v1 시드 데이터 (V2/V3 마이그레이션)

- `categories`: `KH_INTRO`(한국사 기초), `KH_ADV`(한국사 심화)
- `questions`: 카테고리별 100문항 (총 200), 난이도 1~5 균등 분포
- `badges`: PRD §5.4의 5종

## 5. DDL는 어디에?

실제 DDL은 `apps/api/src/main/resources/db/migration/V1__init.sql` 참조. 본 문서와 DDL이 불일치하면 **DDL이 우선**, 본 문서는 즉시 PR로 갱신.
