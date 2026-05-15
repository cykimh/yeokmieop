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
- **PostgreSQL 17** (개발: docker-compose, 운영: Railway/Supabase)
- **Docker** 멀티스테이지 빌드
- **배포**: Frontend → Vercel, Backend → Railway (또는 AWS ECS Fargate)
- **CI**: GitHub Actions (build/test/lint per workspace)

### AI Integration
- **Anthropic Claude API** 단일 Provider로 시작 (오답 해설 생성, 신규 문제 생성, 학습 코칭 메시지)
- 모델: `claude-haiku-4-5-20251001` 기본, `claude-sonnet-4-6`은 고난도 해설용
- **Prompt Caching** 필수 적용 (문제 풀, 시스템 프롬프트 캐시)
- Provider 추상화 인터페이스는 두지 않음 (YAGNI) — 멀티 프로바이더 필요 시점에 도입

---

## 2. Monorepo 디렉토리 구조

```
yeokmieop/
├── apps/
│   ├── api/                    # Spring Boot 4.0.1 (Gradle Kotlin DSL)
│   │   ├── build.gradle.kts
│   │   ├── settings.gradle.kts
│   │   └── src/main/java/io/yeokmieop/api/
│   │       ├── ApiApplication.java
│   │       ├── auth/           # JWT, Security 설정
│   │       ├── user/           # User, UserStat
│   │       ├── question/       # Question, Category
│   │       ├── attempt/        # AttemptLog, 스탯 업데이트 로직
│   │       ├── gamification/   # Level, Badge, Streak
│   │       ├── ai/             # Claude API 클라이언트
│   │       └── common/         # 공통 예외, 응답 래퍼
│   └── web/                    # Next.js 15
│       ├── package.json
│       ├── next.config.ts
│       └── src/
│           ├── app/            # App Router
│           ├── components/     # UI 컴포넌트
│           ├── features/       # 도메인별 (quiz/, dashboard/, profile/)
│           └── lib/            # API 클라이언트, 유틸
├── infra/
│   ├── docker-compose.yml      # postgres, api, web 로컬 통합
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

## 4. 도메인 모델 초안 (ERD)

```mermaid
erDiagram
    USER ||--|| USER_STAT : has
    USER ||--o{ ATTEMPT_LOG : makes
    USER ||--|| STREAK : maintains
    USER ||--o{ USER_BADGE : earns
    BADGE ||--o{ USER_BADGE : awarded
    CATEGORY ||--o{ QUESTION : contains
    QUESTION ||--o{ ATTEMPT_LOG : answered

    USER {
        uuid id PK
        string email UK
        string nickname UK
        int level
        int exp
        timestamp created_at
    }
    USER_STAT {
        uuid user_id PK,FK
        int str "역사력"
        int int_ "집중력"
        int vit "지속력"
        timestamp updated_at
    }
    CATEGORY {
        bigserial id PK
        string code UK "KR_<ERA> 등"
        string name
        string era "ANCIENT|MEDIEVAL|EARLY_MODERN|MODERN|CONTEMPORARY"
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
    ATTEMPT_LOG {
        bigserial id PK
        uuid user_id FK
        bigint question_id FK
        bool is_correct
        int time_spent_ms
        timestamp attempted_at
    }
    STREAK {
        uuid user_id PK,FK
        int current_streak
        int longest_streak
        date last_active_date
    }
    BADGE {
        bigserial id PK
        string code UK
        string name
        string icon
        jsonb criteria
    }
    USER_BADGE {
        uuid user_id FK
        bigint badge_id FK
        timestamp earned_at
    }
```

**확장성 메모**: `USER_STAT`을 `USER`와 1:1 분리한 이유는 향후 길드/PvP 도입 시 스탯 스냅샷·랭킹을 독립적으로 인덱싱하기 위함.

---

## 5. 능력치 산정 알고리즘 (v0)

| 스탯 | 계산식 (의사코드) |
| --- | --- |
| **STR (사료 해독력)** | `Σ(정답수 × 난이도) / Σ(시도수 × 난이도)` × 100. 카테고리별 가중 평균 |
| **INT (통찰력)** | 동일 난이도 코호트의 평균 풀이 시간 대비 본인 시간의 percentile 역순 (빠를수록 ↑). 30문항 이상 풀이 시 활성화 |
| **VIT (정진력)** | `min(current_streak × 2 + daily_solved_count, 100)`. 미접속 1일 -10, 2일+ 0으로 리셋 |

- **레벨업**: `exp >= 100 × level^1.5`일 때 레벨업, exp 이월
- **경험치**: 정답 +10, 연속 정답 5문항당 +5 보너스, 신규 카테고리 첫 정답 +20
- **관직 등급 (Rank)**: 레벨에서 파생되는 7단계 (백성·향리·현감·군수·관찰사·판서·영의정). `gamification/Rank.java` enum이 SSOT.
- DB 부하 절감: 퀴즈 세션 종료 시점에만 `AttemptLog` 배치 insert + 스탯 1회 재계산 (`@Transactional`)

---

## 6. 단계별 실행 계획 (8주 로드맵)

### Phase 0 — 부트스트랩 (Week 1)
- [ ] Monorepo 초기화 (`pnpm init -w`)
- [ ] `apps/api`: Spring Initializr (Boot 4.0.1, Java 25, Gradle Kotlin DSL) + 기본 패키지 구조
- [ ] `apps/web`: `create-next-app@latest` (App Router, TS, Tailwind v4) + Shadcn/UI init
- [ ] `infra/docker-compose.yml`: postgres:17
- [ ] Flyway 베이스라인 마이그레이션 `V1__init.sql`
- [ ] GitHub Actions: BE(`./gradlew check`), FE(`pnpm -F web build`)
- [ ] `.claude/agents/` 4종 정의

### Phase 1 — 데이터 파이프라인 (Week 2)
- [ ] `data/question-pipeline/`: 한국사 기출 PDF → JSON 파싱 스크립트 (Python + Claude API LLM 파싱)
- [ ] 초기 200문항 시드 데이터 확보
- [ ] `V2__seed_categories.sql`, `V3__seed_questions.sql`

### Phase 2 — 백엔드 코어 (Week 3–4)
- [ ] Auth: `/api/auth/signup`, `/login`, `/refresh` + JWT 필터
- [ ] Question: `GET /api/questions?categoryId=&difficulty=`
- [ ] Attempt: `POST /api/attempts` (세션 단위 배치)
- [ ] Stat: `GET /api/users/me/stats` (레이더 차트 데이터)
- [ ] Gamification: 레벨업/뱃지 부여 이벤트 (도메인 이벤트 + `@EventListener`)
- [ ] springdoc-openapi `/swagger-ui.html` 노출

### Phase 3 — 프론트엔드 코어 (Week 5–6)
- [ ] 로그인/회원가입 + 토큰 저장 (httpOnly 쿠키)
- [ ] Dashboard: 캐릭터 카드 + 스탯 레이더 + 최근 7일 학습 그래프
- [ ] Quiz: 카테고리 선택 → 10문항 세션 → 결과 리포트 → 레벨업 모달
- [ ] Profile: 뱃지 그리드, Streak 캘린더(GitHub contribution 스타일)

### Phase 4 — AI 통합 (Week 7)
- [ ] `ai/ClaudeClient.java`: RestClient 기반 Claude Messages API 호출 (`anthropic-beta: prompt-caching` 헤더)
- [ ] 오답 해설 자동 생성 (Question.explanation이 빈 경우 fallback)
- [ ] 학습 코칭 메시지 (대시보드 상단 1줄 코멘트)

### Phase 5 — 배포 (Week 8)
- [ ] Dockerfile 멀티스테이지 (api: jlink 슬림 JRE / web: standalone build)
- [ ] Vercel(web) + Railway(api + postgres) 배포
- [ ] Sentry 또는 Logback + Better Stack 로그 수집

---

## 7. 에이전트 운영 가이드라인 (CLAUDE.md에 반영할 핵심)

1. **기획 vs 실행 분리 원칙**: Opus가 작성한 `docs/PRD.md`, `docs/ERD.md`가 변경되지 않는 한 Sonnet은 스펙 임의 변경 금지. 스펙 변경이 필요하면 Sonnet은 질문으로 에스컬레이션.
2. **작업 단위**: Coding Agent는 1 PR = 1 도메인 슬라이스 (entity + repo + service + controller + 테스트). 페이즈 횡단 변경 금지.
3. **테스트 의무**: 스탯 계산, 레벨업, 경험치 로직은 **반드시** 단위 테스트 동반. Testcontainers로 PG 통합 테스트.
4. **AI 호출 비용 통제**: 모든 Claude API 호출은 Prompt Caching 적용 + 응답 로깅. 운영 환경 rate limit 별도 설정.
5. **보안**: JWT secret/Claude API key는 절대 커밋 금지. `.env.example`만 버전 관리. `/security-review` 슬래시 명령으로 PR 단위 검사.

---

## 8. Critical Files (이번 Plan 이후 생성/수정 대상)

본 Plan은 코드를 만들지 않음. 다음 세션에서 Sonnet 에이전트가 생성할 파일 목록:

- `CLAUDE.md` — 에이전트 가이드라인
- `README.md`
- `package.json` (pnpm workspace 루트)
- `apps/api/build.gradle.kts`
- `apps/api/settings.gradle.kts`
- `apps/api/src/main/resources/application.yml`
- `apps/api/src/main/resources/db/migration/V1__init.sql`
- `apps/web/package.json`
- `infra/docker-compose.yml`
- `docs/PRD.md`
- `docs/ERD.md`
- `.claude/agents/{pm,architect,coding,qa}.md`

---

## 9. Verification

본 Plan은 문서 산출물이므로 코드 실행 검증은 불필요. 대신 다음 체크리스트로 검토:

- [x] Java 25 + Spring Boot 4.0.1 + Gradle 8.10 Kotlin DSL 조합이 공식적으로 호환되는가? → Spring Boot 4.0 GA 시점 Java 25 toolchain 지원
- [x] Claude API 호출은 RestClient 직접 사용으로 단순화 — SDK 호환성 리스크 제거
- [x] PostgreSQL 17 + Hibernate 7 jsonb 매핑 동작? → Hibernate 7 jsonb 네이티브 지원
- [x] Monorepo에서 Gradle과 pnpm이 독립적으로 동작? → `apps/api`는 Gradle, 그 외는 pnpm
- [x] 사용자가 제시한 스탯 모델(STR/INT/VIT)과 능력치 알고리즘 정의 일치

---

## 10. 열린 질문 (다음 세션에서 결정)

1. 한국 외 시대·국가 콘텐츠 우선순위 (중국·일본·유럽·미국…)
2. 닉네임 중복/욕설 필터 정책
3. 비회원 체험 모드 허용 여부 (전환율 vs 데이터 정확성 트레이드오프)
4. 관직 승급 시 보상 연출 수준(모달/효과음/이미지)
5. PvP/길드는 v1 범위 외로 명시 — `USER_STAT` 분리 설계로 v2 대비만 해둠
