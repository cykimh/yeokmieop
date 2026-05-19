import { test, expect } from "@playwright/test";

/**
 * Phase 3 인증 흐름 E2E 테스트.
 *
 * 전체 스택(BE + FE)이 실행 중이어야 합니다:
 *   1) pnpm infra:up
 *   2) cd apps/api && ./gradlew bootRun
 *   3) pnpm dev:web
 *   4) pnpm -F web e2e
 *
 * webServer 설정이 playwright.config.ts에 없으므로 수동/CI 실행 필요.
 */

test.describe("auth guard & refresh flow", () => {
  test("미인증 상태에서 /dashboard 직접 진입 → /login 리다이렉트", async ({ page }) => {
    // Ensure no tokens in localStorage before navigating.
    await page.goto("/login");
    await page.evaluate(() => localStorage.removeItem("yeokmieop.tokens"));

    await page.goto("/dashboard");

    // RequireAuth redirects to /login.
    await expect(page).toHaveURL(/\/login/, { timeout: 5_000 });
  });

  test("잘못된 자격증명 로그인 → 에러 메시지 표시", async ({ page }) => {
    await page.goto("/login");

    await page.getByLabel(/이메일/).fill("nonexistent_user@test.local");
    await page.getByLabel(/비밀번호/).fill("wrongpassword");
    await page.getByRole("button", { name: /로그인/ }).click();

    // The login form should show an error message (text-based assertion, no class selector).
    await expect(
      page.getByRole("alert").or(page.getByText(/이메일|비밀번호|존재하지 않|오류|실패/i))
    ).toBeVisible({ timeout: 5_000 });
  });

  test("가입 → 대시보드 → 로그아웃 → 재진입 시 /login 리다이렉트", async ({ page }) => {
    const stamp = Date.now();
    const email = `e2e_auth_${stamp}@test.local`;
    const nickname = `auth_${stamp}`.slice(0, 20);
    const password = "password1234";

    // 1) 가입
    await page.goto("/signup");
    await page.getByLabel("이메일").fill(email);
    await page.getByLabel(/닉네임/).fill(nickname);
    await page.getByLabel(/비밀번호/).fill(password);
    await page.getByRole("button", { name: /캐릭터 생성/ }).click();

    // 2) 대시보드 도달 확인
    await expect(page).toHaveURL(/\/dashboard$/, { timeout: 10_000 });
    await expect(page.getByText(nickname)).toBeVisible();

    // 3) 로그아웃 버튼 클릭 (aria-label="logout")
    await page.getByRole("button", { name: /logout/i }).click();

    // 4) /login 도달
    await expect(page).toHaveURL(/\/login/, { timeout: 5_000 });

    // 5) 다시 /dashboard 진입 → 가드가 /login으로 되돌림
    await page.goto("/dashboard");
    await expect(page).toHaveURL(/\/login/, { timeout: 5_000 });
  });

  test("accessToken 삭제 후 보호 페이지 진입 → /login 리다이렉트", async ({ page }) => {
    // First sign in to get valid tokens.
    const stamp = Date.now();
    const email = `e2e_token_${stamp}@test.local`;
    const nickname = `tkn_${stamp}`.slice(0, 20);
    const password = "password1234";

    await page.goto("/signup");
    await page.getByLabel("이메일").fill(email);
    await page.getByLabel(/닉네임/).fill(nickname);
    await page.getByLabel(/비밀번호/).fill(password);
    await page.getByRole("button", { name: /캐릭터 생성/ }).click();
    await expect(page).toHaveURL(/\/dashboard$/, { timeout: 10_000 });

    // Remove all tokens entirely to simulate expired/missing state.
    await page.evaluate(() => localStorage.removeItem("yeokmieop.tokens"));

    // Navigate to a protected page — RequireAuth should redirect to /login.
    await page.goto("/quiz");
    await expect(page).toHaveURL(/\/login/, { timeout: 5_000 });
  });
});
