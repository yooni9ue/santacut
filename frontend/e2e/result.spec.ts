import { expect, test } from "@playwright/test";
import { readFile } from "node:fs/promises";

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


type Top = { rank: number | null; top_percent: number | null; rank_label: string };
const ranked: Top = { rank: 48213, top_percent: 38, rank_label: "전국 48,213등 · 상위 38%" };
const pendingTop: Top = { rank: null, top_percent: null, rank_label: "곧 나올 등수" };
const bands = [["PREMIUM", "굴뚝 프리패스", "90+"], ["GIFT_DEPARTED", "썰매 탑승 완료", "75~89"], ["SCRAPED_THROUGH", "굴뚝에 걸쳐서 통과", "65~74"], ["ONE_STEP_SHORT", "내년 맨 앞줄 대기", "55~64"], ["OFF_LIST", "내년 다크호스", "50~54"], ["COAL", "대기만성형", "≤49"]]
  .map(([code, label, range]) => ({ code, label, range, current: code === "SCRAPED_THROUGH" }));
const base = (top: Top) => ({ width: 1080, height: 1920, score_text: "72.40", ...top });
// Recap v2 shape with neutral example strings (no real chat text).
const numbersCard = (top: Top) => ({ ...base(top), kind: "NUMBERS", total: 126000, teaser: "올해 단톡방에 보낸 말풍선은…", message_count: 3412, big_value: "3,412개",
  comparison: "방 평균의 2.4배 · 이 방 5명 중 1위", longest_streak_days: 23, streak_line: "최장 23일 연속 단톡 출근", santa_aside: "조용할 틈을 안 주는 타입",
  details: ["이 방 5명 중 1위", "제일 바쁜 달 8월 · 40개"] });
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
  kicker: kind === "REASON" ? "산타 픽 · 인정 부문" : kind === "CUT" ? "산타 픽 · 뻔뻔 부문" : "산타 픽 · 의외 부문",
  chip_text: quote ? "'ㄱ?' 19번" : "'고마워' 0번", chip_note: quote ? "내 최다 입버릇" : "말풍선 1,204개 중 0번",
  label: kind === "REASON" ? "약속발사상" : "감사품절상", line: "판은 늘 여기서 열렸다. 거절은 받아 본 적 없는 사람이다." });
const personaCard = (top: Top) => ({ ...base(top), kind: "PERSONA", kicker: "올해의 단톡 캐릭터", title: "약속 발사대", persona_line: "설명은 길게 하고 답장은 짧게 닫는 사람.",
  traits: ["최고 17연타", "ㅋㅎ 4,210개", "평균 11자"], archetype_code: "CAROL_LEADER", archetype_name: "갑자기 약속 잡는 애", type_percent: 12, hero_quote: "○○이는 언제 가능?", hero_chip_text: "'ㄱ?' 19번" });
const verdictCard = (top: Top) => ({ ...base(top), kind: "VERDICT", teaser: "그래서 산타의 올해 판정은…", verdict: "착한 아이", passed: true, score: 72.4, cut: 65,
  cut_distance: "+7.40", cut_distance_value: 7.4, grade: "굴뚝에 걸쳐서 통과", grade_code: "SCRAPED_THROUGH", verdict_line: "물음표 들고 다니다 결국 판을 다 깔아 준 한 해",
  delivery_eta: top.rank == null ? null : "2026-12-24T17:24:00Z", delivery_label: top.rank == null ? null : "12월 25일 새벽 2:24", delivery_note: null, stamp: "겨우 실었다", band_position: 2, bands });
const conclusionCard = (top: Top) => ({ ...base(top), kind: "CONCLUSION", verdict: "착한 아이", passed: true, grade: "굴뚝에 걸쳐서 통과", grade_code: "SCRAPED_THROUGH",
  band_tag: "걸쳐서통과", band_position: 2, title: "약속 발사대", archetype_code: "CAROL_LEADER", archetype_name: "갑자기 약속 잡는 애", type_percent: 12,
  hero_quote: "○○이는 언제 가능?", hero_chip_text: "ㅋㅎ 639개", final_line: `약속은 네가 쏘고 ${top.rank_label}.`, santa_memo: "내년에도 'ㄱ?' 소리 보이면 산타가 제일 먼저 알아본다.",
  cut_distance: "+7.40", friend_call: "우리 방에서 나보다 착한 애 나와",
  highlights: [{ label: "말풍선", value: "3,412개" }, { label: "단톡 지분", value: "41%" }, { label: "최장 연속", value: "23일" }, { label: "올해 ㅋㅎ", value: "4,210개" }] });
function recapDeck(assessment: string, top: Top = ranked) {
  const cards = [numbersCard(top), ...statCards(top), evidenceCard(top, "REASON", "○○이는 언제 가능?"), evidenceCard(top, "CUT", null), personaCard(top), verdictCard(top), conclusionCard(top)]
    .map((card, index) => ({ ...card, index }));
  return { assessment_id: assessment, skin: "GIFT", score: 72.4, score_text: "72.40", share_text: "서버 공유 문구", rank: top.rank, top_percent: top.top_percent,
    ranking_pending: top.rank == null, cards };
}

test("리캡 카드를 손으로 밀면 다음 카드가 따라 들어온다", async ({ page }) => {
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true, dossier_available: false } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: recapDeck("swipe-motion") }));
  await page.goto("/result");
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  const stage = deck.locator(".flow-recap-stage");
  await expect(deck.locator(".flow-recap-top strong")).toContainText("01 / 09");
  await stage.evaluate(element => {
    const touch = (type: "touchstart" | "touchmove" | "touchend", x: number) => {
      const point = { clientX: x, clientY: 200 };
      const event = new Event(type, { bubbles: true, cancelable: true });
      Object.defineProperties(event, { touches: { value: type === "touchend" ? [] : [point] }, changedTouches: { value: [point] } });
      element.dispatchEvent(event);
    };
    touch("touchstart", 280);
    touch("touchmove", 170);
  });
  await expect(stage.locator(".flow-recap-slide").first()).toHaveAttribute("style", /translate3d\(-110px/);
  await expect(stage.locator(".flow-recap-slide.is-next")).toBeVisible();
  const dragFrames = await stage.locator(".flow-recap-card").evaluateAll(nodes => nodes.map(node => {
    const style = getComputedStyle(node);
    const bounds = node.getBoundingClientRect();
    return { width: bounds.width, height: bounds.height, borderWidth: style.borderTopWidth, borderRadius: style.borderRadius };
  }));
  expect(dragFrames).toHaveLength(2);
  expect(dragFrames[1]).toEqual(dragFrames[0]);
  const stageBox = (await stage.boundingBox())!;
  const nextBox = (await stage.locator(".flow-recap-slide.is-next .flow-recap-card").boundingBox())!;
  expect(nextBox.x).toBeGreaterThan(stageBox.x);
  expect(nextBox.x).toBeLessThan(stageBox.x + stageBox.width);
  await stage.evaluate(element => {
    const event = new Event("touchend", { bubbles: true, cancelable: true });
    Object.defineProperties(event, { touches: { value: [] }, changedTouches: { value: [{ clientX: 170, clientY: 200 }] } });
    element.dispatchEvent(event);
  });
  await expect(deck.locator(".flow-recap-top strong")).toContainText("02 / 09");
  await expect(stage.locator(".flow-recap-slide.is-neighbor")).toHaveCount(0);
  const settledFrame = await stage.locator(".flow-recap-card").evaluate(node => {
    const style = getComputedStyle(node);
    const bounds = node.getBoundingClientRect();
    return { width: bounds.width, height: bounds.height, borderWidth: style.borderTopWidth, borderRadius: style.borderRadius };
  });
  expect(settledFrame).toEqual(dragFrames[1]);
});

test("새 결과의 리캡 2판 덱을 표시하고 그린 순서대로 PNG 이름을 붙인다", async ({ page }) => {
  await page.route("**/v1/me/result", route => route.fulfill({ json: {
    score_hundredths: 7240, verdict: "선물 실었다", comment: "올해도 수고했어.", rank: 48213, tied: false,
    eta: "2026-12-24T15:30:00Z", ranking_pending: false, recap_available: true,
  } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: recapDeck("test-assessment") }));
  await page.goto("/result");
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  await expect(deck.locator(".flow-recap-top strong")).toContainText("01 / 09");
  await expect(deck.locator(".flow-recap-kicker")).toHaveText("올해의 숫자");
  await expect(deck.getByText("3,412개")).toBeVisible();
  await expect(deck.locator(".flow-recap-card-top")).toContainText("전국 48,213등 · 상위 38%");
  await expect(page.getByText("농담 빼고 보기")).toHaveCount(0);
  await expect(page.getByText("산타 조서 더 보기")).toHaveCount(0);
  // Find the verdict by its name instead of assuming a fixed slot in the deck.
  await deck.getByRole("button", { name: /번째 카드 최종 판정$/ }).click();
  await expect(deck.getByRole("heading", { name: "착한 아이" })).toBeVisible();
  await expect(deck.getByText("12월 25일 새벽 2:24 굴뚝 도착")).toBeVisible();
  await expect(deck.getByRole("list", { name: "산타컷 구간표" }).locator("[aria-current=true]")).toContainText("나 72.40점");
  await deck.getByRole("button", { name: /번째 카드 산타 픽 · 인정 부문$/ }).click();
  await expect(deck.getByText("○○이는 언제 가능?")).toBeVisible();
  await expect(deck.getByRole("heading", { name: "약속발사상" })).toBeVisible();
  await deck.getByRole("button", { name: /번째 카드 올해의 단톡 캐릭터$/ }).click();
  await expect(deck.getByRole("heading", { name: "약속 발사대" })).toBeVisible();
  await expect(deck.getByText("ㅋㅎ 4,210개")).toBeVisible();
  await deck.getByRole("button", { name: "9번째 카드 결론" }).click();
  await expect(deck.getByRole("heading", { name: "굴뚝에 걸쳐서 통과" })).toBeVisible();
  await expect(deck.locator(".flow-arrival-time")).toHaveText("새벽 2:24");
  await expect(deck.locator(".flow-arrival-gift")).toBeVisible();
  await expect(deck.getByRole("definition")).toHaveText(["3,412개", "41%", "23일", "4,210개"]);
  await expect(deck.getByText("#산타컷 #걸쳐서통과")).toBeVisible();
  const [download] = await Promise.all([
    page.waitForEvent("download"),
    deck.getByRole("button", { name: "현재 카드 저장" }).click(),
  ]);
  expect(download.suggestedFilename()).toBe("santacut-recap-09.png");
  const image = await readFile(await download.path());
  expect(image.subarray(1, 4).toString()).toBe("PNG");
  expect(image.readUInt32BE(16)).toBe(1080);
  expect(image.readUInt32BE(20)).toBe(1920);
});

test("공개 중과 공개 후에 PNG를 저장할 수 있다", async ({ page }) => {
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true, dossier_available: false } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: recapDeck("reveal") }));
  await page.goto("/result");
  const card = page.locator(".flow-recap-card").first();
  const save = async () => {
    const [download] = await Promise.all([page.waitForEvent("download"), page.getByRole("button", { name: "현재 카드 저장" }).click()]);
    expect(download.suggestedFilename()).toBe("santacut-recap-01.png");
    return readFile(await download.path());
  };
  // Save once while the teaser is still the only visible line.
  await expect(card).toHaveClass(/is-staged/);
  const duringReveal = await save();
  expect(duringReveal.readUInt32BE(16)).toBe(1080);
  expect(duringReveal.readUInt32BE(20)).toBe(1920);
  await card.click();
  await expect(card).not.toHaveClass(/is-staged/);
  await expect(card.locator(".flow-recap-big")).toHaveText("3,412개");
  const animations = await card.locator(".flow-beat").evaluateAll(nodes => nodes.map(node => getComputedStyle(node).animationName));
  expect(animations.every(name => name === "none")).toBe(true);
  const afterReveal = await save();
  expect(afterReveal.readUInt32BE(16)).toBe(1080);
  expect(afterReveal.readUInt32BE(20)).toBe(1920);
});

test("실제 판정 값으로 저장한 PNG의 글자와 모양이 유지된다", async ({ page }) => {
  const exportFonts: string[] = [];
  page.on("request", request => { if (request.url().includes("/fonts/NotoSansKR-")) exportFonts.push(request.url()); });
  const deck = recapDeck("realistic-verdict");
  deck.cards = deck.cards.map(card => card.kind === "VERDICT" ? {
    ...card, score_text: "85.28", score: 85.28, cut_distance: "+20.28", cut_distance_value: 20.28,
    grade: "썰매 탑승 완료", grade_code: "GIFT_DEPARTED", rank_label: "참가자 3명 중 1등",
    verdict_line: "온기 싣고 출발, 티~원.", delivery_label: "12월 25일 밤 12:04",
    bands: bands.map(band => ({ ...band, current: band.code === "GIFT_DEPARTED" })),
  } : card);
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 8528, verdict: "판정", rank: 1, recap_available: true, dossier_available: false } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: deck }));
  await page.goto("/result");
  await page.getByRole("button", { name: /번째 카드 최종 판정$/ }).click();
  const [download] = await Promise.all([page.waitForEvent("download"), page.getByRole("button", { name: "현재 카드 저장" }).click()]);
  const image = await readFile(await download.path());
  expect(image.readUInt32BE(16)).toBe(1080);
  expect(image.readUInt32BE(20)).toBe(1920);
  expect(image).toMatchSnapshot("verdict-export.png", { maxDiffPixelRatio: 0.02 });
  expect(exportFonts.some(url => url.includes("NotoSansKR-ExportCommon.woff2"))).toBe(true);
  expect(exportFonts.some(url => url.includes("NotoSansKR-Variable.woff2"))).toBe(false);
});

test("공유 이미지 글꼴을 못 받으면 깨진 PNG 대신 오류를 보여준다", async ({ page }) => {
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true, dossier_available: false } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: recapDeck("missing-export-font") }));
  await page.route("**/fonts/NotoSansKR-ExportCommon.woff2", route => route.fulfill({ status: 404 }));
  await page.goto("/result");
  await expect(page.getByRole("region", { name: "팩폭 산타 카드" })).toBeVisible();
  await page.getByRole("button", { name: "현재 카드 저장" }).click();
  await expect(page.getByRole("status")).toContainText("공유 이미지 글꼴을 불러오지 못했어요");
});

test("드문 한글이 든 카드에는 전체 글꼴을 불러온다", async ({ page }) => {
  const deck = recapDeck("uncommon-hangul");
  deck.cards = deck.cards.map(card => card.kind === "NUMBERS" ? { ...card, santa_aside: "뷁 테스트" } : card);
  const exportFonts: string[] = [];
  page.on("request", request => { if (request.url().includes("/fonts/NotoSansKR-")) exportFonts.push(request.url()); });
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: deck }));
  await page.goto("/result");
  await expect(page.getByRole("region", { name: "팩폭 산타 카드" }).getByText("뷁 테스트")).toBeVisible();
  const [download] = await Promise.all([page.waitForEvent("download"), page.getByRole("button", { name: "현재 카드 저장" }).click()]);
  const image = await readFile(await download.path());
  expect(image.readUInt32BE(16)).toBe(1080);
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
  await expect(deck.getByText("3,412개")).toBeVisible();
  await expect(deck.locator(".flow-recap-card-top .is-pending")).toHaveText("곧 나올 등수");
  await expect(page.getByText("순위 집계 전")).toHaveCount(0);
  await page.clock.runFor(3_100);
  await expect(deck.locator(".flow-recap-card-top")).toContainText("전국 48,213등 · 상위 38%");
  await expect(deck.locator(".flow-recap-card-top .is-pending")).toHaveCount(0);
  await expect.poll(() => recapRequests).toBe(2);
  // Advance well past several poll intervals; a settled rank must not trigger more requests.
  await page.clock.runFor(10_000);
  await expect.poll(() => recapRequests).toBe(2);
});

test("리캡을 만드는 동안에는 산타 춤 화면에 머물고 리캡이 저장되면 그때 결과로 넘어간다", async ({ page }) => {
  let stage = "RECAP";
  const status = () => ({ id: "analysis-recap", status: stage, error_code: null, assessment_id: null, created_at: "2026-12-01T00:00:00Z", finished_at: null });
  await page.route("**/v1/me/analysis", route => route.fulfill({ json: status() }));
  await page.route("**/v1/analyses/analysis-recap", route => route.fulfill({ json: status() }));
  // A stream that closes at once forces the polling fallback, like the server's 5-minute close.
  await page.route("**/v1/analyses/analysis-recap/events", route => route.fulfill({ status: 503, json: { code: "ANALYSIS_STREAM_LIMIT" } }));
  await page.route("**/v1/me/result", route => route.fulfill({ json: {
    score_hundredths: 7240, verdict: "판정", comment: "평", rank: 3, tied: false,
    eta: null, ranking_pending: false, recap_available: true, dossier_available: false,
  } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: recapDeck("recap-wait") }));
  await page.clock.install();
  await page.goto("/analysis");
  await expect(page.getByRole("heading", { name: "산타가 리캡 카드를 만드는 중." })).toBeVisible();
  await page.clock.runFor(30_000);
  await expect(page).toHaveURL(/\/analysis$/);
  await expect(page.getByRole("region", { name: "팩폭 산타 카드" })).toHaveCount(0);
  stage = "RANKING_PENDING";
  await page.clock.runFor(3_100);
  await expect(page).toHaveURL(/\/result$/);
  await expect(page.getByRole("region", { name: "팩폭 산타 카드" })).toBeVisible();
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

test("장수를 고정하지 않고 아홉 장 덱의 마지막 카드까지 이동한다", async ({ page }) => {
  await page.route("**/v1/me/result", route => route.fulfill({ json: {
    score_hundredths: 7240, verdict: "판정", comment: "평", rank: 1, tied: false,
    eta: null, ranking_pending: false, recap_available: true, dossier_available: false,
  } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: recapDeck("nine-cards") }));
  await page.goto("/result");
  const cardPosition = page.locator(".flow-recap-top strong");
  await expect(cardPosition).toContainText("01 / 09");
  await page.getByRole("button", { name: /^4번째 카드 올해의 기록/ }).click();
  await expect(page.getByRole("region", { name: "팩폭 산타 카드" }).getByText("하루 214개")).toBeVisible();
  await page.getByRole("button", { name: "9번째 카드 결론" }).click();
  await expect(cardPosition).toContainText("09 / 09");
  await expect(page.getByRole("region", { name: "팩폭 산타 카드" }).locator(".flow-arrival-time")).toHaveText("새벽 2:24");
  await expect(page.getByRole("button", { name: "다음 →" })).toBeDisabled();
  await page.getByRole("button", { name: "← 이전" }).click();
  await expect(cardPosition).toContainText("08 / 09");
  await expect(page.getByRole("button", { name: "전체 9장 개별 저장", exact: true })).toBeEnabled();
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
        comparison: "방 평균의 10배 이상 · 이 방 12명 중 1위", streak_line: "최장 120일 연속, 거의 단톡 상주", santa_aside: "이 정도면 키보드가 먼저 퇴사하겠음",
        details: ["이 방 12명 중 1위 · 지분 41%", "제일 바쁜 달 8월 · 1,240개", "주말 비율 41% · 일요일 최다"] };
      case "STAT": return { ...card, teaser: "올해 가장 자주 출몰한 시간대는…", big_value: "'메리크리스마스'", caption: "자기 전 수다가 하루 중 최고치를 찍음",
        comparison: "보통 사람의 10배 이상", secondary_line: "새벽 비율 31% · 보통 사람의 5.2배", santa_aside: "내일의 나한테 졸음 떠넘기는 중임",
        details: ["이 방 12명 중 1위 · 지분 41%", "제일 바쁜 달 8월 · 1,240개", "주말 비율 41% · 일요일 최다"] };
      case "REASON": case "CUT": return { ...card, kind: coal ? (card.kind === "REASON" ? "CUT" : "KEEP") : card.kind,
        kicker: coal ? (card.kind === "REASON" ? "산타 픽 · 뻔뻔 부문" : "산타 픽 · 의외 부문") : (card.kind === "REASON" ? "산타 픽 · 인정 부문" : "산타 픽 · 뻔뻔 부문"),
        quote, chip_text: "물음표 살포율 34% 기록함", chip_note: "말풍선 12개 중 1개꼴",
        label: "약속발사대장상", line: "토요일 약속 잡자마자 물음표부터 돌렸음. 달력 앱보다 일 잘하는 사람이 등장함." };
      case "PERSONA": return { ...card, title: "약속발사대장님", persona_line: "설명은 길게 하고 답장은 '오키' 한마디로 닫는 사람.",
        traits: ["최장 연속 120일 출근", "ㅋㅎ 14,210개 쏟음", "최고 17연타 기록함"], archetype_name: "갑자기 약속 잡는 애", hero_quote: quote, hero_chip_text: "물음표 살포율 34%" };
      case "VERDICT": return coal
        ? { ...card, verdict: "내년 유망주", passed: false, grade: "대기만성형", grade_code: "COAL", stamp: "크게 될 상", cut_distance: "-32.00",
          verdict_line: "웃음 대신 단답으로 방을 지킨 한 해, 내년엔 판 뒤집는다", delivery_eta: null, delivery_label: null,
          delivery_note: "선물은 내년 크리스마스로 예약됨", band_position: 5, bands: bands.map(band => ({ ...band, current: band.code === "COAL" })) }
        : { ...card, verdict_line: "물음표 들고 다니다 결국 판을 다 깔아 준 한 해" };
      case "CONCLUSION": return { ...card, title: "약속발사대장님", hero_quote: quote, final_line: "약속은 네가 쏘고 선물은 산타가, 참가자 4명 중 2등.",
        ...(coal ? { verdict: "내년 유망주", passed: false, grade: "대기만성형", grade_code: "COAL", band_tag: "대기만성형", friend_call: "이 방에 내년 유망주 또 있음?" } : {}),
        santa_memo: "내년에도 물음표 살포 보이면 산타가 제일 먼저 답장한다.",
        highlights: [...conclusionCard(top).highlights, { label: "최장 말풍선", value: "126자" }, { label: "출석", value: "187일" }] };
      default: return card;
    }
  });
  return { ...recapDeck("worst", top), skin, cards };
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
      for (const [index, card] of deck.cards.entries()) {
        await page.getByRole("button", { name: new RegExp(`^${index + 1}번째 카드 `) }).click();
        const fit = await page.locator(".flow-recap-card").evaluate(node => {
          const art = node.querySelector(".flow-recap-art")?.getBoundingClientRect();
          const footer = node.querySelector(".flow-recap-card-bottom")!.getBoundingClientRect();
          const box = node.getBoundingClientRect();
          const texts = Array.from(node.querySelectorAll(".flow-recap-copy *")).map(child => child.getBoundingClientRect());
          const arrival = node.querySelector(".flow-arrival-panel")?.getBoundingClientRect();
          const arrivalTexts = Array.from(node.querySelectorAll(".flow-arrival-answer *")).map(child => child.getBoundingClientRect());
          return { scroll: node.scrollHeight, height: node.clientHeight, lastText: Math.max(...texts.map(rect => rect.bottom)),
            rightmost: Math.max(...texts.map(rect => rect.right)), right: box.right, limit: art?.top ?? footer.top,
            arrivalBottom: arrival ? Math.max(...arrivalTexts.map(rect => rect.bottom)) : null,
            arrivalLimit: arrival?.bottom ?? null };
        });
        expect(fit.scroll, `${card.kind} ${index + 1}`).toBeLessThanOrEqual(fit.height + 1);
        expect(fit.lastText, `${card.kind} ${index + 1}`).toBeLessThanOrEqual(fit.limit + 1);
        expect(fit.rightmost, `${card.kind} ${index + 1}`).toBeLessThanOrEqual(fit.right + 1);
        if (fit.arrivalBottom !== null && fit.arrivalLimit !== null) expect(fit.arrivalBottom, `${card.kind} arrival`).toBeLessThanOrEqual(fit.arrivalLimit + 1);
      }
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

const longReport = {
  title: "밤 11시의 소집 담당자, 올해 단톡방 감사 보고서",
  lead: "산타 감사팀은 대상자가 올해 단톡방에 남긴 말풍선 3,412개를 모두 검토했다. 총점은 72.40점으로 선물 컷 65점을 넘겨 착한 아이로 판정했다.",
  sections: [["overview", "1. 조사 개요"], ["habits", "2. 대화 습관 분석"], ["role", "3. 대화 속 역할"], ["scenes", "4. 주요 장면"], ["scores", "5. 항목별 평가"], ["verdict", "6. 종합 판정"], ["advice", "7. 산타의 권고"]]
    .map(([key, heading]) => ({ key, heading,
      paragraphs: ["이번 감사는 한 해 동안 쌓인 말풍선을 시간대와 달별로 나눠 살폈다. 밤 11시 무렵 말이 가장 많았고 주말보다 평일 저녁이 길었다.", "활동의 꾸준함도 눈에 띈다. 최장 23일 연속으로 단톡방에 출근했고 방 평균의 2.4배를 보냈다."],
      quotes: key === "scenes" ? [{ text: "이번 주 금요일 다 모여 ㄱㄱ 장소는 내가 잡을게", note: "3월, 모임 날짜를 정하던 중" }, { text: "고마워 진짜 덕분에 살았다", note: null }] : [] })),
};

test("보고서가 오면 카드 대신 긴 글로 읽고, 공유는 결론 카드로 한다", async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 720 });
  await page.route("**/v1/me/result", route => route.fulfill({ json: { score_hundredths: 7240, verdict: "판정", rank: 1, recap_available: true, dossier_available: false } }));
  await page.route("**/v1/me/recap", route => route.fulfill({ json: { ...recapDeck("report"), report: longReport, report_pending: false, recap_pending: false } }));
  await page.goto("/result");
  const deck = page.getByRole("region", { name: "팩폭 산타 카드" });
  const report = deck.getByRole("article", { name: longReport.title });
  await expect(report).toBeVisible();
  await expect(deck.locator(".flow-recap-stage")).toHaveCount(0);
  await expect(report.locator(".flow-recap-card-top")).toContainText("전국 48,213등 · 상위 38%");
  await expect(report.locator("h4")).toHaveCount(7);
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  const download = page.waitForEvent("download");
  await deck.getByRole("button", { name: "결론 카드 저장" }).click();
  expect((await download).suggestedFilename()).toBe("santacut-recap-09.png");
});
