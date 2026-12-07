import { expect, test } from "@playwright/test";

test("expired sessions offer a path back to registration", async ({ page }) => {
  await page.route("**/v1/me", route => route.fulfill({ status: 401, json: {} }));
  await page.route("**/v1/me/result", route => route.fulfill({ status: 401, json: {} }));
  await page.route("**/v1/rankings**", route => route.fulfill({ json: { rows: [], next_cursor: null } }));

  await page.goto("/review");
  await expect(page.getByRole("link", { name: "참가 정보 등록하기" })).toBeVisible();
  await expect(page.getByText("서울 강남구")).toHaveCount(0);
  await expect(page.getByRole("checkbox")).toHaveCount(0);

  await page.goto("/result");
  await expect(page.getByRole("link", { name: "참가 시작하기" })).toBeVisible();
  await expect(page.getByRole("button", { name: "결과 다시 불러오기" })).toHaveCount(0);

  await page.goto("/ranking");
  await expect(page.getByRole("main").getByText("참가하면 내 순위를 확인할 수 있어요.")).toBeVisible();
  await expect(page.getByRole("main").getByText("내 순위 계산 중")).toHaveCount(0);
});

test("a temporary result error still offers retry", async ({ page }) => {
  let requests = 0;
  await page.route("**/v1/me/result", route => {
    requests += 1;
    return route.fulfill({ status: 503, json: {} });
  });
  await page.goto("/result");
  await page.getByRole("button", { name: "결과 다시 불러오기" }).click();
  await expect.poll(() => requests).toBe(2);
});
