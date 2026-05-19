# 역미없(yeokmieop) — 역사 퀴즈 RPG 웹 서비스 초기 구조 설계

> "역사를 잊은 민족에게 미래는 없다." — 단재 신채호

## Context

시대·국가별 역사 퀴즈를 풀어 **관직 등급(백성 → 영의정)** 을 올리는 RPG형 학습 웹 서비스. (구 자격증 학습 컨셉에서 피벗 — 자격증 대비가 아니라 "역사 RPG"가 정체성). AI Agent 멀티 에이전트 워크플로(Opus 기획 → Sonnet 실행)로 개발 효율을 끌어올린다.

이번 턴의 산출물은 본 Plan 문서 1개이며, 실제 스캐폴딩은 별도 세션에서 Sonnet 코딩 에이전트가 본 문서를 인풋으로 실행한다.

---

## 1. 확정 기술 스택

### Backend (확정 스펙)
| 항목 | 버전/도구 | 비고 |
| --- | --- | --- |
| Build | **Gradle (Kotlin DSL) 8.10+** | Spring Boot 4.0 + Java 25 toolchain 지원 |
| Language | **Java 25 (LTS)** | 2025-09 GA, virtual threads / 패턴 매칭 안정화 |
| Framework | **Spring Boot 4.0.1** | Jakarta EE 11, Spring Framework 7 기반 |
| Security | Spring Security 7 + JWT (jjwt 0.12.x) | Stateless, Access/Refresh 분리 |
| Persistence | Spring Data JPA + Hibernate 7 | |
| Migration | **Flyway** | 코드/스키마 동기화 |
| API Docs | **springdoc-openapi 2.x** | Swagger UI 자동 생성 |
| DB Driver | PostgreSQL JDBC | |
| AI Client | **Spring RestClient** + raw HTTP | SDK 버전 호환 리스크 없음. v2에서 SDK 채택 재검토 가능 |
| Test | JUnit 5, Spring Boot Test, Testcontainers | |

### Frontend
| 항목 | 버전/도구 |
| --- | --- |
| Framework | Next.js 15 (App Router, RSC) |
| Styling | Tailwind CSS v4 |
| UI Kit | Shadcn/UI + Lucide React |
| State | Zustand (퀴즈 진행 상태 클라이언트 보관) |
| Chart | Recharts (스탯 레이더) |
| HTTP | fetch + zod 스키마 검증 |
| Test | Vitest + Playwright (E2E) |

### Database & Infra
- **PostgreSQL 17** (개발: docker-compose 호스트 포트 **5433**, 운영: Railway/Supabase)
- **Docker** 멀티스테이지 빌드
- **배포**: Frontend → Vercel, Backend → Railway (또는 AWS ECS Fargate)
- **CI**: GitHub Actions (build/test/lint per workspace)

### AI Integration
- **Anthropic Claude API** 단일 Provider로 시작 (오답 해설 생성, 학습 코칭 메시지)
- 모델: `claude-haiku-4-5-20251001` 기본, `claude-sonnet-4-6`은 고난도 해설용
- **Prompt Caching** 필수 적용 (시스템 프롬프트 캐시)
- Provider 추상화 인터페이스는 두지 않음 (YAGNI) — 멀티 프로바이더 필요 시점에 도입

---

## 2. Monorepo 디렉토리 구조

```
yeokmieop/
├── apps/
│   ├── api/                    # Spring Boot 4.0.1 (Gradle Kotlin DSL), 포트 8081
│   │   ├── build.gradle.kts
│   │   ├── settings.gradle.kts
│   │   └── src/main/java/io/yeokmieop/api/
│   │       ├── ApiApplication.java
│   │       ├── auth/           # JWT, Security 설정, logout, refresh 회전
│   │       ├── user/           # User, UserStat
│   │       ├── question/       # Question, Category
│   │       ├── attempt/        # AttemptLog, 스탯 업데이트 로직
│   │       ├── gamification/   # Level, Badge, Streak, Rank enum
│   │       ├── ranking/        # 월별 시즌 랭킹
│   │       ├── guestbook/      # 전체 공유 방명록
│   │       ├── ai/             # Claude API 클라이언트, rate limiter
│   │       └── common/         # 공통 예외, 응답 래퍼
│   └── web/                    # Next.js 15
│       ├── package.json
│       ├── next.config.ts
│       └── src/
│           ├── app/            # App Router
│           ├── components/     # UI 컴포넌트
│           ├── features/       # 도메인별 (quiz/, dashboard/, profile/, rank/)
│           └── lib/            # API 클라이언트, 유틸
├── infra/
│   ├── docker-compose.yml      # postgres:17, 호스트 포트 5433
│   └── Dockerfile.{api,web}
├── docs/
│   ├── PRD.md                  # PM Agent 산출물
│   ├── ERD.md                  # Architect Agent 산출물 (Mermaid)
│   ├── API.md                  # OpenAPI 요약
│   └── prompts/                # 에이전트별 시스템 프롬프트
├── data/
│   └── question-pipeline/      # 기출문제 파싱 Python 스크립트 (별도 venv)
├── .claude/
│   ├── agents/                 # PM/Architect/Coding/QA 서브에이전트 정의
│   └── settings.json           # 권한, 훅
├── .github/workflows/
├── CLAUDE.md                   # 프로젝트 에이전트 가이드
├── README.md
└── package.json                # pnpm workspaces 루트 (Gradle은 apps/api에서 독립)
```

**Workspace 도구**: `pnpm workspaces`만 사용 (Turborepo는 BE/FE 빌드 캐시 통합이 필요해질 때 도입). Gradle 멀티프로젝트는 `apps/api` 내부에 한정.

---

## 3. AI Agent 역할 정의

`.claude/agents/`에 서브에이전트 markdown 파일로 정의. CLAUDE.md에서 호출 시점 명시.

| Agent | 모델 | 입력 | 산출물 |
| --- | --- | --- | --- |
| **PM Agent** | Opus 4.7 | 사용자 요구 1-pager | `docs/PRD.md`, 게임 메커니즘 스펙 |
| **Architect Agent** | Opus 4.7 | PRD.md | `docs/ERD.md` (Mermaid), `docs/API.md`, 패키지 트리 |
| **Coding Agent** | Sonnet 4.6 | PRD + ERD + 작업 티켓 | 실제 코드 (entity/repo/service/controller, 컴포넌트) |
| **QA Agent** | Sonnet 4.6 | PR diff | 코드 리뷰 코멘트, 추가 테스트 케이스 |

각 에이전트 프롬프트 템플릿은 `docs/prompts/`에 버전 관리.

---

## 4. 도메인 모델 (ERD 요약)

상세 다이어그램은 `docs/ERD.md` 참조. 핵심 테이블:

```mermaid
erDiagram
    USER ||--|| USER_STAT : has
    USER ||--o{ ATTEMPT_LOG : makes
    USER ||--|| STREAK : maintains
    USER ||--o{ USER_BADGE : earns
    BADGE ||--o{ USER_BADGE : awarded
    CATEGORY ||--o{ QUESTION : contains
    QUESTION ||--o{ ATTEMPT_LOG : answered
    USER ||--o{ GUESTBOOK_ENTRY : writes
    USER ||--o{ REFRESH_TOKEN : owns

    USER {
        uuid id PK
        string email UK
        string nickname UK
        int level
        int exp
        timestamp created_at
    }
    USER_STAT {
        uuid user_id PK_FK
        int str
        int intelligence
        int vit
        timestamp updated_at
    }
    CATEGORY {
        bigserial id PK
        string code UK "KR_<ERA> 등"
        string name
        string era "PREHISTORIC_GOJOSEON|THREE_KINGDOMS|NORTH_SOUTH|GORYEO|JOSEON_EARLY|JOSEON_LATE|ENLIGHTENMENT|JAPANESE_OCCUPATION|CONTEMPORARY"
        string country "ISO2 (KR 등)"
    }
    QUESTION {
        bigserial id PK
        bigint category_id FK
        text content
        jsonb options
        smallint answer_idx
        text explanation
        smallint difficulty
        timestamp created_at
    }
    REFRESH_TOKEN {
        uuid jti PK
        uuid user_id FK
        timestamp expires_at
        timestamp revoked_at
        timestamp created_at
    }
```

**확장성 메모**: `USER_STAT`을 `USER`와 1:1 분리한 이유는 향후 길드/PvP 도입 시 스탯 스냅샷·랭킹을 독립적으로 인덱싱하기 위함.

---

## 5. 능력치 산정 알고리즘 (v0)

| 스탯 | 계산식 (의사코드) |
| --- | --- |
| **STR (사료 해독력)** | `Σ(정답수 × 난이도) / Σ(시도수 × 난이도)` × 100. 카테고리별 가중 평균 |
| **INT (통찰력)** | 동일 난이도 코호트의 평균 풀이 시간 대비 본인 시간의 percentile 역순 (빠를수록 ↑). 30문항 이상 풀이 시 활성화, 미만 시 50 고정 |
| **VIT (정진력)** | `min(current_streak × 2 + daily_solved_count, 100)`. 미접속 1일 -10, 2일+ 0으로 리셋 |

- **레벨업**: `exp >= 100 × level^1.5`일 때 레벨업, exp 이월
- **경험치**: 정답 +10, 연속 정답 5문항당 +5 보너스, 신규 카테고리 첫 정답 +20
- **관직 등급 (Rank)**: 레벨에서 파생되는 7단계 (백성·향리·현감·군수·관찰사·판서·영의정). `gamification/Rank.java` enum이 SSOT.
- DB 부하 절감: 퀴즈 세션 종료 시점에만 `AttemptLog` 배치 insert + 스탯 1회 재계산 (`@Transactional`)

---

## 6. 단계별 실행 계획 (8주 로드맵 + 견고화)

### Phase 0 — 부트스트랩 (Week 1) **[완료]**
- [x] Monorepo 초기화 (`pnpm init -w`)
- [x] `apps/api`: Spring Initializr (Boot 4.0.1, Java 25, Gradle Kotlin DSL) + 기본 패키지 구조
- [x] `apps/web`: `create-next-app@latest` (App Router, TS, Tailwind v4) + Shadcn/UI init
- [x] `infra/docker-compose.yml`: postgres:17 (호스트 포트 5433)
- [x] Flyway 베이스라인 마이그레이션 `V1__init.sql`
- [x] `.claude/agents/` 4종 정의

### Phase 1 — 데이터 파이프라인 (Week 2) **[완료]**
- [x] 초기 100문항 시드 (`V2__seed_questions.sql`, `V3__seed_questions_part2.sql`)
- [x] V4: KR × 5 era 카테고리 매트릭스
- [x] V5: categories country 타입 픽스
- [x] V6: KR × **9시대** 카테고리로 재태깅
- [x] V8: 45문항 추가 (시대별 5문항 균형 보강) → 총 145문항

### Phase 2 — 백엔드 코어 (Week 3–4) **[완료]**
- [x] Auth: `/api/auth/signup`, `/login`, `/refresh`, `/logout` + JWT 필터
- [x] Question: `GET /api/categories`, `GET /api/questions?categoryId=&difficulty=`
- [x] Attempt: `POST /api/quiz/sessions`, `POST /{id}/complete`, `GET /{id}/attempts`
- [x] User: `GET /api/users/me`, `/me/stats`, `/me/streak`, `/me/badges`, `/me/activity`
- [x] Gamification: 레벨업/뱃지 부여, Rank enum 7단계
- [x] Ranking: `GET /api/ranking` (월별 시즌)
- [x] Guestbook: `GET|POST /api/guestbook`
- [x] springdoc-openapi `/swagger-ui.html` 노출 (포트 **8081**)

### Phase 3 — 프론트엔드 코어 (Week 5–6) **[완료]**
- [x] 로그인/회원가입 + 토큰 저장 (localStorage)
- [x] Dashboard: 캐릭터 카드(관직) + 스탯 레이더 + 최근 7일 학습 그래프
- [x] Quiz: 시대 탭(9종) + 국가 칩 선택 → 10문항 세션 → 결과 리포트 → 레벨업 모달
- [x] Profile: 뱃지 그리드, Streak 캘린더

### Phase 4 — AI 통합 (Week 7) **[완료]**
- [x] `ai/ClaudeClient.java`: RestClient 기반 Claude Messages API (`anthropic-beta: prompt-caching` 헤더)
- [x] 오답/정답 해설 자동 생성 (`POST /api/ai/explain`), rate limit 분/일 이중
- [x] 학습 코칭 메시지 `GET /api/dashboard/coaching` (관직 컨텍스트 포함)

### v1 견고화 (Phase 1~4 완료 후) **[완료]**
- [x] GlobalExceptionHandler: `VALIDATION_ERROR` 400, `MALFORMED_REQUEST` 400 등 전 케이스 처리 (Phase 1)
- [x] 인증 수명주기: `V9__refresh_tokens.sql`, refresh 회전/폐기, `POST /api/auth/logout` (Phase 2)
- [x] FE 인증 UX: 401 자동 refresh 재시도, 보호 라우트 가드, 진짜 logout (Phase 3)
- [x] 커버리지 공백: UserController 통합 테스트, HealthController 테스트 (Phase 4)
- [x] SSOT 정합: docs ↔ 코드/마이그레이션 불일치 해소 (Phase 5 — 본 문서 갱신)

### Phase 5 — 배포 (다음 단계)
- [ ] Dockerfile 멀티스테이지 (api: jlink 슬림 JRE / web: standalone build)
- [ ] Vercel(web) + Railway(api + postgres) 배포
- [ ] GitHub Actions CI (gradle test + web build + e2e)
- [ ] Sentry 또는 Logback + Better Stack 로그 수집

---

## 7. v2 백로그 (본 계획 범위 밖)

- `StatCalculator` INT percentile (누적 30문항+ 코호트 구현 — 현재 30문항 미만 시 50 고정은 v0 의도)
- refresh_tokens 만료 정리 스케줄러
- 길드/스터디 그룹
- PvP(실시간 퀴즈 대결)
- 한국 외 국가(중국·일본·유럽 등) 콘텐츠 확장

---

## 8. 에이전트 운영 가이드라인 (CLAUDE.md에 반영할 핵심)

1. **기획 vs 실행 분리 원칙**: Opus가 작성한 `docs/PRD.md`, `docs/ERD.md`가 변경되지 않는 한 Sonnet은 스펙 임의 변경 금지. 스펙 변경이 필요하면 Sonnet은 질문으로 에스컬레이션.
2. **작업 단위**: Coding Agent는 1 PR = 1 도메인 슬라이스 (entity + repo + service + controller + 테스트). 페이즈 횡단 변경 금지.
3. **테스트 의무**: 스탯 계산, 레벨업, 경험치 로직은 **반드시** 단위 테스트 동반. Testcontainers로 PG 통합 테스트.
4. **AI 호출 비용 통제**: 모든 Claude API 호출은 Prompt Caching 적용 + 응답 로깅. 운영 환경 rate limit 별도 설정.
5. **보안**: JWT secret/Claude API key는 절대 커밋 금지. `.env.example`만 버전 관리.

---

## 9. Verification

로컬 기동 확인:

```bash
pnpm infra:up                           # PostgreSQL 17 → localhost:5433
cd apps/api && ./gradlew bootRun        # BE  → http://localhost:8081
pnpm dev:web                            # FE  → http://localhost:3000
```

Swagger UI: `http://localhost:8081/swagger-ui.html`

BE 테스트: `cd apps/api && ./gradlew test` (Testcontainers/OrbStack)

---

## 10. 열린 질문

1. 한국 외 시대·국가 콘텐츠 우선순위 (중국·일본·유럽·미국…)
2. 닉네임 중복/욕설 필터 정책
3. 비회원 체험 모드 허용 여부 (전환율 vs 데이터 정확성 트레이드오프)
4. 관직 승급 시 보상 연출 수준(모달/효과음/이미지)
5. PvP/길드는 v1 범위 외로 명시 — `USER_STAT` 분리 설계로 v2 대비만 해둠
