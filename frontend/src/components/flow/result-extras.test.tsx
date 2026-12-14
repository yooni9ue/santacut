import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { AxiosError, AxiosHeaders, type AxiosAdapter } from "axios";
import { afterEach, expect, test, vi } from "vitest";
import { api } from "@/lib/api";
import { RECAP_POLL_LIMIT, RECAP_POLL_MS, RECAP_REPORT_POLL_MS, RECAP_STREAM_SAFETY_POLL_MS, recapRefetchInterval, type RecapCard, type RecapReport, type RecapResponse } from "@/lib/results";
import { cards, recap } from "@/test/recap-deck";
import { ResultExtras } from "./result-extras";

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

test("the gift verdict card sits above the deck with the score once and a jump to the conclusion-card share tools", async () => {
  renderDeck({ ...recap, recap_pending: false });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const cover = within(region).getByRole("region", { name: "산타 판정" });
  expect(region.firstElementChild).toBe(cover);
  expect(cover).toHaveClass("flow-gift-verdict", "is-gift");
  expect(within(cover).getByRole("heading", { level: 2 })).toHaveTextContent("착한 아이");
  expect(cover.querySelector(".flow-gift-verdict-score")).toHaveTextContent("72.40점");
  expect(region.querySelectorAll(".flow-recap-ruling, .flow-recap-ruling-score")).toHaveLength(0);
  expect(cover.nextElementSibling?.matches(".flow-recap-top")).toBe(true);
  expect(within(region).queryByText("자세한 분석 보기")).toBeNull();
  expect(within(cover).getByRole("link", { name: "결론 카드 공유하기" })).toHaveAttribute("href", "#recap-share-actions");
  expect(region.querySelector("#recap-share-actions")).toContainElement(screen.getByRole("button", { name: "결론 카드 공유" }));
  expect(screen.getByRole("button", { name: "결론 카드 저장" })).toBeInTheDocument();
  expect(screen.getByRole("button", { name: "전체 8장 개별 저장" })).toBeInTheDocument();
  expect(screen.getByText("서버 공유 문구")).toBeInTheDocument();
});

test("prev and next walk every card in server order and stop at both ends", async () => {
  renderDeck(recap);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(screen.getByRole("button", { name: "← 이전" })).toBeDisabled();
  const kickers: string[] = [];
  for (let index = 0; index < cards.length; index++) {
    kickers.push(card().querySelector(".flow-recap-kicker")!.textContent ?? "");
    expect(counter()).toHaveTextContent(`${String(index + 1).padStart(2, "0")} / 08`);
    if (index < cards.length - 1) goTo("다음 →");
  }
  expect(kickers).toEqual(["올해의 숫자", "올해의 기록", "올해의 기록", "산타 픽 · 인정 부문", "산타 픽 · 뻔뻔 부문", "올해의 단톡 캐릭터", "최종 판정", "결론"]);
  expect(screen.getByRole("button", { name: "다음 →" })).toBeDisabled();
  goTo("← 이전");
  expect(counter()).toHaveTextContent("07 / 08");
  goTo("1번째 카드 올해의 숫자");
  expect(counter()).toHaveTextContent("01 / 08");
  expect(screen.getByRole("button", { name: "1번째 카드 올해의 숫자" })).toHaveAttribute("aria-current", "step");
});

test("the contents list names every card, jumps to the chosen one and closes", async () => {
  renderDeck(recap);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const toggle = screen.getByRole("button", { name: "전체 카드 보기" });
  expect(toggle).toHaveAttribute("aria-expanded", "false");
  fireEvent.click(toggle);
  expect(toggle).toHaveAttribute("aria-expanded", "true");
  const list = screen.getByLabelText("전체 카드 목록");
  expect(within(list).getAllByRole("button").map(button => button.textContent)).toEqual([
    "01올해의 숫자", "02올해의 기록 · 올해 가장 자주 출몰한 시간은", "03올해의 기록 · 올해 제일 많이 친 입버릇은",
    "04산타 픽 · 인정 부문", "05산타 픽 · 뻔뻔 부문", "06올해의 단톡 캐릭터", "07최종 판정", "08결론",
  ]);
  fireEvent.click(within(list).getByRole("button", { name: "06올해의 단톡 캐릭터" }));
  expect(screen.queryByLabelText("전체 카드 목록")).toBeNull();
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
  goTo("4번째 카드 산타 픽 · 인정 부문");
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

test("record cards carry their teaser in the card buttons and evidence without a kicker falls back to 산타 픽", async () => {
  const bare = { ...cards[4], kicker: undefined } as RecapCard;
  renderDeck({ ...recap, cards: [cards[1], { ...bare, index: 1 } as RecapCard] });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(screen.getByRole("button", { name: "1번째 카드 올해의 기록 · 올해 가장 자주 출몰한 시간은" })).toBeInTheDocument();
  goTo("2번째 카드 산타 픽");
  expect(card().querySelector(".flow-recap-kicker")).toHaveTextContent(/^산타 픽$/);
});

test("while the card writer is still going a writing slot closes the deck, share tools wait, and written cards replace it", async () => {
  const early = { ...recap, ranking_pending: true, cards: cards.slice(0, 3), recap_pending: true, report: null, report_pending: false };
  const client = renderDeck(early);
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(within(region).getByRole("status")).toHaveTextContent("산타가 남은 카드를 쓰는 중이에요");
  expect(counter()).toHaveTextContent("01 / 04");
  expect(screen.queryByRole("button", { name: "결론 카드 저장" })).toBeNull();
  expect(screen.queryByRole("link", { name: "결론 카드 공유하기" })).toBeNull();
  // The gift verdict and score are known from the start, before the ruling cards are written.
  expect(region.querySelector(".flow-gift-verdict-score")).toHaveTextContent(/^72\.40점$/);
  goTo("4번째 카드 산타가 쓰는 중인 카드");
  const slot = within(region).getByRole("article", { name: "산타가 쓰는 중인 카드" });
  expect(slot).toHaveAttribute("aria-busy", "true");
  expect(slot.querySelectorAll(".flow-recap-placeholder").length).toBeGreaterThan(0);
  expect(screen.getByRole("button", { name: "다음 →" })).toBeDisabled();

  act(() => { client.setQueryData(["me", "recap"], { ...early, cards, recap_pending: false }); });
  await waitFor(() => expect(counter()).toHaveTextContent("04 / 08"));
  expect(card().querySelector(".flow-recap-kicker")).toHaveTextContent("산타 픽 · 인정 부문");
  expect(within(region).queryByRole("article", { name: "산타가 쓰는 중인 카드" })).toBeNull();
  expect(screen.queryByText("산타가 남은 카드를 쓰는 중이에요")).toBeNull();
  expect(screen.getByRole("button", { name: "결론 카드 저장" })).toBeInTheDocument();
});

test("the short verdict shows eligibility and the actual delivery order, including ties", async () => {
  renderDeck({ ...recap, gift_eligible: true, delivery_sequence: 3, rank: 2, report: null });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(within(region).getByRole("heading", { name: "착한 아이" })).toBeInTheDocument();
  expect(within(region).getByText("선물 받을 수 있어요")).toBeInTheDocument();
  expect(within(region).getByText("3번째로 받아요")).toBeInTheDocument();
  expect(region.querySelector(".flow-recap-report")).toBeNull();
  expect(screen.getByRole("button", { name: "결론 카드 공유" })).toBeInTheDocument();
});

test("a child without a gift has no delivery order even if the ranking contains one", async () => {
  renderDeck({ ...recap, skin: "COAL", gift_eligible: false, delivery_sequence: null, report: null });
  expect(await screen.findByRole("heading", { name: "나쁜 아이" })).toBeInTheDocument();
  expect(screen.getByText("올해 선물은 없어요")).toBeInTheDocument();
  expect(screen.getByText("해당 없음")).toBeInTheDocument();
});

test("while ranking is pending the verdict is already visible and the order waits", async () => {
  renderDeck({ ...recap, gift_eligible: true, delivery_sequence: null, ranking_pending: true, recap_pending: true, cards: cards.slice(0, 3), report: null });
  expect(await screen.findByRole("heading", { name: "착한 아이" })).toBeInTheDocument();
  expect(screen.getByText("순서를 정하고 있어요")).toBeInTheDocument();
  expect(screen.queryByRole("button", { name: "결론 카드 저장" })).toBeNull();
});

test("the gift verdict keeps the server's delivery time visible", async () => {
  renderDeck({ ...recap, gift_eligible: true, report: null });
  const verdict = (await screen.findByRole("heading", { name: "착한 아이" })).closest(".flow-gift-verdict")!;
  expect(within(verdict as HTMLElement).getByText("선물 도착 예정")).toBeInTheDocument();
  expect(within(verdict as HTMLElement).getByText("12월 25일 새벽")).toBeInTheDocument();
});

test("the result API order can fill the gap while an older recap API omits it", async () => {
  api.defaults.adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: recap }));
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><ResultExtras recapAvailable deliverySequence={7} /></QueryClientProvider>);
  expect(await screen.findByText("7번째로 받아요")).toBeInTheDocument();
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
