import { test, expect } from "@playwright/test";

/**
 * 가입 → 카테고리 선택 → 10문항 풀이 → 결과 페이지의 핵심 시나리오.
 * 정답률은 비결정적 (첫 번째 보기 클릭) — "정답"/"EXP" 문자열 존재만 검증.
 */
test("signup, take quiz, see result", async ({ page }) => {
  const stamp = Date.now();
  const email = `e2e_${stamp}@test.local`;
  const nickname = `e2e_${stamp}`.slice(0, 20);
  const password = "password1234";

  // 1) 가입
  await page.goto("/signup");
  await page.getByLabel("이메일").fill(email);
  await page.getByLabel(/닉네임/).fill(nickname);
  await page.getByLabel(/비밀번호/).fill(password);
  await page.getByRole("button", { name: /캐릭터 생성/ }).click();

  // 2) 대시보드 도달
  await expect(page).toHaveURL(/\/dashboard$/);
  await expect(page.getByText(nickname)).toBeVisible();

  // 3) 퀴즈 시작 → 시대 멀티선택(조선 후기) → 선택 시작
  await page.getByRole("link", { name: /오늘의 퀴즈 시작/ }).click();
  await expect(page).toHaveURL(/\/quiz$/);
  await page.getByTestId("era-chip-JOSEON_LATE").click();
  await page.getByTestId("start-selected").click();

  // 4) 10문항 풀이 — 보기 클릭 시 즉시 채점·자동 진행 (피드백 딜레이)
  await page.waitForURL(/\/quiz\/play$/);
  for (let i = 1; i <= 10; i++) {
    await expect(page.getByText(`${i} / 10`)).toBeVisible();
    await page.getByRole("button").filter({ hasText: /^1\./ }).first().click();
  }

  // 5) 결과 페이지
  await page.waitForURL(/\/quiz\/result$/, { timeout: 20_000 });
  await expect(page.getByText(/정답/)).toBeVisible();
  await expect(page.getByText(/EXP/)).toBeVisible();
});
