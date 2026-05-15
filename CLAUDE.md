# CLAUDE.md — 역미없(yeokmieop) 에이전트 가이드

> "역사를 잊은 민족에게 미래는 없다." — 단재 신채호. 줄임말 "역미없"이 프로젝트의 정체성이다.
>
> 이 문서는 Claude(및 Claude Code 서브에이전트)가 본 프로젝트에서 어떻게 동작해야 하는지를 정의한다.
> 사람이 직접 읽는 README와 별도로, 에이전트의 행동 규약을 다룬다.

## 0. 단일 진실의 원천 (SSOT)

다음 순서로 우선한다. 충돌 시 윗줄이 이긴다.

1. `apps/api/src/main/resources/db/migration/*.sql` (실제 스키마)
2. `docs/PRD.md`, `docs/ERD.md`, `docs/API.md`
3. `PLAN.md` (루트, 전체 로드맵)
4. 본 `CLAUDE.md`

`docs/` 또는 `PLAN.md`와 실제 코드가 불일치하면, **에이전트는 우선 사용자에게 보고**하고 임의로 양쪽 어느 한 곳을 손대지 않는다.

## 1. 멀티 에이전트 워크플로

| Agent | 모델 | 트리거 | 산출물 |
| --- | --- | --- | --- |
| **PM** | Opus 4.7 | 새 기능 아이디어, KPI 검토 | `docs/PRD.md` 갱신 |
| **Architect** | Opus 4.7 | 모델 변경, API 변경 | `docs/ERD.md`, `docs/API.md`, 패키지 트리 |
| **Coding** | Sonnet 4.6 | "구현해줘", 티켓 단위 작업 | 실제 코드 + 테스트 |
| **QA** | Sonnet 4.6 | PR 리뷰, 버그 재현 | 리뷰 코멘트, 추가 테스트 |

서브에이전트 정의는 `.claude/agents/`. 시스템 프롬프트는 `docs/prompts/`에서 버전 관리.

**원칙**: PRD/ERD/API가 변경되지 않는 한 Coding은 스펙 임의 변경 금지. 변경 필요 시 사용자에게 에스컬레이션.

## 2. 작업 단위 (Coding Agent)

- 1 PR = 1 도메인 슬라이스 (entity + repository + service + controller + 단위 테스트)
- 페이즈를 횡단하는 변경 금지 (예: BE 슬라이스 PR에서 FE 컴포넌트 동시 수정 금지)
- 신규 의존성 추가 시 PR 본문에 사유 명시 + 라이선스 확인

## 3. 코드 규약

### Backend (Java 25, Spring Boot 4.0.1)
- 패키지: `io.yeokmieop.api.<domain>` (auth, user, question, attempt, gamification, ai, common)
- Entity는 `record` 대신 class + JPA. DTO는 `record` 사용.
- 트랜잭션: 쓰기 경로에 `@Transactional` 명시. 읽기는 `@Transactional(readOnly = true)`.
- 예외: `common/exception/`에 도메인 예외, `@RestControllerAdvice`로 전역 핸들링.
- Lombok 금지 (Java 25 record + sealed로 충분). 가독성을 위한 명시적 코드 선호.

### Frontend (Next.js 15, TS strict)
- App Router. Server Component 기본, 상호작용 필요 시 `"use client"`.
- 디렉토리: `src/features/<domain>/`에 도메인별 컴포넌트/훅, `src/components/ui/`에 Shadcn.
- API 통신: `src/lib/api.ts`의 fetch 래퍼 + zod 스키마 검증.
- 상태: 서버 상태는 RSC + cache, 클라이언트 상태는 Zustand (퀴즈 진행).

### 테스트
- 스탯 계산 / 레벨업 / 경험치 로직은 **단위 테스트 의무**.
- DB 통합 테스트는 Testcontainers PostgreSQL 17.
- FE E2E는 Playwright, 핵심 시나리오만 (회원가입 → 첫 퀴즈 → 결과).

## 4. AI 호출 규약

- 모든 Claude API 호출은 `apps/api/src/main/java/io/yeokmieop/api/ai/`의 `ClaudeClient` 경유.
- 구현: Spring RestClient + raw HTTP (`/v1/messages`). SDK 의존 없음.
- **Prompt Caching 필수**: 시스템 프롬프트에 `cache_control: ephemeral` + `anthropic-beta: prompt-caching` 헤더.
- 모델: 기본 `claude-haiku-4-5-20251001`, 고난도 해설만 `claude-sonnet-4-6`.
- 모든 호출/응답은 로그 (개인정보 제외). 토큰 사용량은 `logs/ai_usage.jsonl` 형태로 적재 검토.
- 시스템 프롬프트는 "역사 학습 코치"(자격증 문구 금지). 코칭 프롬프트는 `Rank` 컨텍스트를 포함하되 직접 호명은 자연스럽게 녹인다 (`AiService.buildCoachingPrompt`).
- Provider 추상화 인터페이스는 두지 않음 (YAGNI). 멀티 프로바이더가 실제로 필요해진 시점에 도입.

## 5. 보안

- `JWT_SECRET`, `ANTHROPIC_API_KEY`, DB 비밀번호는 **절대 커밋 금지**. `.env.example`만 버전 관리.
- 새 파일 작성 시 git에 들어가기 전 `git status`로 확인.
- PR 머지 전 `/security-review` 슬래시 명령 실행 권장.

## 6. 로컬 개발 흐름

```bash
# 1) DB 실행
pnpm infra:up

# 2) BE
cd apps/api && ./gradlew bootRun

# 3) FE (별도 터미널)
pnpm dev:web
```

## 7. 자주 묻는 결정 (사람을 부르지 말고 이렇게 하라)

- **마이그레이션 파일 명명**: `V<숫자>__<snake_case_설명>.sql`. 숫자는 단조 증가.
- **신규 도메인 추가**: 패키지 디렉토리 + entity + repository + service + controller + flyway 마이그레이션 + 단위 테스트, 한 PR에 묶기.
- **OpenAPI 어노테이션**: Controller 메서드에 `@Operation`, `@ApiResponse` 명시.
- **관직 등급 변경**: `gamification/Rank.java` enum이 SSOT. DB 변경 없이 enum 한 줄 수정으로 밸런스. FE 미러는 `apps/web/src/features/rank/rank.ts`.
- **신규 시대·국가 카테고리 추가**: V<N>__add_<country>_categories.sql 마이그레이션으로 `(era, country)` 셀 추가. `UNIQUE(era, country)` 제약 준수.

## 8. 사용자가 부를 때 (에스컬레이션)

- 스펙 변경(PRD/ERD/API)이 필요한 결정
- 신규 외부 서비스/SDK 도입
- 데이터 마이그레이션 중 데이터 유실 가능성이 있는 작업
- 보안 정책 변경 (인증/인가/암호화)
