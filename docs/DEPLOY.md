# 배포 가이드

## (a) Railway — API

### Dockerfile 빌드
Railway는 레포 루트를 빌드 컨텍스트로 사용한다. `infra/railway.toml`이 `infra/Dockerfile.api`를 가리키므로 별도 설정 없이 Dockerfile 빌드가 선택된다.

### 필수 환경 변수

| 변수 | 설명 |
|------|------|
| `DB_URL` | PostgreSQL JDBC URL (`jdbc:postgresql://host:5432/db`). Railway PostgreSQL 플러그인 연결 시 Variable Reference로 매핑. |
| `DB_USERNAME` | DB 사용자명 |
| `DB_PASSWORD` | DB 비밀번호 |
| `JWT_SECRET` | 32자 이상 랜덤 문자열 (HMAC-SHA256 서명 키) |
| `ANTHROPIC_API_KEY` | Claude API 키 |
| `APP_CORS_ALLOWED_ORIGINS` | 웹 프론트 도메인 (예: `https://yeokmieop.vercel.app`). 쉼표로 복수 가능. |
| `SPRING_PROFILES_ACTIVE` | `prod` 고정 (ECS 구조화 로깅 활성화) |

`PORT`는 Railway가 자동 주입한다. Dockerfile ENTRYPOINT가 `${PORT:-8081}`로 따른다.

헬스체크 경로: `/actuator/health`

### Flyway 마이그레이션
앱 부팅 시 자동으로 `V1~V9` 마이그레이션을 적용한다. 별도 처리 불필요.

---

## (b) Vercel — Web

- Root Directory: 모노레포 루트 (변경 없음)
- Framework: Next.js (자동 감지, `vercel.json` `framework` 필드로 명시)
- 설치 커맨드: `pnpm install --frozen-lockfile`
- 빌드 커맨드: `pnpm -F web build`
- 출력 디렉토리: `apps/web/.next`

### 환경 변수

| 변수 | 설명 |
|------|------|
| `NEXT_PUBLIC_API_BASE_URL` | 배포된 Railway API URL (예: `https://yeokmieop-api.up.railway.app`). 미설정 시 same-origin rewrite를 사용하지만 프로덕션에서는 API 도메인 명시 권장. |

---

## (c) 보안 원칙

- `JWT_SECRET`, `ANTHROPIC_API_KEY`, DB 비밀번호는 절대 커밋 금지.
- `.env.example`만 버전 관리 대상. 실제 값은 Railway/Vercel 대시보드 또는 Secret Manager에 저장.
- CI는 Testcontainers를 사용하므로 외부 DB 없이 단위·통합 테스트가 돌아간다.

---

## (d) 로컬 Docker 빌드 확인

```bash
# API 이미지 빌드 (빌드 컨텍스트 = 레포 루트)
docker build -f infra/Dockerfile.api -t yeok-api:local .

# 컨테이너 실행 (로컬 DB 연결 가정)
docker run --rm -p 8081:8081 \
  -e DB_URL=jdbc:postgresql://host.docker.internal:5433/yeokmieop \
  -e DB_USERNAME=yeokmieop \
  -e DB_PASSWORD=changeme \
  -e JWT_SECRET=local-dev-secret-32-characters-ok \
  -e ANTHROPIC_API_KEY=dummy \
  yeok-api:local

# Web 이미지 빌드
docker build -f infra/Dockerfile.web -t yeok-web:local .
docker run --rm -p 3000:3000 yeok-web:local
```
