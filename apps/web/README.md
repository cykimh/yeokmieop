# yeokmieop-web

Next.js 15 (App Router) / Tailwind v4 / TypeScript strict.

## 개발

```bash
pnpm install        # 루트에서 1회
pnpm dev:web        # → http://localhost:3000
pnpm -F web typecheck
pnpm -F web lint
pnpm -F web build
```

## 디렉토리

- `src/app/` — App Router 페이지
- `src/components/` — 공용 UI (Shadcn 컴포넌트는 차후 `pnpx shadcn@latest add`로 추가)
- `src/features/{quiz,dashboard,profile}/` — 도메인별 컴포넌트/훅
- `src/lib/` — API 클라이언트, 유틸

## 환경변수

`apps/web/.env.local` 또는 루트 `.env`에:

```
NEXT_PUBLIC_API_BASE_URL=http://localhost:8080
```
