# 역미업 (yeokmieop)

자격증(우선 한국사) 학습을 RPG 스탯/레벨/뱃지로 게이미피케이션한 웹 서비스.

## 구성

- `apps/api` — Spring Boot 4.0.1 (Java 25, Gradle Kotlin DSL)
- `apps/web` — Next.js 15 (App Router, Tailwind v4, Shadcn/UI)
- `infra/` — docker-compose (PostgreSQL 17)
- `docs/` — PRD, ERD, API 명세
- `data/question-pipeline/` — 기출문제 파싱 스크립트
- `.claude/agents/` — PM/Architect/Coding/QA 서브에이전트

## 빠른 시작

### 사전 요구
- Java 25 (JDK)
- Node.js ≥ 20.18
- pnpm 9.12+
- Docker

### 실행
```bash
cp .env.example .env
pnpm install                    # FE deps
pnpm infra:up                   # PostgreSQL 17
cd apps/api && ./gradlew bootRun  # BE  → http://localhost:8080
pnpm dev:web                    # FE  → http://localhost:3000
```

### Swagger UI
`http://localhost:8080/swagger-ui.html`

## 문서

- [PLAN.md](./PLAN.md) — 전체 로드맵 (8주)
- [docs/PRD.md](./docs/PRD.md) — 제품 요구사항
- [docs/ERD.md](./docs/ERD.md) — 도메인 모델
- [docs/API.md](./docs/API.md) — REST API 요약
- [CLAUDE.md](./CLAUDE.md) — 에이전트 가이드

## 라이선스

미정 (v1 출시 전 결정).
