import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, cleanup, fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { AxiosError, AxiosHeaders, type AxiosAdapter } from "axios";
import { afterEach, expect, test, vi } from "vitest";
import { api } from "@/lib/api";
import { RECAP_POLL_LIMIT, RECAP_POLL_MS, RECAP_REPORT_POLL_MS, RECAP_STREAM_SAFETY_POLL_MS, recapRefetchInterval, type AnalysisScope, type RecapCard, type RecapReport, type RecapResponse } from "@/lib/results";
import { setOnScreenRatio } from "@/test/intersection";
import { cards, recap } from "@/test/recap-deck";
import { judgmentCards, judgmentRecap, naughtyJudgmentCards } from "@/test/judgment-deck";
import { AUTO_ADVANCE_LONG_MS, AUTO_ADVANCE_MS, REVEAL_MS, ResultExtras, WRITING_STEP_MS, WRITING_STEPS } from "./result-extras";

const original = api.defaults.adapter;
afterEach(() => { api.defaults.adapter = original; });

function renderDeck(data: RecapResponse) {
  api.defaults.adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data }));
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><ResultExtras recapAvailable /></QueryClientProvider>);
  return client;
}
const card = () => screen.getByRole("region", { name: "팩폭 산타 카드" }).querySelector<HTMLElement>(".flow-recap-stage .flow-recap-card")!;
const counter = () => screen.getByText("지금 카드").parentElement!;
const goTo = (name: string) => fireEvent.click(screen.getByRole("button", { name }));
/** Opens the contents list and picks the row whose text starts with the two-digit slide number. */
function jumpTo(slide: number) {
  if (!screen.queryByLabelText("카드 목차")) goTo("목차");
  const row = within(screen.getByLabelText("카드 목차")).getAllByRole("button").find(button => button.textContent?.startsWith(String(slide).padStart(2, "0")));
  fireEvent.click(row!);
}

/** A report an older result may still carry; the page must never draw it (owner decision 2026-12-14). */
const report: RecapReport = {
  title: "'고마워' 장인의 밤 11시 소집 판결문",
  lead: "총점 72.40점으로 선물 컷을 넘겼습니다.",
  summary_points: ["총점 72.40점으로 선물 컷을 넘겼습니다.", "밤 11시에 가장 많이 말합니다."],
  sections: [
    { key: "ruling", heading: "1. 산타의 판결", headline: "이분이 이 방의 대화량을 떠받칩니다", facts: ["말풍선 3,412개"], paragraphs: ["이번 분석은 한 해 전체를 봅니다."], quotes: [] },
    { key: "nice", heading: "2. 착한 짓 장부", headline: "고맙다는 말은 아꼈다", facts: [], paragraphs: ["장부 문단입니다."], quotes: [] },
    { key: "naughty", heading: "3. 나쁜 짓 장부", headline: "약속은 늘 먼저 깼다", facts: [], paragraphs: ["장부 문단입니다."], quotes: [] },
  ],
};

test("the result is always the card carousel, even when an older result still carries a report", async () => {
  renderDeck({ ...recap, skin: "COAL", report, report_pending: false, recap_pending: false });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(region.querySelector(".flow-recap-stage")).not.toBeNull();
  expect(counter()).toHaveTextContent("01 / 08");
  expect(card()).toHaveClass("flow-recap-card", "is-numbers", "is-coal");
  expect(card().querySelector(".flow-recap-card-top")).toHaveTextContent("참가자 126,000명 중 48,213등 · 상위 38%");
  expect(region.querySelector(".flow-recap-report")).toBeNull();
  for (const text of [report.title, "1. 산타의 판결", "2. 착한 짓 장부", "3. 나쁜 짓 장부", "판결 한눈에", "이분이 이 방의 대화량을 떠받칩니다"]) {
    expect(within(region).queryByText(text)).toBeNull();
  }
  expect(within(region).queryByRole("navigation", { name: "보고서 목차" })).toBeNull();
  expect(region).not.toHaveTextContent("보고서");
});

test("the deck opens the result with no separate gift verdict card, and every card has its own share and save buttons (2026-12-15)", async () => {
  renderDeck({ ...recap, recap_pending: false });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(within(region).queryByRole("region", { name: "산타 판정" })).toBeNull();
  expect(region.querySelector(".flow-gift-verdict")).toBeNull();
  expect(region.firstElementChild).toHaveClass("flow-recap-top");
  expect(region.querySelectorAll(".flow-recap-ruling, .flow-recap-ruling-score")).toHaveLength(0);
  expect(within(region).queryByText("자세한 분석 보기")).toBeNull();
  expect(within(region).queryByRole("link", { name: "결론 카드 공유하기" })).toBeNull();
  const share = screen.getByRole("button", { name: "올해의 숫자 카드 공유" });
  expect(share).toHaveTextContent("이 카드 공유");
  expect(region.querySelector("#recap-share-actions")).toContainElement(share);
  expect(screen.getByRole("button", { name: "올해의 숫자 카드 저장" })).toHaveTextContent("이 카드 저장");
  goTo("다음 →");
  expect(screen.getByRole("button", { name: "올해의 기록 · 올해 가장 자주 출몰한 시간은 카드 저장" })).toBeInTheDocument();
  expect(screen.getByRole("button", { name: "전체 8장 개별 저장" })).toBeInTheDocument();
  expect(screen.getByText("서버 공유 문구")).toBeInTheDocument();
});

test("prev and next walk every card in server order and stop at both ends", async () => {
  renderDeck(recap);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(screen.getByRole("button", { name: "← 이전" })).toBeDisabled();
  const kickers: string[] = [];
  for (let index = 0; index < cards.length; index++) {
    kickers.push((card().querySelector(".flow-recap-kicker") ?? card().querySelector(".flow-concl-eyebrow"))!.textContent ?? "");
    expect(counter()).toHaveTextContent(`${String(index + 1).padStart(2, "0")} / 08`);
    if (index < cards.length - 1) goTo("다음 →");
  }
  expect(kickers).toEqual(["올해의 숫자", "올해의 기록", "올해의 기록", "착한 짓", "나쁜 짓", "올해의 단톡 캐릭터", "최종 판정", "2026 산타 장부 결산"]);
  expect(screen.getByRole("button", { name: "다음 →" })).toBeDisabled();
  goTo("← 이전");
  expect(counter()).toHaveTextContent("07 / 08");
  jumpTo(1);
  expect(counter()).toHaveTextContent("01 / 08");
});

test("the contents list names every card, jumps to the chosen one and closes", async () => {
  renderDeck(recap);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const toggle = screen.getByRole("button", { name: "목차" });
  expect(toggle).toHaveAttribute("aria-expanded", "false");
  fireEvent.click(toggle);
  expect(toggle).toHaveAttribute("aria-expanded", "true");
  const list = screen.getByLabelText("카드 목차");
  expect(within(list).getAllByRole("button").map(button => button.textContent)).toEqual([
    "01올해의 숫자", "02올해의 기록 · 올해 가장 자주 출몰한 시간은", "03올해의 기록 · 올해 제일 많이 친 입버릇은",
    "04착한 짓 · 약속발사상", "05나쁜 짓 · 물음표장인상", "06올해의 단톡 캐릭터", "07최종 판정", "08결론",
  ]);
  expect(within(list).getByRole("button", { name: "04착한 짓 · 약속발사상" })).toHaveClass("is-nice");
  expect(within(list).getByRole("button", { name: "05나쁜 짓 · 물음표장인상" }).querySelector("svg.flow-side-mark")).not.toBeNull();
  fireEvent.click(within(list).getByRole("button", { name: "06올해의 단톡 캐릭터" }));
  expect(screen.queryByLabelText("카드 목차")).toBeNull();
  expect(counter()).toHaveTextContent("06 / 08");
  expect(card().querySelector(".flow-recap-kicker")).toHaveTextContent("올해의 단톡 캐릭터");
});

test("a tap on a staged card skips its reveal to the final state", async () => {
  renderDeck(recap);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(card()).toHaveClass("is-staged");
  fireEvent.click(card());
  expect(card()).not.toHaveClass("is-staged");
  expect(card()).toHaveTextContent("3,412개");
  goTo("다음 →");
  expect(card()).toHaveClass("is-staged");
  // Good and naughty deeds play their reveal too; the persona card does not.
  jumpTo(4);
  expect(card()).toHaveClass("is-staged", "is-side-nice");
  jumpTo(6);
  expect(card()).not.toHaveClass("is-staged");
});

test("a card first shown off screen keeps its final state, and only a card that first shows on screen plays its reveal (owner report 2026-12-15)", async () => {
  setOnScreenRatio(0);
  renderDeck(recap);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(card()).not.toHaveClass("is-staged");
  expect(card()).toHaveTextContent("3,412개");
  act(() => setOnScreenRatio(.5));
  act(() => setOnScreenRatio(1));
  expect(card()).not.toHaveClass("is-staged");
  goTo("다음 →");
  expect(card()).toHaveClass("is-staged");
  act(() => setOnScreenRatio(.3));
  goTo("다음 →");
  expect(card()).not.toHaveClass("is-staged");
  act(() => setOnScreenRatio(1));
  expect(card()).not.toHaveClass("is-staged");
  goTo("← 이전");
  expect(card()).not.toHaveClass("is-staged");
});

test("a revisited card does not replay, and Enter or Space skips a reveal", async () => {
  renderDeck(recap);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(card()).toHaveClass("is-staged");
  goTo("다음 →");
  fireEvent.keyDown(card(), { key: "Enter" });
  expect(card()).not.toHaveClass("is-staged");
  goTo("다음 →");
  fireEvent.keyDown(card(), { key: " " });
  expect(card()).not.toHaveClass("is-staged");
  goTo("← 이전");
  goTo("← 이전");
  expect(card().querySelector(".flow-recap-kicker")).toHaveTextContent("올해의 숫자");
  expect(card()).not.toHaveClass("is-staged");
});

test("a horizontal swipe follows the finger and settles on the next card", async () => {
  renderDeck(recap);
  const deck = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const stage = deck.querySelector<HTMLElement>(".flow-recap-stage")!;
  vi.useFakeTimers();
  try {
    fireEvent.touchStart(stage, { touches: [{ clientX: 280, clientY: 200 }] });
    fireEvent.touchMove(stage, { touches: [{ clientX: 180, clientY: 205 }] });
    expect(stage.querySelector(".flow-recap-slide")).toHaveStyle({ transform: "translate3d(-100px, 0, 0)" });
    expect(stage.querySelector(".flow-recap-slide.is-next")).toBeInTheDocument();
    expect(counter()).toHaveTextContent("01 / 08");
    fireEvent.touchEnd(stage, { changedTouches: [{ clientX: 180, clientY: 205 }] });
    expect(stage).toHaveClass("is-settling");
    act(() => vi.advanceTimersByTime(280));
    expect(counter()).toHaveTextContent("02 / 08");
    expect(stage.querySelector(".flow-recap-slide.is-neighbor")).toBeNull();
    expect(card().querySelector(".flow-recap-kicker")).toHaveTextContent("올해의 기록");
    fireEvent.touchStart(stage, { touches: [{ clientX: 100, clientY: 200 }] });
    fireEvent.touchMove(stage, { touches: [{ clientX: 210, clientY: 205 }] });
    expect(stage.querySelector(".flow-recap-slide.is-previous")).toBeInTheDocument();
    fireEvent.touchEnd(stage, { changedTouches: [{ clientX: 210, clientY: 205 }] });
    act(() => vi.advanceTimersByTime(280));
    expect(counter()).toHaveTextContent("01 / 08");
  } finally {
    vi.useRealTimers();
  }
});

test("vertical and short swipes keep the current card", async () => {
  renderDeck(recap);
  const deck = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const stage = deck.querySelector<HTMLElement>(".flow-recap-stage")!;
  vi.useFakeTimers();
  try {
    fireEvent.touchStart(stage, { touches: [{ clientX: 240, clientY: 200 }] });
    fireEvent.touchMove(stage, { touches: [{ clientX: 220, clientY: 300 }] });
    fireEvent.touchEnd(stage, { changedTouches: [{ clientX: 220, clientY: 300 }] });
    expect(stage.querySelector(".flow-recap-slide.is-neighbor")).toBeNull();
    fireEvent.touchStart(stage, { touches: [{ clientX: 240, clientY: 200 }] });
    fireEvent.touchMove(stage, { touches: [{ clientX: 218, clientY: 202 }] });
    fireEvent.touchEnd(stage, { changedTouches: [{ clientX: 218, clientY: 202 }] });
    act(() => vi.advanceTimersByTime(280));
    expect(counter()).toHaveTextContent("01 / 08");
    expect(stage.querySelector(".flow-recap-slide.is-neighbor")).toBeNull();
    fireEvent.touchStart(stage, { touches: [{ clientX: 240, clientY: 200 }] });
    fireEvent.touchMove(stage, { touches: [{ clientX: 210, clientY: 202 }] });
    expect(stage.querySelector(".flow-recap-slide.is-next")).toBeInTheDocument();
    fireEvent.touchMove(stage, { touches: [{ clientX: 210, clientY: 300 }] });
    expect(stage.querySelector(".flow-recap-slide.is-neighbor")).toBeNull();
    expect(stage.querySelector(".flow-recap-slide")).toHaveStyle({ transform: "translate3d(0px, 0, 0)" });
  } finally {
    vi.useRealTimers();
  }
});

test("record cards carry their teaser in the contents and an old deed card without kicker or side falls back to its kind", async () => {
  const bare = { ...cards[4], kicker: undefined, side: undefined } as RecapCard;
  renderDeck({ ...recap, cards: [cards[1], { ...bare, index: 1 } as RecapCard] });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  goTo("목차");
  expect(within(screen.getByLabelText("카드 목차")).getByRole("button", { name: "01올해의 기록 · 올해 가장 자주 출몰한 시간은" })).toBeInTheDocument();
  jumpTo(2);
  expect(card().querySelector(".flow-recap-kicker")).toHaveTextContent(/^나쁜 짓$/);
  expect(card()).toHaveClass("is-side-naughty");
});

test("while the card writer is still going a writing slot closes the deck, share tools wait, and written cards replace it", async () => {
  const early = { ...recap, ranking_pending: true, cards: cards.slice(0, 3), recap_pending: true, report: null, report_pending: false };
  const client = renderDeck(early);
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(within(region).getByRole("status")).toHaveTextContent("산타가 남은 카드를 쓰는 중이에요");
  expect(counter()).toHaveTextContent("01 / 04");
  expect(screen.queryByRole("button", { name: /카드 저장$/ })).toBeNull();
  expect(screen.queryByRole("button", { name: /카드 공유$/ })).toBeNull();
  jumpTo(4);
  const slot = within(region).getByRole("article", { name: "4장 가운데 4장, 산타가 쓰는 중인 카드" });
  expect(slot).toHaveAttribute("aria-busy", "true");
  expect(slot.querySelectorAll(".flow-recap-placeholder").length).toBeGreaterThan(0);
  expect(screen.getByRole("button", { name: "다음 →" })).toBeDisabled();

  act(() => { client.setQueryData(["me", "recap"], { ...early, cards, recap_pending: false }); });
  await waitFor(() => expect(counter()).toHaveTextContent("04 / 08"));
  expect(card().querySelector(".flow-recap-kicker")).toHaveTextContent("착한 짓");
  expect(within(region).queryByRole("article", { name: /산타가 쓰는 중인 카드/ })).toBeNull();
  expect(screen.queryByText("산타가 남은 카드를 쓰는 중이에요")).toBeNull();
  expect(screen.getByRole("button", { name: "착한 짓 · 약속발사상 카드 저장" })).toBeInTheDocument();
});

test("a failed rank refresh stops polling and shows the error next to the last deck", async () => {
  const pending = { ...recap, rank: null, top_percent: null, ranking_pending: true, cards: cards.map(item => ({ ...item, rank: null, rank_label: "곧 나올 등수", top_percent: null })) };
  const config = { headers: new AxiosHeaders() };
  const failure = new AxiosError("failed", undefined, config, undefined, { status: 500, statusText: "", headers: {}, data: {}, config });
  api.defaults.adapter = vi.fn<AxiosAdapter>()
    .mockImplementationOnce(async request => ({ config: request, status: 200, statusText: "OK", headers: {}, data: pending }))
    .mockRejectedValue(failure);
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><ResultExtras recapAvailable /></QueryClientProvider>);
  expect(await screen.findByText("곧 나올 등수")).toBeInTheDocument();
  const query = client.getQueryCache().find<RecapResponse | null>({ queryKey: ["me", "recap"] })!;
  expect(recapRefetchInterval(query.state)).toBe(RECAP_POLL_MS);
  await act(() => client.refetchQueries({ queryKey: ["me", "recap"] }));
  expect(await screen.findByRole("alert")).toHaveTextContent("새 결과 카드를 불러오지 못했어요.");
  expect(screen.getByRole("region", { name: "팩폭 산타 카드" })).toBeInTheDocument();
  expect(recapRefetchInterval(query.state)).toBe(false);
});

test("polling keeps going while the rank, the cards or an older report are pending, and stops at the cap", () => {
  const base = { status: "success" as const, dataUpdateCount: 1 };
  expect(recapRefetchInterval({ ...base, data: { ...recap, report_pending: true } })).toBe(RECAP_REPORT_POLL_MS);
  expect(recapRefetchInterval({ ...base, data: { ...recap, recap_pending: true } })).toBe(RECAP_POLL_MS);
  expect(recapRefetchInterval({ ...base, data: { ...recap, report } })).toBe(false);
  expect(recapRefetchInterval({ ...base, dataUpdateCount: RECAP_POLL_LIMIT, data: { ...recap, recap_pending: true } })).toBe(false);
});

test("while the recap stream is live the page only polls slowly and the pushed finished deck fills in", async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true });
  try {
    const waiting = { ...recap, ranking_pending: true, cards: cards.slice(0, 3), recap_pending: true, report: null, report_pending: false };
    const adapter = vi.fn<AxiosAdapter>(async request => ({ config: request, status: 200, statusText: "OK", headers: {}, data: waiting }));
    api.defaults.adapter = adapter;
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(<QueryClientProvider client={client}><ResultExtras recapAvailable streaming /></QueryClientProvider>);
    expect(await screen.findByText("산타가 남은 카드를 쓰는 중이에요")).toBeInTheDocument();
    await act(() => vi.advanceTimersByTimeAsync(RECAP_STREAM_SAFETY_POLL_MS - 500));
    expect(adapter).toHaveBeenCalledTimes(1);
    act(() => { client.setQueryData(["me", "recap"], { ...waiting, cards, recap_pending: false }); });
    await waitFor(() => expect(counter()).toHaveTextContent("01 / 08"));
    expect(screen.queryByText("산타가 남은 카드를 쓰는 중이에요")).toBeNull();
  } finally { vi.useRealTimers(); }
});

const scope: AnalysisScope = { file_message_count: 10_909, file_first_date: "2019-04-01", file_last_date: "2026-12-07", period_start: "2026-01-01", period_end: "2026-12-07",
  analyzed_message_count: 8_812, analyzed_self_count: 412, sampled: false, sampled_message_count: 8_812, sampled_self_count: 412 };
const progress = () => screen.getByRole("progressbar", { name: "카드 진행" });
function setReducedMotion(reduce: boolean) {
  Object.defineProperty(window, "matchMedia", { configurable: true, writable: true, value: (query: string) => ({ matches: reduce && query.includes("reduce"), media: query, addEventListener() {}, removeEventListener() {} }) });
}
afterEach(() => { Reflect.deleteProperty(window, "matchMedia"); vi.useRealTimers(); });

test("the deck has one progress bar with a segment per card, marking good and naughty deeds, and announces each card", async () => {
  renderDeck(recap);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(screen.getAllByRole("progressbar")).toHaveLength(1);
  expect(progress()).toHaveAttribute("aria-valuenow", "1");
  expect(progress()).toHaveAttribute("aria-valuemax", "8");
  expect(progress()).toHaveAttribute("aria-valuetext", "8장 가운데 1장 · 올해의 숫자");
  const segments = progress().querySelectorAll(":scope > span");
  expect(segments).toHaveLength(8);
  expect(segments[3]).toHaveClass("is-nice");
  expect(segments[4]).toHaveClass("is-naughty");
  expect(progress().querySelectorAll("button")).toHaveLength(0);
  jumpTo(5);
  expect(progress()).toHaveAttribute("aria-valuetext", "8장 가운데 5장 · 나쁜 짓 · 물음표장인상");
  expect(segments[3]).toHaveClass("is-done");
  expect(screen.getByText("8장 가운데 5장, 나쁜 짓 · 물음표장인상")).toHaveAttribute("aria-live", "polite");
  expect(card()).toHaveAttribute("aria-roledescription", "카드");
  expect(card()).toHaveAccessibleName("8장 가운데 5장, 나쁜 짓 · 물음표장인상");
});

test("with a scope the cover opens the deck, and without one the first server card does", async () => {
  renderDeck({ ...recap, scope });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(counter()).toHaveTextContent("01 / 09");
  expect(card()).toHaveClass("is-cover");
  expect(card()).toHaveTextContent("산타가 2026년 대화를 읽었어요");
  expect(card()).toHaveTextContent("8,812개");
  goTo("다음 →");
  expect(card()).toHaveClass("is-numbers");
  // The cover is not a server card, so sharing still counts the server deck.
  expect(screen.getByRole("button", { name: "전체 8장 개별 저장" })).toBeInTheDocument();
});

test("a tap on the left third goes back, the rest of the card goes on, and arrow keys do the same", async () => {
  setReducedMotion(true);
  renderDeck(recap);
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const stage = region.querySelector<HTMLElement>(".flow-recap-stage")!;
  vi.spyOn(stage, "getBoundingClientRect").mockReturnValue({ left: 0, width: 300, top: 0, height: 533, right: 300, bottom: 533, x: 0, y: 0, toJSON: () => ({}) });
  fireEvent.click(card(), { clientX: 250 });
  expect(counter()).toHaveTextContent("02 / 08");
  fireEvent.click(card(), { clientX: 150 });
  expect(counter()).toHaveTextContent("03 / 08");
  fireEvent.click(card(), { clientX: 60 });
  expect(counter()).toHaveTextContent("02 / 08");
  fireEvent.keyDown(stage, { key: "ArrowRight" });
  expect(counter()).toHaveTextContent("03 / 08");
  fireEvent.keyDown(stage, { key: "ArrowLeft" });
  fireEvent.keyDown(stage, { key: "ArrowLeft" });
  fireEvent.keyDown(stage, { key: "ArrowLeft" });
  expect(counter()).toHaveTextContent("01 / 08");
  expect(stage).toHaveAttribute("tabindex", "0");
});

test("under reduced motion there is no reveal, no auto-advance and no pause button", async () => {
  setReducedMotion(true);
  vi.useFakeTimers({ shouldAdvanceTime: true });
  renderDeck(recap);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(card()).not.toHaveClass("is-staged");
  expect(screen.queryByRole("button", { name: "자동 넘김" })).toBeNull();
  await act(() => vi.advanceTimersByTimeAsync(AUTO_ADVANCE_LONG_MS * 3));
  expect(counter()).toHaveTextContent("01 / 08");
});

test("the deck moves on by itself after the dwell time, pauses on the pause button with the time left kept, and stops at the last card", async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true });
  renderDeck({ ...recap, cards: cards.slice(0, 3) });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const first = AUTO_ADVANCE_MS + REVEAL_MS;
  await act(() => vi.advanceTimersByTimeAsync(first - 1_000));
  expect(counter()).toHaveTextContent("01 / 03");
  expect(progress().querySelector(".is-active i")).toHaveClass("is-running");
  const pause = screen.getByRole("button", { name: "자동 넘김" });
  expect(pause).toHaveAttribute("aria-pressed", "true");
  fireEvent.click(pause);
  expect(screen.getByRole("button", { name: "자동 넘김" })).toHaveAttribute("aria-pressed", "false");
  expect(progress().querySelector(".is-active i")).toHaveClass("is-paused");
  await act(() => vi.advanceTimersByTimeAsync(first * 2));
  expect(counter()).toHaveTextContent("01 / 03");
  fireEvent.click(screen.getByRole("button", { name: "자동 넘김" }));
  await act(() => vi.advanceTimersByTimeAsync(1_200));
  expect(counter()).toHaveTextContent("02 / 03");
  await act(() => vi.advanceTimersByTimeAsync(AUTO_ADVANCE_LONG_MS + REVEAL_MS));
  expect(counter()).toHaveTextContent("03 / 03");
  await act(() => vi.advanceTimersByTimeAsync(AUTO_ADVANCE_LONG_MS * 3));
  expect(counter()).toHaveTextContent("03 / 03");
  expect(progress().querySelector(".is-active i")).toHaveClass("is-full");
  expect(screen.getByRole("button", { name: /처음부터 다시 보기/ })).toBeInTheDocument();
});

test("the deck does not move on until at least half of the stage is on screen, and stops again when scrolled away", async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true });
  setOnScreenRatio(.4);
  renderDeck({ ...recap, scope, cards: cards.slice(0, 3) });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const first = AUTO_ADVANCE_MS + REVEAL_MS;
  expect(card()).toHaveClass("is-cover");
  expect(card()).not.toHaveClass("is-staged");
  await act(() => vi.advanceTimersByTimeAsync(first * 2));
  expect(counter()).toHaveTextContent("01 / 04");
  expect(progress().querySelector(".is-active i")).toHaveClass("is-paused");
  act(() => setOnScreenRatio(.6));
  // The cover was already painted in its final state, so scrolling it into view never hides its text again.
  expect(card()).not.toHaveClass("is-staged");
  expect(progress().querySelector(".is-active i")).toHaveClass("is-running");
  act(() => setOnScreenRatio(0));
  await act(() => vi.advanceTimersByTimeAsync(first * 2));
  expect(counter()).toHaveTextContent("01 / 04");
  act(() => setOnScreenRatio(1));
  await act(() => vi.advanceTimersByTimeAsync(first + 100));
  expect(counter()).toHaveTextContent("02 / 04");
  // A card that first shows while the stage is on screen plays its reveal.
  expect(card()).toHaveClass("is-staged");
  expect(within(region).getByRole("group", { name: /카드를 눌러 넘겨요/ })).toHaveAttribute("tabindex", "0");
});

test("a hidden tab, an open contents list and a held press all pause the deck, and a long press does not count as a tap", async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true });
  let hidden = false;
  Object.defineProperty(document, "hidden", { configurable: true, get: () => hidden });
  try {
    renderDeck({ ...recap, cards: cards.slice(0, 3) });
    const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
    const first = AUTO_ADVANCE_MS + REVEAL_MS;
    hidden = true;
    act(() => { document.dispatchEvent(new Event("visibilitychange")); });
    await act(() => vi.advanceTimersByTimeAsync(first * 2));
    expect(counter()).toHaveTextContent("01 / 03");
    hidden = false;
    act(() => { document.dispatchEvent(new Event("visibilitychange")); });
    goTo("목차");
    await act(() => vi.advanceTimersByTimeAsync(first * 2));
    expect(counter()).toHaveTextContent("01 / 03");
    goTo("목차");
    const stage = region.querySelector<HTMLElement>(".flow-recap-stage")!;
    fireEvent.click(card());
    expect(card()).not.toHaveClass("is-staged");
    fireEvent.pointerDown(stage);
    await act(() => vi.advanceTimersByTimeAsync(first * 2));
    expect(counter()).toHaveTextContent("01 / 03");
    fireEvent.pointerUp(stage);
    fireEvent.click(card());
    expect(counter()).toHaveTextContent("01 / 03");
    await act(() => vi.advanceTimersByTimeAsync(first + 100));
    expect(counter()).toHaveTextContent("02 / 03");
  } finally {
    Reflect.deleteProperty(document, "hidden");
  }
});

test("auto-advance waits at the writing slot until the written cards land", async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true });
  renderDeck({ ...recap, cards: cards.slice(0, 1), recap_pending: true, ranking_pending: true });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  await act(() => vi.advanceTimersByTimeAsync(AUTO_ADVANCE_MS + REVEAL_MS + 100));
  expect(counter()).toHaveTextContent("02 / 02");
  await act(() => vi.advanceTimersByTimeAsync(AUTO_ADVANCE_LONG_MS * 2));
  expect(counter()).toHaveTextContent("02 / 02");
  expect(card()).toHaveAttribute("aria-busy", "true");
});

test("the writing slot says Santa is sorting the ledgers, counts the cards already in and steps through its progress (2026-12-15)", async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true });
  renderDeck({ ...recap, cards: cards.slice(0, 3), recap_pending: true, ranking_pending: true });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  jumpTo(4);
  expect(card()).toHaveTextContent("산타가 착한 짓·나쁜 짓 장부를 정리하는 중");
  expect(card()).toHaveTextContent("벌써 카드 3장 도착");
  const steps = () => within(card()).getByRole("list", { name: "장부 정리 순서" });
  expect(within(steps()).getAllByRole("listitem").map(item => item.textContent)).toEqual([...WRITING_STEPS]);
  expect(steps().querySelector("[aria-current=step]")).toHaveTextContent(WRITING_STEPS[0]);
  await act(() => vi.advanceTimersByTimeAsync(WRITING_STEP_MS + 50));
  expect(steps().querySelector("[aria-current=step]")).toHaveTextContent(WRITING_STEPS[1]);
  expect(within(steps()).getByText(WRITING_STEPS[0])).toHaveClass("is-done");
  // Autoplay stays off on the slot while it animates.
  expect(progress().querySelector(".is-active i")).toHaveClass("is-full");
  expect(counter()).toHaveTextContent("04 / 04");
});

test("the verdict and summary slides say 착한 아이 or 나쁜 아이 with the arrival, from the response when the cards lack the fields (2026-12-15)", async () => {
  renderDeck({ ...recap, gift_eligible: true });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  jumpTo(7);
  expect(within(card()).getByRole("heading", { level: 3 })).toHaveTextContent(/^착한 아이$/);
  expect(card().querySelector(".flow-recap-delivery b")).toHaveTextContent(/^선물 도착 예정 12월 25일 새벽$/);
  jumpTo(8);
  expect(within(card()).getByRole("heading", { level: 3 })).toHaveTextContent(/^착한 아이$/);
  expect(card().querySelector(".flow-recap-delivery")).toHaveTextContent(/^선물 도착 예정 12월 25일 새벽$/);
});

test("a naughty response prints 나쁜 아이 on the summary slide and no arrival", async () => {
  renderDeck({ ...recap, skin: "GIFT", gift_eligible: false });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  jumpTo(8);
  expect(within(card()).getByRole("heading", { level: 3 })).toHaveTextContent(/^나쁜 아이$/);
  expect(card()).not.toHaveTextContent("선물 도착 예정");
});

test("an older summary card without deed slots borrows the deck's first good and naughty cards; a null slot stays empty", async () => {
  const { best_nice: _nice, worst_naughty: _naughty, ...legacy } = cards[7] as Extract<RecapCard, { kind: "CONCLUSION" }>;
  void _nice; void _naughty;
  renderDeck({ ...recap, cards: [...cards.slice(0, 7), legacy as RecapCard] });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  jumpTo(8);
  expect(within(card()).getByRole("region", { name: "착한 짓 TOP 3" })).toHaveTextContent("1약속발사상");
  expect(within(card()).getByRole("region", { name: "나쁜 짓 TOP 3" })).toHaveTextContent("1물음표장인상");
  expect(card()).not.toHaveTextContent(/null|undefined/);
});

test("a server summary with no naughty deed and none in the deck keeps that side as not found", async () => {
  renderDeck({ ...recap, cards: [cards[3], { ...cards[7], index: 1, worst_naughty: null } as RecapCard] });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  jumpTo(2);
  expect(within(card()).getByRole("region", { name: "나쁜 짓 TOP 3" })).toHaveTextContent("산타가 못 찾았어요");
});

// v3 judgment deck (docs/design/recap-judgment-deck.md). The server sends judgment kinds in `cards` with deck_version 3.
const toneButton = () => screen.getByRole("button", { name: /^말투 / });
function renderJudgment(data: RecapResponse = judgmentRecap) {
  setReducedMotion(true);
  return renderDeck({ ...data, recap_pending: false });
}

test("a v3 deck opens on the judgment card with no cover, in contract order, and each card shares and saves itself", async () => {
  renderJudgment();
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(counter()).toHaveTextContent("01 / 11");
  expect(card()).toHaveClass("flow-judge-card", "is-judgment", "is-gift");
  expect(within(card()).getByRole("heading", { level: 3 })).toHaveTextContent("착한 아이");
  expect(region.querySelector(".flow-gift-verdict")).toBeNull();
  goTo("목차");
  expect(within(screen.getByLabelText("카드 목차")).getAllByRole("button").map(button => button.textContent)).toEqual([
    "01산타의 판정", "02착한 짓 1위", "03나쁜 짓 1위", "04점수 계산서", "05방 안 칭호", "06올해의 장면", "07올해의 활동", "08올해의 단짝", "09최종 선고", "10판결 요약", "11우리 방 판결표",
  ]);
  goTo("목차");
  expect(screen.getByRole("button", { name: "산타의 판정 카드 공유" })).toHaveTextContent("이 카드 공유");
  expect(screen.getByRole("button", { name: "산타의 판정 카드 저장" })).toHaveTextContent("이 카드 저장");
  expect(screen.getByRole("button", { name: "전체 11장 개별 저장" })).toBeInTheDocument();
  // The share toggles live only on the share cards.
  expect(screen.queryByRole("group", { name: "공유 카드 설정" })).toBeNull();
  jumpTo(9);
  expect(screen.getByRole("button", { name: "최종 선고 카드 저장" })).toBeInTheDocument();
  expect(screen.queryByRole("group", { name: "공유 카드 설정" })).toBeNull();
  jumpTo(10);
  expect(screen.getByRole("group", { name: "공유 카드 설정" })).toBeInTheDocument();
  expect(region).not.toHaveTextContent(/null|undefined/);
});

test("a deck without deck_version keeps the old cards and has no tone button", async () => {
  renderDeck({ ...recap, recap_pending: false });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(card()).toHaveClass("is-numbers");
  expect(card()).not.toHaveClass("flow-judge-card");
  expect(screen.queryByRole("button", { name: /^말투 / })).toBeNull();
  expect(screen.getByRole("button", { name: "올해의 숫자 카드 저장" })).toBeInTheDocument();
});

test("v3 kinds sent without deck_version are not drawn by the old renderer", async () => {
  renderDeck({ ...judgmentRecap, deck_version: null, cards: [...judgmentCards, cards[0]] as unknown as RecapResponse["cards"], recap_pending: false });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(counter()).toHaveTextContent("01 / 01");
  expect(card()).toHaveClass("is-numbers");
});

test("the tone button defaults to spicy, switches every toned line and keeps the choice", async () => {
  window.localStorage.removeItem("santacut.recap.tone");
  renderJudgment();
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(toneButton()).toHaveClass("flow-recap-tone");
  expect(toneButton()).toHaveAttribute("aria-pressed", "true");
  expect(toneButton()).toHaveTextContent("매운맛");
  expect(card()).toHaveTextContent("약속 잡는 건 너, 정작 늦는 것도 너. 그래도 선물은 준다.");
  fireEvent.click(toneButton());
  expect(toneButton()).toHaveAttribute("aria-pressed", "false");
  expect(toneButton()).toHaveTextContent("순한맛");
  expect(card()).toHaveTextContent("약속은 늘 네가 먼저 잡았어. 산타가 고마워해.");
  expect(card()).not.toHaveTextContent("그래도 선물은 준다.");
  expect(window.localStorage.getItem("santacut.recap.tone")).toBe("mild");
  jumpTo(9);
  expect(card()).toHaveTextContent("착하게 산 한 해, 선물로 돌려받는다.");
  cleanup();
  renderJudgment();
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(toneButton()).toHaveAttribute("aria-pressed", "false");
  expect(card()).toHaveTextContent("약속은 늘 네가 먼저 잡았어.");
  fireEvent.click(toneButton());
  expect(window.localStorage.getItem("santacut.recap.tone")).toBe("spicy");
});

test("the tone still switches when storage throws", async () => {
  const get = vi.spyOn(Storage.prototype, "getItem").mockImplementation(() => { throw new DOMException("blocked", "SecurityError"); });
  const set = vi.spyOn(Storage.prototype, "setItem").mockImplementation(() => { throw new DOMException("blocked", "SecurityError"); });
  try {
    renderJudgment();
    await screen.findByRole("region", { name: "팩폭 산타 카드" });
    expect(toneButton()).toHaveAttribute("aria-pressed", "true");
    fireEvent.click(toneButton());
    expect(set).toHaveBeenCalled();
    expect(toneButton()).toHaveAttribute("aria-pressed", "false");
    expect(card()).toHaveTextContent("약속은 늘 네가 먼저 잡았어.");
  } finally { get.mockRestore(); set.mockRestore(); }
});

test("on the share cards the toggles mask speakers as 나 / ○○ and hide quotes, also in the export copy", async () => {
  renderJudgment();
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  jumpTo(11);
  const group = screen.getByRole("group", { name: "공유 카드 설정" });
  const mask = within(group).getByRole("button", { name: "이름 가리기" });
  const quotes = within(group).getByRole("button", { name: "인용문 숨기기" });
  expect(mask).toHaveAttribute("aria-pressed", "false");
  expect(quotes).toHaveAttribute("aria-pressed", "false");
  const speakers = () => Array.from(card().querySelectorAll("tbody th")).map(cell => cell.firstChild?.textContent);
  expect(speakers()).toEqual(["본인", "상대1", "상대2", "상대3", "상대4"]);
  fireEvent.click(mask);
  expect(mask).toHaveAttribute("aria-pressed", "true");
  expect(speakers()).toEqual(["나", "○○", "○○", "○○", "○○"]);
  fireEvent.click(quotes);
  expect(quotes).toHaveAttribute("aria-pressed", "true");
  fireEvent.click(mask);
  expect(speakers()).toEqual(["본인", "상대1", "상대2", "상대3", "상대4"]);
  // Evidence cards outside the share pair keep their quotes as sent.
  jumpTo(2);
  expect(card().querySelector("blockquote")).toHaveTextContent("토요일 7시 강남역 ㄱ? 내가 예약할게");
});

test("a 나쁜 아이 deck opens on 나쁜 아이 and is sentenced to 석탄", async () => {
  renderJudgment({ ...judgmentRecap, gift_eligible: false, cards: naughtyJudgmentCards as unknown as RecapResponse["cards"] });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(within(card()).getByRole("heading", { level: 3 })).toHaveTextContent("나쁜 아이");
  expect(card()).toHaveClass("is-coal");
  jumpTo(9);
  expect(within(card()).getByRole("heading", { level: 3 })).toHaveTextContent("석탄");
  jumpTo(10);
  expect(card()).toHaveClass("is-coal");
  expect(card()).toHaveTextContent("석탄 도착");
});

/** Stubs the PNG path: fonts load, html2canvas draws, the canvas encodes. Returns the share and download spies. */
function stubExport({ canShare }: { canShare: boolean }) {
  vi.spyOn(window, "requestAnimationFrame").mockImplementation(callback => { callback(0); return 0; });
  Object.defineProperty(document, "fonts", { configurable: true, value: { load: vi.fn(async () => [{ status: "loaded" }]), ready: Promise.resolve() } });
  vi.spyOn(HTMLCanvasElement.prototype, "getContext").mockReturnValue({ drawImage: vi.fn() } as unknown as ReturnType<HTMLCanvasElement["getContext"]> & WebGL2RenderingContext);
  vi.spyOn(HTMLCanvasElement.prototype, "toBlob").mockImplementation(function (callback) { callback(new Blob(["png"], { type: "image/png" })); });
  const share = vi.fn(async () => {});
  Object.defineProperty(navigator, "share", { configurable: true, value: share });
  Object.defineProperty(navigator, "canShare", { configurable: true, value: vi.fn(() => canShare) });
  const createObjectURL = vi.fn(() => "blob:card");
  Object.defineProperty(URL, "createObjectURL", { configurable: true, value: createObjectURL });
  Object.defineProperty(URL, "revokeObjectURL", { configurable: true, value: vi.fn() });
  const downloads: string[] = [];
  vi.spyOn(HTMLAnchorElement.prototype, "click").mockImplementation(function (this: HTMLAnchorElement) { downloads.push(this.download); });
  return { share, downloads };
}
afterEach(() => {
  for (const key of ["share", "canShare"]) Reflect.deleteProperty(navigator, key);
  Reflect.deleteProperty(document, "fonts");
  vi.restoreAllMocks();
});
vi.mock("html2canvas-pro", () => ({ default: vi.fn(async () => document.createElement("canvas")) }));

test("sharing a card sends its PNG through Web Share when files can be shared", async () => {
  const { share, downloads } = stubExport({ canShare: true });
  renderJudgment();
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  jumpTo(10);
  fireEvent.click(screen.getByRole("button", { name: "판결 요약 카드 공유" }));
  await waitFor(() => expect(share).toHaveBeenCalledTimes(1));
  const [payload] = share.mock.calls[0] as unknown as [{ files: File[]; text: string }];
  expect(payload.files[0].name).toBe("santacut-recap-10.png");
  expect(payload.files[0].type).toBe("image/png");
  expect(payload.text).toBe("산타 판결: 착한 아이 72.40점");
  expect(downloads).toEqual([]);
  await waitFor(() => expect(screen.getByRole("button", { name: "판결 요약 카드 공유" })).toBeEnabled());
});

test("sharing falls back to a download when files cannot be shared, and saving always downloads", async () => {
  const { share, downloads } = stubExport({ canShare: false });
  renderJudgment();
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  jumpTo(11);
  fireEvent.click(screen.getByRole("button", { name: "우리 방 판결표 카드 공유" }));
  expect(await screen.findByText("공유 메뉴를 사용할 수 없어 이미지를 저장했어요.")).toBeInTheDocument();
  expect(share).not.toHaveBeenCalled();
  expect(downloads).toEqual(["santacut-recap-11.png"]);
  jumpTo(1);
  fireEvent.click(screen.getByRole("button", { name: "산타의 판정 카드 저장" }));
  await waitFor(() => expect(downloads).toEqual(["santacut-recap-11.png", "santacut-recap-01.png"]));
});

test("the export copy draws the share card with the viewer's toggles", async () => {
  stubExport({ canShare: false });
  const html2canvas = (await import("html2canvas-pro")).default as unknown as ReturnType<typeof vi.fn>;
  const drawn: string[] = [];
  html2canvas.mockImplementation(async (node: HTMLElement) => { drawn.push(node.textContent ?? ""); return document.createElement("canvas"); });
  renderJudgment();
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  jumpTo(11);
  fireEvent.click(screen.getByRole("button", { name: "이름 가리기" }));
  fireEvent.click(screen.getByRole("button", { name: "우리 방 판결표 카드 저장" }));
  await waitFor(() => expect(drawn).toHaveLength(1));
  expect(drawn[0]).toContain("○○");
  expect(drawn[0]).not.toContain("상대1");
  expect(drawn[0]).toContain("santacut.me ✳");
});
