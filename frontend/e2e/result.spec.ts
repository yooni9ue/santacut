import { expect, test, type Page } from "@playwright/test";
import { readFile } from "node:fs/promises";
import { judgmentCards, judgmentRecap, naughtyJudgmentCards } from "../src/test/judgment-deck";

// The recap stream (SSE) is unavailable in these tests, so the dance and the result page take the recap polling path they mock below.
test.beforeEach(async ({ page }) => {
  await page.route("**/v1/me/recap/events", route => route.fulfill({ status: 503, json: { code: "ANALYSIS_STREAM_LIMIT" } }));
});

test("결과 이미지를 저장하고 링크를 공유한다", async ({ page }) => {
  await page.addInitScript(() => {
    const calls: { url?: string; files?: string[] }[] = [];
    Object.defineProperty(window, "shareCalls", { value: calls });
    Object.defineProperty(navigator, "canShare", { value: () => true });
    Object.defineProperty(navigator, "share", { configurable: true, value: async (data: ShareData) => {
      calls.push({ url: data.url, files: data.files?.map(file => `${file.name}:${file.type}`) });
    } });
  });
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 8245, verdict: "기록이 꽤 다정해요.", comment: "오늘도 따뜻했어요.", archetype: { code: "HOT_COCOA_COURIER", name: "핫초코 배달부" }, rank: 3, tied: true, eta: "2026-12-26T03:24:00Z", delivery_sequence: 4, computed_at: "2026-11-17T00:00:00Z", ranking_pending: false, stage: "PREVIEW" } }));
  await page.route("**/v1/csrf", route => route.fulfill({ json: { headerName: "X-XSRF-TOKEN", token: "test-token" } }));
  const shareUrl = "http://127.0.0.1:3100/s/test-share";
  let shareRequests = 0;
  await page.route("**/v1/shares", route => {
    shareRequests++;
    expect(route.request().headers()["x-xsrf-token"]).toBe("test-token");
    expect(route.request().postDataJSON()).toEqual({ include_quote: false });
    return route.fulfill({ json: { token: "test-share", url: "https://api-dev.santacut.me/s/test-share", imageUrl: "https://api-dev.santacut.me/s/test-share/image.png" } });
  });
  await page.route("**/s/test-share/image.png", route => route.fulfill({
    contentType: "image/png",
    body: Buffer.from("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/lXQAAAAASUVORK5CYII=", "base64"),
  }));
  await page.route("**/v1/rankings**", route => route.fulfill({ json: { season_year: 2026, participant_count: 1, computed_at: null, stage: "PREVIEW", rows: [{ nickname: "테스터", rank: 3, tied: true, score_hundredths: 8245, eta: null, eta_date: "2026-12-26" }], next_cursor: null } }));
  await page.goto("/result");
  await expect(page.getByRole("main").getByText(/82\.45/)).toBeVisible();
  await expect(page.getByRole("main").getByText("공동 3위", { exact: true })).toBeVisible();
  expect(shareRequests).toBe(0);
  await page.getByRole("button", { name: "공유 카드 링크 만들기" }).click();
  await expect(page.getByRole("button", { name: "인스타 공유" })).toHaveCount(0);
  await page.getByRole("button", { name: "링크 공유", exact: true }).click();
  expect(await page.evaluate(() => Reflect.get(window, "shareCalls"))).toEqual([
    { url: shareUrl, files: undefined },
  ]);
  const [download] = await Promise.all([
    page.waitForEvent("download"),
    page.getByRole("link", { name: "이미지 저장" }).click(),
  ]);
  expect(download.suggestedFilename()).toBe("santacut-result.png");
  await page.evaluate(() => {
    Object.defineProperty(navigator, "share", { value: undefined });
    Object.defineProperty(navigator, "clipboard", { value: { writeText: async (url: string) => {
      Object.defineProperty(window, "copiedLink", { value: url });
    } } });
  });
  await page.getByRole("button", { name: "링크 공유", exact: true }).click();
  await expect(page.getByRole("status")).toContainText("링크를 복사했어요");
  expect(await page.evaluate(() => Reflect.get(window, "copiedLink"))).toBe(shareUrl);
  expect(shareRequests).toBe(1);
});


/** Opens the deck's contents list and picks the row whose name matches. */
async function openCard(page: Page, name: RegExp) {
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  if (!(await deck.getByLabel("카드 목차").isVisible())) await deck.getByRole("button", { name: "목차", exact: true }).click();
  await deck.getByLabel("카드 목차").getByRole("button", { name }).click();
}

type Top = { rank: number | null; top_percent: number | null; rank_label: string };
const ranked: Top = { rank: 48213, top_percent: 38, rank_label: "참가자 126,000명 중 48,213등 · 상위 38%" };
const pendingTop: Top = { rank: null, top_percent: null, rank_label: "곧 나올 등수" };
const bands = [["PREMIUM", "굴뚝 프리패스", "90+"], ["GIFT_DEPARTED", "썰매 탑승 완료", "75~89"], ["SCRAPED_THROUGH", "굴뚝에 걸쳐서 통과", "65~74"], ["ONE_STEP_SHORT", "내년 맨 앞줄 대기", "55~64"], ["OFF_LIST", "내년 다크호스", "50~54"], ["COAL", "대기만성형", "≤49"]]
  .map(([code, label, range]) => ({ code, label, range, current: code === "SCRAPED_THROUGH" }));
const base = (top: Top) => ({ width: 1080, height: 1920, score_text: "72.40", ...top });
// Recap v2 shape with neutral example strings (no real chat text).
const numbersCard = (top: Top) => ({ ...base(top), kind: "NUMBERS", total: 126000, teaser: "올해 단톡방에 보낸 말풍선은…", message_count: 3412, big_value: "3,412개",
  comparison: "나를 뺀 4명 평균의 2.4배 · 이 방 참여자 5명 중 1위", longest_streak_days: 23, streak_line: "최장 23일 연속 단톡 출근", santa_aside: "조용할 틈을 안 주는 타입",
  details: ["이 방 참여자 5명 중 1위", "제일 바쁜 달 8월 · 40개"] });
const statCards = (top: Top) => [
  { ...base(top), kind: "STAT", stat: "TIME", metric_key: "peak_hour", teaser: "올해 가장 자주 출몰한 시간은…", big_value: "밤 11시", caption: "자기 전 수다가 하루 중 최고치",
    comparison: null, secondary_line: "새벽 비율 31% · 보통 사람의 5.2배", santa_aside: "내일의 나한테 졸음 떠넘김", reveal: "SLOT", secondary_metric_key: "night_ratio",
    chart: { type: "bar24", values: [3, 1, 0, 0, 0, 0, 0, 2, 5, 8, 9, 12, 14, 10, 9, 8, 9, 11, 15, 18, 22, 26, 31, 40], highlight: 23 } },
  { ...base(top), kind: "STAT", stat: "HABIT", metric_key: "phrase_q", teaser: "올해 제일 많이 친 입버릇은…", big_value: "'메리크리스마스'", caption: "2위랑 격차가 꽤 남",
    comparison: "방 평균의 10배 이상", secondary_line: "올해 1,234번 침 · 2위 '진짜' 31번", santa_aside: "이 말 들리면 다들 나인 줄 앎", reveal: "FLIP", chart: null, secondary_metric_key: null,
    ranking: ["'메리크리스마스' 1,234번", "'진짜' 31번", "'ㄱ?' 19번", "'ㅇㅋ' 12번", "'헐' 9번"], details: ["ㅋㅎ 4,210개", "최고 17연타"] },
  { ...base(top), kind: "STAT", stat: "DAYS", metric_key: "busiest_day_multiple", teaser: "가장 불탔던 하루엔…", big_value: "하루 214개", caption: "8월의 어느 날이었음",
    comparison: "내 평소의 12배", secondary_line: "올해 출석 187일", santa_aside: "그날 단톡은 사실상 개인 방송", reveal: "COUNT_UP", secondary_metric_key: null,
    chart: { type: "bar12", values: [250, 240, 260, 270, 280, 290, 300, 420, 280, 270, 260, 292], highlight: 7 } },
];
const evidenceCard = (top: Top, kind: string, quote: string | null) => ({ ...base(top), kind, ordinal: 1, quote, dim_tag: null,
  kicker: kind === "CUT" ? "나쁜 짓" : "착한 짓", side: kind === "CUT" ? "NAUGHTY" : "NICE", sent_at: quote ? "2026-03-16 13:56" : null,
  chip_text: quote ? "'ㄱ?' 19번" : "물음표 살포율 34%", chip_note: quote ? "내 최다 입버릇" : "말풍선 12개 중 1개꼴",
  label: kind === "CUT" ? "물음표장인상" : "약속발사상", line: "판은 늘 여기서 열렸다. 거절은 받아 본 적 없는 사람이다." });
const personaCard = (top: Top) => ({ ...base(top), kind: "PERSONA", kicker: "올해의 단톡 캐릭터", title: "약속 발사대", persona_line: "설명은 길게 하고 답장은 짧게 닫는 사람.",
  traits: ["최고 17연타", "ㅋㅎ 4,210개", "평균 11자"], archetype_code: "CAROL_LEADER", archetype_name: "갑자기 약속 잡는 애", type_percent: 12, hero_quote: "○○이는 언제 가능?", hero_chip_text: "'ㄱ?' 19번" });
const verdictCard = (top: Top) => ({ ...base(top), kind: "VERDICT", teaser: "그래서 산타의 올해 판정은…", verdict: "착한 아이", passed: true, score: 72.4, cut: 65,
  cut_distance: "+7.40", cut_distance_value: 7.4, grade: "굴뚝에 걸쳐서 통과", grade_code: "SCRAPED_THROUGH", verdict_line: "물음표 들고 다니다 결국 판을 다 깔아 준 한 해",
  delivery_eta: top.rank == null ? null : "2026-12-24T17:24:00Z", delivery_label: top.rank == null ? null : "12월 25일 새벽", delivery_note: null, stamp: "겨우 실었다", band_position: 2, bands });
const conclusionCard = (top: Top) => ({ ...base(top), kind: "CONCLUSION", verdict: "착한 아이", passed: true, grade: "굴뚝에 걸쳐서 통과", grade_code: "SCRAPED_THROUGH",
  band_tag: "걸쳐서통과", band_position: 2, title: "약속 발사대", archetype_code: "CAROL_LEADER", archetype_name: "갑자기 약속 잡는 애", type_percent: 12,
  hero_quote: "○○이는 언제 가능?", hero_chip_text: "ㅋㅎ 639개", final_line: `약속은 네가 쏘고 ${top.rank_label}.`, santa_memo: "내년에도 'ㄱ?' 소리 보이면 산타가 제일 먼저 알아본다.",
  cut_distance: "+7.40", friend_call: "우리 방에서 나보다 착한 애 나와",
  highlights: [{ label: "말풍선", value: "3,412개" }, { label: "단톡 지분", value: "41%" }, { label: "최장 연속", value: "23일" }, { label: "올해 ㅋㅎ", value: "4,210개" }],
  best_nice: { label: "약속발사상", quote: "○○이는 언제 가능?", chip_text: "'ㄱ?' 19번" }, worst_naughty: { label: "물음표장인상", quote: null, chip_text: "물음표 살포율 34%" } });
function recapDeck(assessment: string, top: Top = ranked) {
  const cards = [numbersCard(top), ...statCards(top), evidenceCard(top, "REASON", "○○이는 언제 가능?"), evidenceCard(top, "CUT", null), personaCard(top), verdictCard(top), conclusionCard(top)]
    .map((card, index) => ({ ...card, index }));
  return { assessment_id: assessment, skin: "GIFT", score: 72.4, score_text: "72.40", share_text: "서버 공유 문구", rank: top.rank, top_percent: top.top_percent,
    ranking_pending: top.rank == null, gift_eligible: true, delivery_sequence: top.rank, cards };
}

test("새 결과는 선물 판정 카드와 리캡 덱을 보이고 결론 카드를 PNG로 저장한다", async ({ page }) => {
  await page.route("**/v1/me/result", route => route.fulfill({ json: {
    score_hundredths: 7240, verdict: "선물 실었다", rank: 2, tied: true, delivery_sequence: 3,
    eta: "2026-12-24T15:30:00Z", ranking_pending: false, recap_available: true,
  } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: { ...recapDeck("test-assessment"), rank: 2, delivery_sequence: 3 } }));
  await page.goto("/result");
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  await expect(deck.getByRole("region", { name: "산타 판정" })).toContainText("착한 아이");
  await expect(deck.locator(".flow-gift-verdict")).toHaveCount(1);
  await expect(deck.getByRole("button", { name: "올해의 숫자 카드 저장" })).toBeVisible();
  await expect(deck.getByText("자세한 분석 보기")).toHaveCount(0);
  await expect(deck.locator(".flow-recap-top strong")).toContainText("01 / 09");
  await expect(deck.locator(".flow-recap-stage .flow-recap-kicker")).toHaveText("올해의 숫자");
  await expect(deck.locator(".flow-recap-stage .flow-recap-card-top")).toContainText("참가자 126,000명 중 48,213등 · 상위 38%");
  await expect(deck.locator(".flow-recap-report")).toHaveCount(0);
  await expect(page.getByText("농담 빼고 보기")).toHaveCount(0);
  await expect(page.getByText("산타 조서 더 보기")).toHaveCount(0);
  await expect(deck.getByRole("progressbar", { name: "카드 진행" })).toHaveAttribute("aria-valuetext", "9장 가운데 1장 · 올해의 숫자");
  // Find cards by their names instead of assuming fixed slots in the deck.
  await openCard(page, /최종 판정$/);
  await expect(deck.locator(".flow-recap-stage .flow-recap-kicker")).toHaveText("최종 판정");
  await expect(deck.locator(".flow-recap-stage").getByRole("heading", { name: "착한 아이" })).toBeVisible();
  // The verdict card puts the score against the cut on one gauge and counts the deck's good and naughty deeds.
  await expect(deck.locator(".flow-recap-stage").getByRole("img", { name: "점수 72.40점, 선물 컷 65점과 차이 +7.40점" })).toBeVisible();
  await expect(deck.locator(".flow-recap-stage").getByRole("region", { name: "착한 짓 1장, 나쁜 짓 1장" })).toContainText("약속발사상");
  await expect(deck.locator(".flow-recap-stage .flow-recap-verdict-quote")).toContainText("물음표 들고 다니다 결국 판을 다 깔아 준 한 해");
  await openCard(page, /착한 짓 · 약속발사상$/);
  await expect(deck.locator(".flow-recap-stage .flow-recap-card")).toHaveClass(/is-side-nice/);
  await expect(deck.locator(".flow-recap-stage").getByText("○○이는 언제 가능?")).toBeVisible();
  await expect(deck.locator(".flow-recap-stage").getByText("3월 16일 13:56")).toBeVisible();
  await openCard(page, /나쁜 짓 · 물음표장인상$/);
  await expect(deck.locator(".flow-recap-stage .flow-recap-card")).toHaveClass(/is-side-naughty/);
  await openCard(page, /^09\s*결론$/);
  await expect(deck.getByLabel("카드 목차")).toHaveCount(0);
  await expect(deck.locator(".flow-recap-top strong")).toContainText("09 / 09");
  // The summary poster has no kicker; its stamp band says what it is.
  await expect(deck.locator(".flow-recap-stage .flow-concl-eyebrow")).toHaveText("2026 산타 장부 결산");
  // The share card itself says 착한 아이 and the arrival, so the saved PNG keeps them (owner report 2026-12-15).
  await expect(deck.locator(".flow-recap-stage").getByRole("heading", { name: "착한 아이" })).toBeVisible();
  await expect(deck.locator(".flow-recap-stage .flow-recap-delivery")).toHaveText("선물 도착 예정 12월 25일 새벽");
  const [download] = await Promise.all([
    page.waitForEvent("download"),
    deck.getByRole("button", { name: "결론 카드 저장" }).click(),
  ]);
  expect(download.suggestedFilename()).toBe("santacut-recap-09.png");
  const image = await readFile(await download.path());
  expect(image.subarray(1, 4).toString()).toBe("PNG");
  expect(image.readUInt32BE(16)).toBe(1080);
  expect(image.readUInt32BE(20)).toBe(1920);
});

test("리캡 카드를 손으로 밀면 애니메이션 없이 바로 다음 카드로 바뀐다", async ({ page }) => {
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true, dossier_available: false } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: recapDeck("swipe-motion") }));
  await page.goto("/result");
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  const stage = deck.locator(".flow-recap-stage");
  await expect(deck.locator(".flow-recap-top strong")).toContainText("01 / 09");
  await stage.evaluate(element => {
    const touch = (type: "touchstart" | "touchmove", x: number) => {
      const point = { clientX: x, clientY: 200 };
      const event = new Event(type, { bubbles: true, cancelable: true });
      Object.defineProperties(event, { touches: { value: [point] }, changedTouches: { value: [point] } });
      element.dispatchEvent(event);
    };
    touch("touchstart", 280);
    touch("touchmove", 170);
  });
  // No slide motion (owner rule 2026-12-17): the card does not follow the finger and no neighbour is drawn.
  await expect(stage.locator(".flow-recap-slide.is-neighbor")).toHaveCount(0);
  await expect(deck.locator(".flow-recap-top strong")).toContainText("01 / 09");
  await stage.evaluate(element => {
    const event = new Event("touchend", { bubbles: true, cancelable: true });
    Object.defineProperties(event, { touches: { value: [] }, changedTouches: { value: [{ clientX: 170, clientY: 200 }] } });
    element.dispatchEvent(event);
  });
  await expect(deck.locator(".flow-recap-top strong")).toContainText("02 / 09");
  await expect(stage.locator(".flow-recap-slide.is-neighbor")).toHaveCount(0);
  await expect(page.getByRole("button", { name: "← 이전" })).toBeEnabled();
  await openCard(page, /^09\s*결론$/);
  await expect(deck.locator(".flow-recap-top strong")).toContainText("09 / 09");
  await expect(page.getByRole("button", { name: "다음 →" })).toBeDisabled();
});

test("리캡 카드는 오른쪽을 누르면 다음, 왼쪽 3분의 1을 누르면 이전 카드로 가고 화살표 키로도 넘긴다", async ({ page }) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: recapDeck("tap-zones") }));
  await page.goto("/result");
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  const card = deck.locator(".flow-recap-stage .flow-recap-card");
  const counter = deck.locator(".flow-recap-top strong");
  await expect(counter).toContainText("01 / 09");
  const box = (await card.boundingBox())!;
  await card.click({ position: { x: box.width * .8, y: box.height / 2 } });
  await expect(counter).toContainText("02 / 09");
  await card.click({ position: { x: box.width * .1, y: box.height / 2 } });
  await expect(counter).toContainText("01 / 09");
  await deck.locator(".flow-recap-stage").press("ArrowRight");
  await expect(counter).toContainText("02 / 09");
  await expect(deck.getByRole("button", { name: "자동 넘김" })).toHaveCount(0);
});

test("리캡 덱은 시간이 지나도 수동으로 넘길 때까지 현재 카드에 머문다", async ({ page }) => {
  await page.clock.install();
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: recapDeck("manual-only") }));
  await page.goto("/result");
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  const counter = deck.locator(".flow-recap-top strong");
  await expect(counter).toContainText("01 / 09");
  await expect(deck.getByRole("button", { name: "자동 넘김" })).toHaveCount(0);
  await page.clock.runFor(20_000);
  await expect(counter).toContainText("01 / 09");
  await deck.getByRole("button", { name: "다음 →" }).click();
  await expect(counter).toContainText("02 / 09");
});

/**
 * Watches the live card's copy for [ms] without any input: every block that was once fully shown must stay shown,
 * and by the end every block is shown. Returns the blocks that faded out again and those still hidden at the end.
 */
async function watchCard(page: Page, ms = 3_000) {
  return page.evaluate(duration => new Promise<{ faded: string[]; hidden: string[]; text: string }>(resolve => {
    const card = document.querySelector(".flow-recap-stage .flow-recap-card")!;
    const blocks = Array.from(card.querySelectorAll<HTMLElement>(".flow-recap-copy > *"));
    const name = (block: HTMLElement) => `${block.className}: ${block.textContent?.slice(0, 20)}`;
    const shown = new Set<HTMLElement>();
    const faded = new Set<string>();
    const opacity = (block: HTMLElement) => { let value = 1; for (let node: HTMLElement | null = block; node && node !== card; node = node.parentElement) value *= Number(getComputedStyle(node).opacity); return value; };
    const start = performance.now();
    const tick = () => {
      for (const block of blocks) {
        const value = opacity(block);
        if (value >= .5) shown.add(block);
        else if (shown.has(block) && value < .5) faded.add(name(block));
      }
      if (performance.now() - start < duration) requestAnimationFrame(tick);
      else resolve({ faded: [...faded], hidden: blocks.filter(block => opacity(block) < .5).map(name), text: card.textContent ?? "" });
    };
    tick();
  }), ms);
}

test("리캡 카드 글은 클릭하지 않아도 사라지지 않는다: 첫 장, 반쯤 걸친 덱, 다음 장 (owner report 2026-12-15)", async ({ page }) => {
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: recapDeck("reveal-stays") }));
  await page.goto("/result");
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  const stage = deck.locator(".flow-recap-stage");
  await expect(deck.locator(".flow-recap-top strong")).toContainText("01 / 09");
  // Landing: nothing on the first card fades once shown.
  let watched = await watchCard(page);
  expect(watched.faded).toEqual([]);
  expect(watched.hidden).toEqual([]);
  expect(watched.text).toContain("3,412개");
  // Half of the stage on screen, then all of it: the text that was shown never fades out again.
  await stage.evaluate(element => { const box = element.getBoundingClientRect(); window.scrollBy(0, box.top + box.height * .5 - window.innerHeight); });
  watched = await watchCard(page);
  expect(watched.faded).toEqual([]);
  expect(watched.hidden).toEqual([]);
  await stage.scrollIntoViewIfNeeded();
  watched = await watchCard(page);
  expect(watched.faded).toEqual([]);
  expect(watched.hidden).toEqual([]);
  // The first card lands on screen, so it may have played its reveal; it is whole by now (hidden is empty above).
  // The next card may animate in, but nothing it shows goes away and it is whole within 3 seconds.
  await deck.getByRole("button", { name: "다음 →" }).click();
  await expect(deck.locator(".flow-recap-top strong")).toContainText("02 / 09");
  watched = await watchCard(page);
  expect(watched.faded).toEqual([]);
  expect(watched.hidden).toEqual([]);
  expect(watched.text).toContain("밤 11시");
  // With the stage scrolled half off the top, the next card still ends up whole.
  await stage.evaluate(element => { const box = element.getBoundingClientRect(); window.scrollBy(0, box.top + box.height * .6); });
  await deck.locator(".flow-recap-stage").press("ArrowRight");
  await expect(deck.locator(".flow-recap-top strong")).toContainText("03 / 09");
  watched = await watchCard(page);
  expect(watched.faded).toEqual([]);
  expect(watched.hidden).toEqual([]);
});

test("카드 문장을 쓰는 동안에는 쓰는 중 문구 없이 쓰는 중 자리 카드를 두고 공유 도구를 감췄다가 다 쓰면 채운다", async ({ page }) => {
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true, dossier_available: false } }));
  let written = false;
  await page.route("**/v1/me/recap", route => {
    const full = recapDeck("writing");
    return route.fulfill({ json: !written
      ? { ...full, cards: full.cards.slice(0, 4), ranking_pending: true, recap_pending: true, report: null, report_pending: false }
      : { ...full, recap_pending: false, report: null, report_pending: false } });
  });
  await page.clock.install();
  await page.goto("/result");
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  await expect(deck.locator(".flow-recap-top strong")).toContainText("01 / 05");
  // The "산타가 남은 카드를 쓰는 중이에요" pill above the deck is gone (owner request 2026-12-16).
  await expect(deck.getByText("산타가 남은 카드를 쓰는 중이에요")).toHaveCount(0);
  await expect(deck.getByRole("button", { name: /카드 저장$/ })).toHaveCount(0);
  await openCard(page, /산타가 쓰는 중인 카드$/);
  await expect(deck.getByRole("article", { name: "산타가 쓰는 중인 카드" })).toBeVisible();
  await expect(deck.getByRole("article", { name: "산타가 쓰는 중인 카드" })).toContainText("산타가 착한 짓·나쁜 짓 장부를 정리하는 중");
  await expect(deck.getByRole("article", { name: "산타가 쓰는 중인 카드" })).toContainText("벌써 카드 4장 도착");
  written = true;
  await page.clock.runFor(3_100);
  await expect(deck.locator(".flow-recap-top strong")).toContainText("05 / 09");
  await expect(deck.getByRole("article", { name: "산타가 쓰는 중인 카드" })).toHaveCount(0);
  await expect(deck.getByText("산타가 남은 카드를 쓰는 중이에요")).toHaveCount(0);
  await expect(deck.getByRole("button", { name: "착한 짓 · 약속발사상 카드 저장" })).toBeVisible();
});

test("실제 판정 값으로 PNG를 1080x1920 크기로 저장한다", async ({ page }) => {
  const exportFonts: string[] = [];
  page.on("request", request => { if (request.url().includes("/fonts/NotoSansKR-")) exportFonts.push(request.url()); });
  const deck = recapDeck("realistic-verdict");
  // Only the verdict card, so saving the whole deck saves exactly this card.
  deck.cards = deck.cards.filter(card => card.kind === "VERDICT").map(card => ({
    ...card, score_text: "85.28", score: 85.28, cut_distance: "+20.28", cut_distance_value: 20.28,
    grade: "썰매 탑승 완료", grade_code: "GIFT_DEPARTED", rank_label: "참가자 3명 중 1등",
    verdict_line: "온기 싣고 출발, 티~원 ✳", delivery_label: "12월 25일 밤 12:04",
    bands: bands.map(band => ({ ...band, current: band.code === "GIFT_DEPARTED" })),
  }));
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 8528, verdict: "판정", rank: 1, recap_available: true, dossier_available: false } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: deck }));
  await page.goto("/result");
  const [verdictDownload] = await Promise.all([page.waitForEvent("download"), page.getByRole("button", { name: "전체 1장 개별 저장", exact: true }).click()]);
  expect(verdictDownload.suggestedFilename()).toBe("santacut-recap-01.png");
  const image = await readFile(await verdictDownload.path());
  expect(image.readUInt32BE(16)).toBe(1080);
  expect(image.readUInt32BE(20)).toBe(1920);
  expect(image.subarray(1, 4).toString()).toBe("PNG");
  expect(exportFonts.some(url => url.includes("NotoSansKR-ExportCommon.woff2"))).toBe(true);
  // ✳ (U+2733) is outside the common subset, so the full font must load for it.
  expect(exportFonts.some(url => url.includes("NotoSansKR-Variable.woff2"))).toBe(true);
});

test("공유 이미지 글꼴을 못 받으면 깨진 PNG 대신 오류를 보여준다", async ({ page }) => {
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true, dossier_available: false } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: recapDeck("missing-export-font") }));
  await page.route("**/fonts/NotoSansKR-ExportCommon.woff2", route => route.fulfill({ status: 404 }));
  await page.goto("/result");
  await expect(page.getByRole("region", { name: "팩폭 산타 카드" })).toBeVisible();
  await page.getByRole("button", { name: "올해의 숫자 카드 저장" }).click();
  await expect(page.getByRole("status")).toContainText("공유 이미지 글꼴을 불러오지 못했어요");
});

test("드문 한글이 든 카드에는 전체 글꼴을 불러온다", async ({ page }) => {
  const deck = recapDeck("uncommon-hangul");
  deck.cards = deck.cards.map(card => card.kind === "CONCLUSION" ? { ...card, title: "뷁 테스트 ✳" } : card);
  const exportFonts: string[] = [];
  page.on("request", request => { if (request.url().includes("/fonts/NotoSansKR-")) exportFonts.push(request.url()); });
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: deck }));
  await page.goto("/result");
  await openCard(page, /^09\s*결론$/);
  await expect(page.getByRole("region", { name: "팩폭 산타 카드" }).getByText(/뷁 테스트/)).toBeVisible();
  const [download] = await Promise.all([page.waitForEvent("download"), page.getByRole("button", { name: "결론 카드 저장" }).click()]);
  const image = await readFile(await download.path());
  expect(image.readUInt32BE(16)).toBe(1080);
  // ✳ (U+2733) is outside the common subset, so the full font must load for it.
  expect(exportFonts.some(url => url.includes("NotoSansKR-Variable.woff2"))).toBe(true);
});

test("순위 반영 중에는 서버 라벨을 대기 모양으로 찍고 순위가 나오면 바꿔 찍는다", async ({ page }) => {
  await page.route("**/v1/me/result", route => route.fulfill({ json: {
    score_hundredths: 7240, verdict: "판정", rank: null, tied: false, eta: null, ranking_pending: true, recap_available: true, dossier_available: false,
  } }));
  let recapRequests = 0;
  await page.route("**/v1/me/recap", route => {
    recapRequests++;
    return route.fulfill({ json: recapDeck("pending", recapRequests < 2 ? pendingTop : ranked) });
  });
  await page.clock.install();
  await page.goto("/result");
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  await expect(deck.locator(".flow-recap-stage .flow-recap-card-top")).not.toContainText("48,213등");
  await page.clock.runFor(3_100);
  await expect(deck.locator(".flow-recap-stage .flow-recap-card-top")).toContainText("참가자 126,000명 중 48,213등 · 상위 38%");
  await expect.poll(() => recapRequests).toBe(2);
  // Advance well past several poll intervals; a settled rank must not trigger more requests.
  await page.clock.runFor(10_000);
  await expect.poll(() => recapRequests).toBe(2);
});

test("덱이 저장되면 카드 문장을 기다리지 않고 바로 결과로 넘어가 쓰는 중 자리 카드로 나머지를 기다린다", async ({ page }) => {
  let stage = "RECAP";
  let written = false;
  const status = () => ({ id: "analysis-recap", status: stage, error_code: null, assessment_id: null, created_at: "2026-12-01T00:00:00Z", finished_at: null });
  await page.route("**/v1/me/analysis", route => route.fulfill({ json: status() }));
  await page.route("**/v1/analyses/analysis-recap", route => route.fulfill({ json: status() }));
  // A stream that closes at once forces the polling fallback, like the server's 5-minute close.
  await page.route("**/v1/analyses/analysis-recap/events", route => route.fulfill({ status: 503, json: { code: "ANALYSIS_STREAM_LIMIT" } }));
  await page.route("**/v1/me/result", route => route.fulfill({ json: {
    score_hundredths: 7240, verdict: "판정", comment: "평", rank: 3, tied: false,
    eta: null, ranking_pending: false, recap_available: true, dossier_available: false,
  } }));
  await page.route("**/v1/me/recap", route => {
    const full = recapDeck("recap-wait");
    return route.fulfill({ json: written ? { ...full, recap_pending: false, report_pending: false, report: null }
      : { ...full, cards: full.cards.slice(0, 4), ranking_pending: true, recap_pending: true, report_pending: false, report: null } });
  });
  await page.clock.install();
  await page.goto("/analysis");
  await expect(page.getByRole("heading", { name: "산타가 리캡 카드를 만드는 중." })).toBeVisible();
  // The deck is saved while its card text is still being written: go to the result page right away (owner report 2026-12-15).
  stage = "RANKING_PENDING";
  await page.clock.runFor(3_100);
  await expect(page).toHaveURL(/\/result$/);
  await expect(page.getByRole("heading", { name: "산타가 카드를 쓰는 중." })).toHaveCount(0);
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  await expect(deck.locator(".flow-recap-stage .flow-recap-kicker")).toHaveText("올해의 숫자");
  await expect(deck.locator(".flow-recap-top strong")).toContainText("01 / 05");
  await expect(deck.getByText("산타가 남은 카드를 쓰는 중이에요")).toHaveCount(0);
  written = true;
  await page.clock.runFor(3_100);
  await expect(deck.locator(".flow-recap-top strong")).toContainText("01 / 09");
  await expect(deck.getByText("산타가 남은 카드를 쓰는 중이에요")).toHaveCount(0);
});

test("결과를 못 불러오면 심사 화면으로 보내지 않고 그 자리에서 다시 불러온다", async ({ page }) => {
  let attempts = 0;
  await page.route("**/v1/me/result", route => {
    attempts++;
    return attempts === 1 ? route.fulfill({ status: 503, json: { code: "SERVICE_UNAVAILABLE" } }) : route.fulfill({ json: {
      score_hundredths: 7240, verdict: "판정", comment: "평", rank: 3, tied: false,
      eta: null, ranking_pending: false, recap_available: true, dossier_available: false,
    } });
  });
  await page.route("**/v1/me/recap", route => route.fulfill({ json: recapDeck("retry") }));
  await page.goto("/result");
  await page.getByRole("button", { name: "결과 다시 불러오기" }).click();
  await expect(page).toHaveURL(/\/result$/);
  await expect(page.getByRole("region", { name: "팩폭 산타 카드" })).toBeVisible();
  expect(attempts).toBe(2);
});

test("낸 심사가 없으면 심사 화면이 업로드로 안내한다", async ({ page }) => {
  await page.route("**/v1/me/analysis", route => route.fulfill({ status: 404, json: { code: "NOT_FOUND" } }));
  await page.goto("/analysis");
  await expect(page.getByRole("heading", { name: /아직 낸 심사가/ })).toBeVisible();
  await expect(page.getByRole("link", { name: /파일 올리러 가기/ })).toHaveAttribute("href", "/upload");
});

// Every card at the contract length limits: teasers 20, big values 10, captions 22, comparisons 14, secondary lines 24,
// asides 22, quotes 20 + "…", evidence lines 50, persona lines 30, three 12-character traits, verdict lines 28,
// final lines about 30 and six highlights.
function worstDeck(skin: "GIFT" | "COAL") {
  const top: Top = { rank: 126000, top_percent: 100, rank_label: "전국 126,000등 · 상위 100%" };
  const quote = "○○이는 언제 가능한지 빨리 말해 줘…";
  const coal = skin === "COAL";
  const cards = recapDeck("worst", top).cards.map(card => {
    switch (card.kind) {
      case "NUMBERS": return { ...card, teaser: "올해 단톡방에 보낸 말풍선은 무려…", big_value: "18,240,000개",
        comparison: "나를 뺀 11명 평균의 10배 이상 · 이 방 참여자 12명 중 1위", streak_line: "최장 120일 연속, 거의 단톡 상주", santa_aside: "이 정도면 키보드가 먼저 퇴사하겠음",
        details: ["이 방 참여자 12명 중 1위 · 지분 41%", "제일 바쁜 달 8월 · 1,240개", "주말 비율 41% · 일요일 최다"] };
      case "STAT": return { ...card, teaser: "올해 가장 자주 출몰한 시간대는…", big_value: "'메리크리스마스'", caption: "자기 전 수다가 하루 중 최고치를 찍음",
        comparison: "보통 사람의 10배 이상", secondary_line: "새벽 비율 31% · 보통 사람의 5.2배", santa_aside: "내일의 나한테 졸음 떠넘기는 중임",
        details: ["이 방 참여자 12명 중 1위 · 지분 41%", "제일 바쁜 달 8월 · 1,240개", "주말 비율 41% · 일요일 최다"] };
      case "REASON": case "CUT": return { ...card, quote, chip_text: "물음표 살포율 34% 기록함", chip_note: "말풍선 12개 중 1개꼴", sent_at: "2026-12-31 23:59",
        label: "약속발사대장상", line: "토요일 약속 잡자마자 물음표부터 돌렸음. 달력 앱보다 일 잘하는 사람이 등장함." };
      case "PERSONA": return { ...card, title: "약속발사대장님", persona_line: "설명은 길게 하고 답장은 '오키' 한마디로 닫는 사람.",
        traits: ["최장 연속 120일 출근", "ㅋㅎ 14,210개 쏟음", "최고 17연타 기록함"], archetype_name: "갑자기 약속 잡는 애", hero_quote: quote, hero_chip_text: "물음표 살포율 34%", rarity_line: "참가자 126,000명 중 12%가 같은 유형" };
      case "VERDICT": return coal
        ? { ...card, verdict: "내년 유망주", passed: false, grade: "대기만성형", grade_code: "COAL", stamp: "크게 될 상", cut_distance: "-32.00",
          verdict_line: "웃음 대신 단답으로 방을 지킨 한 해, 내년엔 판 뒤집는다", delivery_eta: null, delivery_label: null,
          delivery_note: "선물은 내년 크리스마스로 예약됨", band_position: 5, bands: bands.map(band => ({ ...band, current: band.code === "COAL" })) }
        : { ...card, verdict_line: "물음표 들고 다니다 결국 판을 다 깔아 준 한 해" };
      case "CONCLUSION": return { ...card, title: "약속발사대장님", hero_quote: quote, final_line: "약속은 네가 쏘고 선물은 산타가, 참가자 4명 중 2등.",
        ...(coal ? { verdict: "내년 유망주", passed: false, grade: "대기만성형", grade_code: "COAL", band_tag: "대기만성형", friend_call: "이 방에 내년 유망주 또 있음?", gift_eligible: false }
          : { gift_eligible: true, delivery_label: "12월 25일 새벽 12:04" }),
        santa_memo: "내년에도 물음표 살포 보이면 산타가 제일 먼저 답장한다.",
        best_nice: { label: "약속발사대장상", quote, chip_text: "물음표 살포율 34% 기록함" }, worst_naughty: { label: "답장독촉대장상", quote, chip_text: "물음표 살포율 34% 기록함" },
        // Longest TOP 3 rows: 12-character awards and chips, plus one quote-only row.
        top_nice: [0, 1, 2].map(rank => ({ label: "약속발사대장상받은사람", quote, chip_text: rank === 1 ? null : "물음표 살포율 34% 기록함" })),
        top_naughty: [0, 1, 2].map(rank => ({ label: "답장독촉대장상받은사람", quote, chip_text: rank === 2 ? null : "물음표 살포율 34% 기록함" })),
        highlights: [...conclusionCard(top).highlights, { label: "최장 말풍선", value: "126자" }, { label: "출석", value: "187일" }] };
      default: return card;
    }
  });
  // Up to 18 server cards: extra one-number stat cards, then the deeds (gift deck 4 good + 4 naughty, coal deck 1 good + 4 naughty).
  const pick = (kind: string) => cards.filter(card => card.kind === kind);
  const deed = cards.find(card => card.kind === "REASON")!;
  const deeds = (side: "NICE" | "NAUGHTY", count: number) => Array.from({ length: count }, (_, index) => ({ ...deed,
    kind: side === "NAUGHTY" ? "CUT" : coal ? "KEEP" : "REASON", side, kicker: `${side === "NICE" ? "착한 짓" : "나쁜 짓"} ${index + 1}`,
    ...(index === 1 ? { quote: null } : {}) }));
  const soloStats = ["STYLE", "EMOJI", "LATE_REPLY"].map(stat => ({ ...pick("STAT")[0], stat, metric_key: stat.toLowerCase(), chart: null, ranking: undefined, details: ["이 방 참여자 12명 중 1위 · 지분 41%"] }));
  const all = [...pick("NUMBERS"), ...pick("STAT"), ...soloStats, ...deeds("NICE", coal ? 1 : 4), ...deeds("NAUGHTY", 4), ...pick("PERSONA"), ...pick("VERDICT"), ...pick("CONCLUSION")]
    .slice(0, 18).map((card, index) => ({ ...card, index }));
  const scope = { file_message_count: 18_240_000, file_first_date: "2019-04-01", file_last_date: "2026-12-07", period_start: "2026-01-01", period_end: "2026-12-07",
    analyzed_message_count: 18_240_000, analyzed_self_count: 4_120_000, sampled: true, sampled_message_count: 12_000, sampled_self_count: 4_000 };
  return { ...recapDeck("worst", top), skin, gift_eligible: skin === "GIFT", delivery_sequence: skin === "GIFT" ? top.rank : null, scope, cards: all };
}

for (const skin of ["GIFT", "COAL"] as const) {
  for (const width of [320, 360, 375]) {
    test(`${skin} 덱 최악 길이도 폭 ${width}px에서 모든 카드의 글이 카드 안에 들어간다`, async ({ page }) => {
      await page.emulateMedia({ reducedMotion: "reduce" });
      await page.setViewportSize({ width, height: 740 });
      await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true, dossier_available: false } }));
      const deck = worstDeck(skin);
      await page.route("**/v1/me/recap", route => route.fulfill({ json: deck }));
      await page.goto("/result");
      // Measure with the real web fonts, not a wider fallback that is still loading.
      await page.evaluate(async () => { await Promise.all(Array.from(document.fonts).map(face => face.load())); await document.fonts.ready; });
      await expect(page.getByRole("region", { name: "산타 판정" })).toHaveCount(1);
      const region = page.getByRole("region", { name: "팩폭 산타 카드" });
      const slides = ["COVER", ...deck.cards.map(card => card.kind)];
      await expect(region.locator(".flow-recap-top strong")).toContainText(`01 / ${slides.length}`);
      // The gift deck is the longest one: cover plus 18 server cards, one progress segment and one contents row each.
      if (skin === "GIFT") expect(slides).toHaveLength(19);
      await expect(region.locator(".flow-recap-progress > *")).toHaveCount(slides.length);
      const contents = region.getByRole("button", { name: "목차", exact: true });
      await contents.click();
      await expect(region.getByLabel("카드 목차").getByRole("button")).toHaveCount(slides.length);
      await contents.click();
      for (const [index, kind] of slides.entries()) {
        if (index > 0) await region.getByRole("button", { name: "다음 →" }).click();
        await expect(region.locator(".flow-recap-top strong")).toContainText(`${String(index + 1).padStart(2, "0")} / `);
        const card = { kind };
        // The verdict and share cards always say 착한 아이 or 나쁜 아이, and a gift deck the arrival (owner report 2026-12-15).
        if (kind === "VERDICT" || kind === "CONCLUSION") {
          const stage = region.locator(".flow-recap-stage");
          await expect(stage.getByRole("heading", { name: skin === "GIFT" ? "착한 아이" : "나쁜 아이" })).toBeVisible();
          if (skin === "GIFT") await expect(stage.locator(".flow-recap-delivery b")).toContainText("선물 도착 예정 12월 25일 새벽");
          else await expect(stage.getByText("선물 도착 예정")).toHaveCount(0);
        }
        const fit = await page.locator(".flow-recap-stage .flow-recap-card").evaluate(node => {
          const art = node.querySelector(".flow-recap-art")?.getBoundingClientRect();
          const footer = node.querySelector(".flow-recap-card-bottom")!.getBoundingClientRect();
          const box = node.getBoundingClientRect();
          const texts = Array.from(node.querySelectorAll(".flow-recap-copy *")).map(child => child.getBoundingClientRect());
          return { scroll: node.scrollHeight, height: node.clientHeight, lastText: Math.max(...texts.map(rect => rect.bottom)),
            rightmost: Math.max(...texts.map(rect => rect.right)), right: box.right, limit: art?.top ?? footer.top };
        });
        expect(fit.scroll, `${card.kind} ${index + 1}`).toBeLessThanOrEqual(fit.height + 1);
        expect(fit.lastText, `${card.kind} ${index + 1}`).toBeLessThanOrEqual(fit.limit + 1);
        expect(fit.rightmost, `${card.kind} ${index + 1}`).toBeLessThanOrEqual(fit.right + 1);
      }
      expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(width);
    });
  }
}

test("리캡 링크는 클릭할 때 생성하고 복사 실패 시 직접 복사할 수 있다", async ({ page }) => {
  await page.route("**/v1/me/result", route => route.fulfill({ json: {
    score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true,
  } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: recapDeck("link-test") }));
  await page.route("**/v1/csrf", route => route.fulfill({ json: { headerName: "X-XSRF-TOKEN", token: "test-token" } }));
  let requests = 0;
  const url = "http://127.0.0.1:3100/s/recap-test";
  await page.route("**/v1/shares", route => {
    requests++;
    expect(route.request().postDataJSON()).toEqual({ include_quote: false });
    expect(route.request().headers()["x-xsrf-token"]).toBe("test-token");
    return route.fulfill({ json: { token: "recap-test", url: "https://api-dev.santacut.me/s/recap-test", imageUrl: "https://api-dev.santacut.me/s/recap-test/image.png" } });
  });
  await page.addInitScript(() => {
    Object.defineProperty(navigator, "share", { configurable: true, value: undefined });
    Object.defineProperty(navigator, "clipboard", { configurable: true, value: { writeText: async (value: string) => {
      Reflect.set(window, "copiedRecapLink", value);
    } } });
  });
  await page.goto("/result");
  const button = page.getByRole("button", { name: "링크 공유하기", exact: true });
  await expect(button).toBeEnabled();
  await expect(page.getByText("링크를 받은 사람은 누구나 리캡 카드를 모두 볼 수 있어요.")).toBeVisible();
  expect(requests).toBe(0);
  await button.click();
  await expect(page.getByRole("status")).toContainText("링크를 복사했어요");
  expect(await page.evaluate(() => Reflect.get(window, "copiedRecapLink"))).toBe(url);
  await page.evaluate(() => {
    Object.defineProperty(navigator, "clipboard", { value: { writeText: async () => { throw new Error("Denied"); } } });
  });
  await button.click();
  await expect(page.getByRole("status")).toContainText("직접 복사");
  await expect(page.getByRole("textbox", { name: "공유할 결과 링크" })).toHaveValue(url);
  expect(requests).toBe(1);
});

// A report an older result may still carry; the page ignores it (owner decision 2026-12-14).
const longReport = {
  title: "밤 11시의 소집 담당자 분석 보고서",
  lead: "총점 72.40점으로 선물 컷 65점을 넘겼습니다.",
  summary_points: ["총점 72.40점으로 선물 컷 65점을 넘겼습니다.", "밤 11시에 말이 가장 많습니다."],
  sections: [["ruling", "1. 산타의 판결"], ["nice", "2. 착한 짓 장부"], ["naughty", "3. 나쁜 짓 장부"], ["scenes", "4. 결정적 증거"]]
    .map(([key, heading]) => ({ key, heading, headline: "이분은 밤 11시에 방을 깨웁니다", facts: ["말풍선 3,412개"], paragraphs: ["보고서 문단입니다."], quotes: [] })),
};

test("보고서가 실린 예전 결과도 카드 캐러셀로 보이고 보고서 절은 그리지 않는다", async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 720 });
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true, dossier_available: false } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: { ...recapDeck("report"), report: longReport, report_pending: false, recap_pending: false } }));
  await page.route("**/v1/rankings", route => route.fulfill({ json: { season_year: 2026, participant_count: 1, computed_at: null, stage: "PREVIEW", rows: [], next_cursor: null } }));
  await page.goto("/result");
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  await expect(deck.getByRole("region", { name: "산타 판정" })).toHaveCount(0);
  await deck.locator(".flow-recap-stage").scrollIntoViewIfNeeded();
  await expect(deck.locator(".flow-recap-stage")).toBeInViewport();
  await expect(deck.getByText("자세한 분석 보기")).toHaveCount(0);
  await expect(deck.locator(".flow-recap-stage")).toBeVisible();
  await expect(deck.locator(".flow-recap-top strong")).toContainText("01 / 09");
  await expect(deck.getByRole("article", { name: longReport.title })).toHaveCount(0);
  await expect(deck.locator(".flow-recap-report")).toHaveCount(0);
  for (const heading of ["1. 산타의 판결", "2. 착한 짓 장부", "3. 나쁜 짓 장부"]) await expect(page.getByText(heading)).toHaveCount(0);
  await expect(page.getByRole("navigation", { name: "보고서 목차" })).toHaveCount(0);
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  await openCard(page, /^09\s*결론$/);
  await deck.getByRole("button", { name: "결론 카드 저장" }).scrollIntoViewIfNeeded();
  await expect(deck.getByRole("button", { name: "결론 카드 저장" })).toBeInViewport();
  const download = page.waitForEvent("download");
  await deck.getByRole("button", { name: "결론 카드 저장" }).click();
  expect((await download).suggestedFilename()).toBe("santacut-recap-09.png");
});

// v3 judgment deck (docs/design/recap-judgment-deck.md): GET /v1/me/recap carries 12 judgment cards with deck_version 3, 착한 짓 1·2위 and 나쁜 짓 1·2위 first.
const judgmentDeck = (naughty = false) => ({ ...judgmentRecap, gift_eligible: !naughty, recap_pending: false, cards: naughty ? naughtyJudgmentCards : judgmentCards });
async function routeJudgment(page: Page, naughty = false) {
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: naughty ? 5830 : 7240, verdict: "판정", rank: 1, recap_available: true, dossier_available: false } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: judgmentDeck(naughty) }));
}

for (const naughty of [false, true]) {
  for (const width of [320, 360, 375]) {
    test(`심판 덱(${naughty ? "나쁜 아이" : "착한 아이"}) 12장은 폭 ${width}px에서 글이 카드 안에 들어가고 버튼은 44px 이상이며 나쁜 짓 카드는 검은 바탕에 띠와 이유가 보인다`, async ({ page }) => {
      await page.emulateMedia({ reducedMotion: "reduce" });
      await page.setViewportSize({ width, height: 740 });
      await routeJudgment(page, naughty);
      await page.goto("/result");
      await page.evaluate(async () => { await Promise.all(Array.from(document.fonts).map(face => face.load())); await document.fonts.ready; });
      const region = page.getByRole("region", { name: "팩폭 산타 카드" });
      await expect(region.locator(".flow-recap-top strong")).toContainText("01 / 12");
      await expect(region.getByRole("region", { name: "산타 판정" })).toHaveCount(1);
      const stage = region.locator(".flow-recap-stage");
      await expect(stage.locator(".flow-recap-kicker")).toHaveText("착한 짓 1위");
      for (const [index, card] of judgmentCards.entries()) {
        if (index > 0) await region.getByRole("button", { name: "다음 →" }).click();
        await expect(region.locator(".flow-recap-top strong")).toContainText(`${String(index + 1).padStart(2, "0")} / 12`);
        await expect(stage.locator(".flow-recap-card")).toHaveClass(new RegExp(`is-${card.kind.toLowerCase().replaceAll("_", "-")}`));
        if (card.kind === "JUDGMENT") await expect(stage.getByRole("heading", { level: 3 })).toHaveText(naughty ? "나쁜 아이" : "착한 아이");
        if (card.kind === "NICE_TOP" || card.kind === "NAUGHTY_TOP") {
          const look = await stage.locator(".flow-recap-card").evaluate(node => {
            const pill = node.querySelector(".flow-recap-kicker")!;
            const reason = node.querySelector(".flow-judge-reason")!;
            const style = (element: Element) => getComputedStyle(element);
            return { background: style(node).backgroundColor, pill: pill.textContent, pillColor: style(pill).color, pillBorder: style(pill).borderTopColor,
              reason: reason.textContent, reasonColor: style(reason).color, reasonVisible: reason.getBoundingClientRect().height > 0 };
          });
          const ordinal = judgmentCards.slice(0, index + 1).filter(item => item.kind === card.kind).length;
          expect(look.pill).toBe(`${card.kind === "NICE_TOP" ? "착한 짓" : "나쁜 짓"} ${ordinal}위`);
          expect(look.reason).toContain("이유");
          expect(look.reasonVisible).toBe(true);
          if (card.kind === "NAUGHTY_TOP") {
            expect(look.background).toBe("rgb(22, 21, 20)");
            expect(look.pillColor).toBe("rgb(255, 255, 255)");
            expect(look.pillBorder).toBe("rgb(255, 255, 255)");
            expect(look.reasonColor).toBe("rgb(246, 243, 234)");
          } else {
            expect(look.background).toBe("rgb(255, 250, 240)");
          }
        }
        if (card.kind === "GIFT_SENTENCE") await expect(stage.getByRole("heading", { level: 3 })).toHaveText(naughty ? "석탄" : "에어팟 프로");
        const fit = await stage.locator(".flow-recap-card").evaluate(node => {
          const footer = node.querySelector(".flow-recap-card-bottom")!.getBoundingClientRect();
          const box = node.getBoundingClientRect();
          const texts = Array.from(node.querySelectorAll(".flow-recap-copy *")).map(child => child.getBoundingClientRect()).filter(rect => rect.width > 0 && rect.height > 0);
          return { scroll: node.scrollHeight, height: node.clientHeight, lastText: Math.max(...texts.map(rect => rect.bottom)), leftmost: Math.min(...texts.map(rect => rect.left)),
            rightmost: Math.max(...texts.map(rect => rect.right)), left: box.left, right: box.right, limit: footer.top, text: node.textContent ?? "" };
        });
        expect(fit.scroll, `${card.kind} ${width}`).toBeLessThanOrEqual(fit.height + 1);
        expect(fit.lastText, `${card.kind} ${width}`).toBeLessThanOrEqual(fit.limit + 1);
        expect(fit.rightmost, `${card.kind} ${width}`).toBeLessThanOrEqual(fit.right + 1);
        expect(fit.leftmost, `${card.kind} ${width}`).toBeGreaterThanOrEqual(fit.left - 1);
        expect(fit.text, card.kind).not.toMatch(/null|undefined|NaN/);
        const buttons = region.locator(".flow-recap-top-actions button, .flow-recap-toggles button, .flow-recap-tools button");
        for (const box of await buttons.evaluateAll(nodes => nodes.map(node => ({ name: node.textContent, ...node.getBoundingClientRect().toJSON() })))) {
          expect(box.height, `${box.name} ${card.kind}`).toBeGreaterThanOrEqual(44);
          expect(box.width, `${box.name} ${card.kind}`).toBeGreaterThanOrEqual(44);
        }
      }
      expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(width);
    });
  }
}

test("심판 덱의 판결 요약과 판결표를 1080x1920 PNG로 저장하고 ✳ 때문에 전체 글꼴을 불러온다", async ({ page }) => {
  const exportFonts: string[] = [];
  page.on("request", request => { if (request.url().includes("/fonts/NotoSansKR-")) exportFonts.push(request.url()); });
  await routeJudgment(page);
  await page.goto("/result");
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  for (const [name, number] of [["판결 요약", "11"], ["우리 방 판결표", "12"]] as const) {
    await openCard(page, new RegExp(`${name}$`));
    await expect(deck.getByRole("group", { name: "공유 카드 설정" })).toBeVisible();
    if (number === "12") {
      await deck.getByRole("button", { name: "이름 가리기" }).click();
      await expect(deck.getByRole("button", { name: "이름 가리기" })).toHaveAttribute("aria-pressed", "true");
      await expect(deck.locator(".flow-recap-stage tbody")).not.toContainText("상대1");
    }
    const [download] = await Promise.all([page.waitForEvent("download"), deck.getByRole("button", { name: `${name} 카드 저장` }).click()]);
    expect(download.suggestedFilename()).toBe(`santacut-recap-${number}.png`);
    const image = await readFile(await download.path());
    expect(image.subarray(1, 4).toString()).toBe("PNG");
    expect(image.readUInt32BE(16)).toBe(1080);
    expect(image.readUInt32BE(20)).toBe(1920);
  }
  // The share cards' top bar prints "santacut.me ✳"; ✳ (U+2733) is outside the common subset, so the full font loads.
  expect(exportFonts.some(url => url.includes("NotoSansKR-ExportCommon.woff2"))).toBe(true);
  expect(exportFonts.some(url => url.includes("NotoSansKR-Variable.woff2"))).toBe(true);
});

for (const naughty of [false, true]) {
  test(`결론 카드 공유하기는 판정서 포스터(${naughty ? "나쁜 아이" : "착한 아이"})를 1080x1920 PNG로 만들고 글이 포스터 안에 들어간다`, async ({ page }) => {
    // The real JUDGMENT rank_label carries the room rank after " · "; the poster keeps only the participant part.
    const deck = judgmentDeck(naughty);
    deck.cards = deck.cards.map(card => card.kind === "JUDGMENT" ? { ...card, rank_label: "참가자 126,000명 중 48,213등 · 방 12명 중 말풍선 3등" } : card);
    await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: naughty ? 5830 : 7240, verdict: "판정", rank: 1, recap_available: true, dossier_available: false } }));
    await page.route("**/v1/me/recap", route => route.fulfill({ json: { ...deck, delivery_sequence: 48213 } }));
    // No Web Share, so the poster falls back to a download.
    await page.addInitScript(() => Object.defineProperty(navigator, "share", { configurable: true, value: undefined }));
    await page.goto("/result");
    await page.evaluate(async () => { await Promise.all(Array.from(document.fonts).map(face => face.load())); await document.fonts.ready; });
    // With every font face loaded, the poster is measured the moment it mounts off screen.
    await page.evaluate(() => {
      const fits: unknown[] = [];
      Object.defineProperty(window, "posterFits", { value: fits });
      new MutationObserver(() => {
        const poster = document.querySelector<HTMLElement>(".flow-conclusion-poster");
        if (!poster || poster.dataset.measured) return;
        poster.dataset.measured = "1";
        const box = poster.getBoundingClientRect();
        const parts = Array.from(poster.querySelectorAll<HTMLElement>("header span, .flow-conclusion-poster-ribbon, h2, p, dt, dd, footer span"));
        const facts = poster.querySelector(".flow-conclusion-poster-facts")!.getBoundingClientRect();
        const foot = poster.querySelector(".flow-conclusion-poster-foot")!.getBoundingClientRect();
        fits.push({
          width: box.width, height: box.height, text: poster.textContent,
          facts: Object.fromEntries(Array.from(poster.querySelectorAll("dl > div")).map(row => [row.querySelector("dt")?.textContent, row.querySelector("dd")?.textContent])),
          outside: parts.filter(part => { const rect = part.getBoundingClientRect(); return rect.left < box.left - 1 || rect.right > box.right + 1 || rect.top < box.top - 1 || rect.bottom > box.bottom + 1; }).map(part => part.textContent),
          clipped: parts.filter(part => part.scrollWidth > part.clientWidth + 1).map(part => part.textContent),
          factsOverFoot: facts.bottom > foot.top,
        });
      }).observe(document.body, { childList: true, subtree: true });
    });
    const verdict = page.getByRole("region", { name: "산타 판정" });
    await expect(verdict.getByText("전체 등수").locator("xpath=following-sibling::strong")).toHaveText("참가자 126,000명 중 48,213등");
    await expect(verdict).not.toContainText("말풍선");
    const [download] = await Promise.all([page.waitForEvent("download"), verdict.getByRole("button", { name: /결론 카드 공유하기/ }).click()]);
    expect(download.suggestedFilename()).toBe("santacut-conclusion.png");
    const image = await readFile(await download.path());
    expect(image.subarray(1, 4).toString()).toBe("PNG");
    expect(image.readUInt32BE(16)).toBe(1080);
    expect(image.readUInt32BE(20)).toBe(1920);
    await expect(page.getByText("공유 메뉴를 사용할 수 없어 이미지를 저장했어요.")).toBeVisible();
    const [fit] = await page.evaluate(() => Reflect.get(window, "posterFits") as { width: number; height: number; text: string; facts: Record<string, string>; outside: string[]; clipped: string[]; factsOverFoot: boolean }[]);
    expect(fit.width).toBe(360);
    expect(fit.height).toBe(640);
    expect(fit.facts).toEqual(naughty
      ? { "전체 등수": "참가자 126,000명 중 48,213등", "선물 순서": "해당 없음", "선물 도착 예정": "해당 없음", "받을 것": "석탄 한 덩이" }
      : { "전체 등수": "참가자 126,000명 중 48,213등", "선물 순서": "48,213번째로 받아요", "선물 도착 예정": "12월 25일 새벽 2:24", "받을 선물": "에어팟 프로" });
    expect(fit.text).toContain(naughty ? "나쁜 아이" : "착한 아이");
    expect(fit.text).not.toMatch(/말풍선|null|undefined|NaN/);
    expect(fit.outside).toEqual([]);
    expect(fit.clipped).toEqual([]);
    expect(fit.factsOverFoot).toBe(false);
    // The poster only exists while exporting.
    await expect(page.locator(".flow-conclusion-poster")).toHaveCount(0);
  });
}

test("심판 덱은 말투 선택 없이 같은 문구를 보여 준다", async ({ page }) => {
  await routeJudgment(page);
  await page.goto("/result");
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  await expect(deck.locator(".flow-recap-tone")).toHaveCount(0);
  await openCard(page, /산타의 판정$/);
  await expect(deck.locator(".flow-recap-stage")).toContainText("그래도 선물은 준다.");
  await page.reload();
  await expect(deck.locator(".flow-recap-tone")).toHaveCount(0);
  await openCard(page, /산타의 판정$/);
  await expect(deck.locator(".flow-recap-stage")).toContainText("그래도 선물은 준다.");
});

test("심판 덱 결과는 리캡을 쓰는 동안 쓰는 중 자리만 보여 주고, 다 쓰면 착한 짓 1위부터 연다(옛 덱이 먼저 비치지 않는다)", async ({ page }) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  let recapRequests = 0;
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true, dossier_available: false } }));
  await page.route("**/v1/me/recap", route => {
    recapRequests += 1;
    const verdictOnly = judgmentCards.filter(card => card.kind === "JUDGMENT");
    return route.fulfill({ json: recapRequests < 2 ? { ...judgmentDeck(), recap_pending: true, ranking_pending: true, cards: verdictOnly } : judgmentDeck() });
  });
  await page.goto("/result");
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  await expect(deck.locator(".flow-recap-top strong")).toContainText("01 / 01");
  await expect(deck.locator(".flow-recap-stage .flow-recap-card")).toHaveClass(/is-writing/);
  await expect(deck.locator(".flow-recap-stage .flow-judge-card")).toHaveCount(0);
  await expect(deck.locator(".flow-recap-top strong")).toContainText("01 / 12", { timeout: 10_000 });
  await expect(deck.locator(".flow-recap-stage .flow-recap-kicker")).toHaveText("착한 짓 1위");
});
