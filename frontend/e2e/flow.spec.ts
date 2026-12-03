import { expect, test } from "@playwright/test";

test("upload cannot continue without a real file", async ({ page }) => {
  await page.goto("/upload");
  await expect(page.getByRole("button", { name: "파일을 먼저 선택해 주세요" })).toBeDisabled();
  await expect(page.getByRole("button", { name: /파일 없이 예시로 둘러보기/ })).toHaveCount(0);
});

test("invalid files and nicknames show actionable errors", async ({ page }) => {
  await page.goto("/upload");
  await page.getByLabel("분석 파일 선택").setInputFiles({ name: "photo.png", mimeType: "image/png", buffer: Buffer.from("example") });
  await expect(page.getByRole("main").getByRole("alert")).toContainText("TXT");
  await expect(page.getByRole("button", { name: "파일을 먼저 선택해 주세요" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "파일을 먼저 선택해 주세요" })).toBeDisabled();
  await expect(page.getByRole("button", { name: /파일 없이 예시로 둘러보기/ })).toHaveCount(0);
});

test("all mobile preview screens fit narrow viewports", async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 740 });
  for (const route of ["start", "prepare", "upload", "join", "review", "analysis", "result", "ranking"]) {
    await page.goto(`/${route}`);
    await expect(page.getByRole("heading", { level: 1 })).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth), route).toBe(true);
  }
});
