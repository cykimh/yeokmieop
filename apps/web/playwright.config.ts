import { defineConfig, devices } from "@playwright/test";

/**
 * E2E는 BE/FE를 미리 띄운 상태에서 실행한다.
 *   1) `pnpm infra:up` — PostgreSQL
 *   2) `cd apps/api && ./gradlew bootRun` — :8080
 *   3) `pnpm dev:web` — :3000
 *   4) `pnpm -F web e2e`
 */
export default defineConfig({
  testDir: "./e2e",
  fullyParallel: false,           // 가입 시퀀스 충돌 방지 위해 직렬
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? "github" : "list",
  use: {
    baseURL: process.env.E2E_BASE_URL ?? "http://localhost:3000",
    trace: "on-first-retry",
    screenshot: "only-on-failure",
    locale: "ko-KR",
    timezoneId: "Asia/Seoul",
  },
  projects: [
    {
      name: "chromium",
      use: { ...devices["Desktop Chrome"] },
    },
  ],
});
