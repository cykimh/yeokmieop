# ERD — 역미없(yeokmieop) v1

> 작성 주체: Architect Agent (Opus). PostgreSQL 17 기준. Flyway 마이그레이션의 단일 소스로 활용.
> 본 문서가 마이그레이션 SQL과 불일치하면 **SQL이 우선**, 본 문서를 즉시 갱신.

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
    USERS ||--o{ GUESTBOOK_ENTRIES : writes
    USERS ||--o{ REFRESH_TOKENS : owns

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
        string era
        string country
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
    GUESTBOOK_ENTRIES {
        bigserial id PK
        uuid user_id FK
        varchar body
        timestamp created_at
    }
    REFRESH_TOKENS {
        uuid jti PK
        uuid user_id FK
        timestamp expires_at
        timestamp revoked_at
        timestamp created_at
    }
```

## 2. 테이블 명세 (요약)

| 테이블 | 비고 |
| --- | --- |
| `users` | 사용자 계정, 레벨/경험치. `password_hash`는 bcrypt cost=10 |
| `user_stats` | 1:1 분리 (PvP/길드 v2 대비). 컬럼명 `intelligence`는 SQL 예약어 `INT` 회피 |
| `categories` | (era × country) 2D 매트릭스. v1: `KR` × 9시대(`KR_PREHISTORIC_GOJOSEON` ~ `KR_CONTEMPORARY`). `UNIQUE(era, country)` 복합 제약 |
| `questions` | `options`는 `["선택지1","선택지2","선택지3","선택지4"]` 형태 jsonb. `answer_idx`는 0-base |
| `quiz_sessions` | 10문항 세션 묶음. 결과 리포트의 단위 |
| `attempt_logs` | 개별 풀이 기록. 세션 종료 시 배치 insert |
| `streaks` | 일자 단위 학습 연속성 |
| `badges` / `user_badges` | 뱃지 마스터/획득 매핑. `criteria`는 jsonb (룰 엔진 입력) |
| `guestbook_entries` | 전체 공유 방명록 피드. `body` 최대 500자. V7 추가 |
| `refresh_tokens` | refresh 토큰 서버측 폐기/회전 지원. `jti` UUID PK, `revoked_at` NULL이면 유효. V9 추가 |

## 3. 인덱스 전략

- `attempt_logs (user_id, attempted_at desc)` — 사용자별 최근 풀이 조회
- `attempt_logs (question_id)` — 문항별 통계
- `questions (category_id, difficulty)` — 출제 시 필터
- `quiz_sessions (user_id, completed_at desc)` — 대시보드 7일 그래프
- `user_badges (user_id)` — 프로필 뱃지 그리드
- `guestbook_entries (created_at desc)` — 방명록 최신순 피드
- `refresh_tokens (user_id)`, `refresh_tokens (expires_at)` — 만료/폐기 조회

## 4. v1 시드 데이터 (V2/V3/V6/V8 마이그레이션)

- `categories`: V1 임시 `KH_INTRO`/`KH_ADV` → V4에서 5 era → **V6에서 KR × 9시대**로 최종 재태깅
  - 9개 코드: `KR_PREHISTORIC_GOJOSEON`, `KR_THREE_KINGDOMS`, `KR_NORTH_SOUTH`, `KR_GORYEO`, `KR_JOSEON_EARLY`, `KR_JOSEON_LATE`, `KR_ENLIGHTENMENT`, `KR_JAPANESE_OCCUPATION`, `KR_CONTEMPORARY`
- `questions`: V2/V3에서 한국사 100문항 시드 → V6에서 9시대 재태깅, **V8에서 45문항 추가 (시대별 5문항 균형 보강)** → 총 145문항
- `badges`: V1 시드 5종 (`FIRST_QUIZ`, `STREAK_7`, `PERFECT_10`, `STR_70`, `NIGHT_OWL`)

## 5. 관직 등급 (Rank) — DB 비저장, enum 파생

`User.level` 정수에서 `gamification/Rank.java` enum으로 derive. 등급 변경은 enum 한 줄 수정으로 처리.

| 등급 | 레벨 범위 |
| --- | --- |
| 백성 (COMMONER) | 1–5 |
| 향리 (HYANGNI) | 6–10 |
| 현감 (HYEONGAM) | 11–15 |
| 군수 (GUNSU) | 16–20 |
| 관찰사 (GWANCHALSA) | 21–25 |
| 판서 (PANSEO) | 26–30 |
| 영의정 (YEONGUIJEONG) | 31+ |

## 6. DDL는 어디에?

실제 DDL은 `apps/api/src/main/resources/db/migration/V1__init.sql` ~ `V9__refresh_tokens.sql` 참조. 본 문서와 DDL이 불일치하면 **DDL이 우선**, 본 문서는 즉시 PR로 갱신.
