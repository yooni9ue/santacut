import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, fireEvent, render, screen, within } from "@testing-library/react";
import { AxiosError, AxiosHeaders, type AxiosAdapter } from "axios";
import { afterEach, expect, test, vi } from "vitest";
import { api } from "@/lib/api";
import { RECAP_POLL_MS, recapRefetchInterval, type RecapCard, type RecapReport, type RecapResponse } from "@/lib/results";
import { ResultExtras } from "./result-extras";

const original = api.defaults.adapter;
afterEach(() => { api.defaults.adapter = original; });

const top = { width: 1080, height: 1920, score_text: "72.40", rank: 48213, rank_label: "전국 48,213등 · 상위 38%", top_percent: 38 };
const bands = [["PREMIUM", "굴뚝 프리패스", "90+"], ["GIFT_DEPARTED", "썰매 탑승 완료", "75~89"], ["SCRAPED_THROUGH", "굴뚝에 걸쳐서 통과", "65~74"], ["ONE_STEP_SHORT", "내년 맨 앞줄 대기", "55~64"], ["OFF_LIST", "내년 다크호스", "50~54"], ["COAL", "대기만성형", "≤49"]]
  .map(([code, label, range]) => ({ code, label, range, current: code === "SCRAPED_THROUGH" }));
const highlights = [{ label: "말풍선", value: "3,412개" }, { label: "단톡 지분", value: "41%" }, { label: "최장 연속", value: "23일" }, { label: "올해 ㅋㅎ", value: "4,210개" }];
// Recap v2 order: numbers → stats → evidence → persona → verdict → conclusion. Strings are neutral examples.
const cards: RecapCard[] = [
  { ...top, index: 0, kind: "NUMBERS", total: 126000, teaser: "올해 단톡방에 보낸 말풍선은…", message_count: 3412, big_value: "3,412개", comparison: "방 평균의 2.4배 · 5명 중 1위", longest_streak_days: 23, streak_line: "최장 23일 연속 단톡 출근", santa_aside: "조용할 틈을 안 주는 타입" },
  { ...top, index: 1, kind: "STAT", stat: "TIME", metric_key: "peak_hour", teaser: "올해 가장 자주 출몰한 시간은…", big_value: "밤 11시", caption: "자기 전 수다가 하루 중 최고치", comparison: null, secondary_line: "새벽 비율 31%", santa_aside: "내일의 나한테 졸음 떠넘김", chart: { type: "bar24", values: Array.from({ length: 24 }, (_, hour) => hour === 23 ? 40 : hour), highlight: 23 }, reveal: "SLOT" },
  { ...top, index: 2, kind: "STAT", stat: "HABIT", metric_key: "phrase_q", teaser: "올해 제일 많이 친 입버릇은…", big_value: "'ㄱ?' 19번", caption: "2위랑 격차가 꽤 남", comparison: "방 평균의 4.4배", secondary_line: "2위 '진짜' 12번", santa_aside: "'ㄱ?' 하면 떠오르는 얼굴", chart: null, reveal: "FLIP" },
  { ...top, index: 3, kind: "REASON", kicker: "산타 픽 · 인정 부문", ordinal: 1, quote: "○○이는 언제 가능?", chip_text: "'ㄱ?' 19번", chip_note: "내 최다 입버릇", label: "약속발사상", line: "판은 늘 여기서 열렸다. 거절은 받아 본 적 없다.", dim_tag: null },
  { ...top, index: 4, kind: "CUT", kicker: "산타 픽 · 뻔뻔 부문", ordinal: 1, quote: null, chip_text: "'고마워' 0번", chip_note: null, label: "감사품절상", line: "고맙다는 말이 품절됐다.", dim_tag: null },
  { ...top, index: 5, kind: "PERSONA", kicker: "올해의 단톡 캐릭터", title: "약속 발사대", persona_line: "설명은 길게 하고 답장은 짧게 닫는 사람.", traits: ["최고 17연타", "평균 11자"], archetype_code: "CAROL_LEADER", archetype_name: "호들갑 원탑", type_percent: 12, hero_quote: "○○이는 언제 가능?", hero_chip_text: null },
  { ...top, index: 6, kind: "VERDICT", teaser: "그래서 산타의 올해 판정은…", verdict: "착한 아이", passed: true, score: 72.4, cut: 65, cut_distance: "+7.40", cut_distance_value: 7.4, grade: "굴뚝에 걸쳐서 통과", grade_code: "SCRAPED_THROUGH", verdict_line: "물음표 들고 겨우 통과한 한 해", delivery_eta: "2026-12-24T17:24:00Z", delivery_label: "12월 25일 새벽 2:24", delivery_note: null, stamp: "겨우 실었다", band_position: 2, bands },
  { ...top, index: 7, kind: "CONCLUSION", verdict: "착한 아이", passed: true, grade: "굴뚝에 걸쳐서 통과", grade_code: "SCRAPED_THROUGH", band_tag: "걸쳐서통과", band_position: 2, title: "약속 발사대", archetype_code: "CAROL_LEADER", archetype_name: "호들갑 원탑", type_percent: 12, hero_quote: "○○이는 언제 가능?", hero_chip_text: "ㅋㅎ 639개", final_line: "약속은 네가 쏘고 선물은 산타가.", santa_memo: "내년에도 'ㄱ?' 보이면 산타가 먼저 알아본다.", cut_distance: "+7.40", friend_call: "우리 방에서 나보다 착한 애 나와", highlights },
];
const recap: RecapResponse = { assessment_id: "a", skin: "GIFT", score: 72.4, score_text: "72.40", share_text: "서버 공유 문구", rank: 48213, top_percent: 38, ranking_pending: false, cards };

function renderDeck(data: RecapResponse) {
  api.defaults.adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data }));
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><ResultExtras recapAvailable /></QueryClientProvider>);
}
const card = () => screen.getByRole("region", { name: "팩폭 산타 카드" }).querySelector<HTMLElement>(".flow-recap-card")!;
const goTo = (name: string) => fireEvent.click(screen.getByRole("button", { name }));

test("the v2 deck draws every kind in server order with the rank bar and every server line", async () => {
  renderDeck(recap);
  const deck = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(within(deck).getByText("지금 카드").parentElement).toHaveTextContent("01 / 08");
  const expectations: Array<[string, string[]]> = [
    ["올해의 숫자", ["올해 단톡방에 보낸 말풍선은…", "3,412개", "방 평균의 2.4배 · 5명 중 1위", "최장 23일 연속 단톡 출근", "조용할 틈을 안 주는 타입"]],
    ["올해의 기록", ["밤 11시", "자기 전 수다가 하루 중 최고치", "새벽 비율 31%", "내일의 나한테 졸음 떠넘김"]],
    ["올해의 기록", ["'ㄱ?' 19번", "방 평균의 4.4배", "2위 '진짜' 12번"]],
    ["산타 픽 · 인정 부문", ["○○이는 언제 가능?", "내 최다 입버릇", "약속발사상"]],
    ["산타 픽 · 뻔뻔 부문", ["'고마워' 0번", "감사품절상"]],
    ["올해의 단톡 캐릭터", ["약속 발사대", "설명은 길게 하고 답장은 짧게 닫는 사람.", "최고 17연타", "평균 11자", "호들갑 원탑", "이 유형 12%"]],
    ["최종 판정", ["그래서 산타의 올해 판정은…", "착한 아이", "겨우 실었다", "물음표 들고 겨우 통과한 한 해", "12월 25일 새벽 2:24 굴뚝 도착"]],
    ["결론", ["굴뚝에 걸쳐서 통과", "약속 발사대 · 호들갑 원탑", "약속은 네가 쏘고 선물은 산타가.", "새벽 2:24", "#산타컷 #걸쳐서통과"]],
  ];
  for (const [index, [kicker, texts]] of expectations.entries()) {
    const face = card();
    expect(face.querySelector(".flow-recap-card-top")).toHaveTextContent("전국 48,213등 · 상위 38%");
    expect(face.querySelector(".flow-recap-kicker")).toHaveTextContent(kicker);
    for (const text of texts) expect(within(face).getAllByText(text).length).toBeGreaterThan(0);
    expect(face).not.toHaveTextContent(/GIFT|COAL/);
    if (index < expectations.length - 1) goTo("다음 →");
  }
  expect(screen.getByText("지금 카드").parentElement).toHaveTextContent("08 / 08");
  expect(screen.getByRole("button", { name: "전체 8장 개별 저장" })).toBeInTheDocument();
  expect(screen.queryByText("농담 빼고 보기")).not.toBeInTheDocument();
  expect(screen.getByText("서버 공유 문구")).toBeInTheDocument();
});

test("supporting facts draw as a dot list and the catchphrase TOP 5 as a numbered chart", async () => {
  const numbers = { ...cards[0], details: ["이 방 5명 중 1위", "제일 바쁜 달 8월 · 40개"] } as RecapCard;
  const habit = { ...cards[2], ranking: ["'ㄱ?' 19번", "'진짜' 12번", "'ㅇㅋ' 9번", "'헐' 7번", "'빨리' 5번"], details: ["ㅋㅎ 4,210개", "최고 17연타"] } as RecapCard;
  renderDeck({ ...recap, cards: [numbers, { ...habit, index: 1 } as RecapCard, { ...cards[1], index: 2 } as RecapCard] });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(within(screen.getByRole("list", { name: "보조 기록" })).getAllByRole("listitem").map(item => item.textContent)).toEqual(["이 방 5명 중 1위", "제일 바쁜 달 8월 · 40개"]);
  expect(card()).toHaveClass("is-dense");
  goTo("다음 →");
  const rows = within(screen.getByRole("list", { name: "입버릇 TOP 5" })).getAllByRole("listitem");
  expect(rows.map(row => row.textContent)).toEqual(["1'ㄱ?'19번", "2'진짜'12번", "3'ㅇㅋ'9번", "4'헐'7번", "5'빨리'5번"]);
  expect(rows[0]).toHaveClass("is-top");
  expect(within(screen.getByRole("list", { name: "보조 기록" })).getAllByRole("listitem")).toHaveLength(2);
  goTo("다음 →");
  expect(screen.queryByRole("list", { name: "입버릇 TOP 5" })).toBeNull();
  expect(screen.queryByRole("list", { name: "보조 기록" })).toBeNull();
});

test("null lines leave no empty slots and a missing chart pulls the lines up", async () => {
  const lean = { ...recap, cards: [
    { ...cards[0], comparison: null, streak_line: null, longest_streak_days: null },
    { ...cards[1], chart: null, comparison: null, secondary_line: null },
    { ...cards[5], persona_line: null, traits: [], hero_quote: null, hero_chip_text: null, type_percent: null },
    { ...cards[7], highlights: [], hero_quote: null, hero_chip_text: null, santa_memo: undefined },
  ] } as RecapResponse;
  renderDeck(lean);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(card().querySelector(".flow-recap-boxcap.is-accent")).toBeNull();
  expect(card().querySelector(".flow-recap-streak")).toBeNull();
  expect(card()).toHaveTextContent("3,412개");
  goTo("다음 →");
  expect(card().querySelector(".flow-recap-bars")).toBeNull();
  expect(card().querySelector(".flow-recap-secondary")).toBeNull();
  goTo("다음 →");
  expect(card().querySelector(".flow-recap-traits")).toBeNull();
  expect(card().querySelector(".flow-recap-persona-line")).toBeNull();
  expect(card().querySelector(".flow-recap-bubble")).toBeNull();
  goTo("다음 →");
  expect(screen.queryByRole("definition")).toBeNull();
  expect(card().querySelector(".flow-recap-highlights")).toBeNull();
  expect(card().querySelectorAll(".flow-recap-copy > :empty")).toHaveLength(0);
});

test("the stat chart lights only the highlight bar and unknown stats keep the same shape", async () => {
  const future = { ...cards[1], index: 2, stat: "FUTURE_STAT", reveal: "SPARKLE", big_value: "42회", chart: { type: "bar12", values: [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12], highlight: 4 } } as RecapCard;
  renderDeck({ ...recap, cards: [cards[1], future] });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const bars = screen.getByRole("img", { name: "시간대별 말풍선 막대 그래프" }).querySelectorAll("i");
  expect(bars).toHaveLength(24);
  expect(Array.from(bars).filter(bar => bar.classList.contains("is-current")).map(bar => Array.from(bars).indexOf(bar))).toEqual([23]);
  goTo("다음 →");
  expect(card().querySelector(".flow-recap-kicker")).toHaveTextContent("올해의 기록");
  expect(card()).toHaveTextContent("42회");
  expect(card().querySelector(".flow-recap-big")).toHaveClass("is-plain");
  expect(screen.getByRole("img", { name: "달별 말풍선 막대 그래프" }).querySelectorAll("i.is-current")).toHaveLength(1);
});

test("the verdict mini table lights only the current band and a below-cut deck prints the server delivery note", async () => {
  renderDeck(recap);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  goTo("7번째 카드 최종 판정");
  const current = screen.getByRole("list", { name: "산타컷 구간표" }).querySelectorAll("[aria-current=true]");
  expect(current).toHaveLength(1);
  expect(current[0]).toHaveTextContent("굴뚝에 걸쳐서 통과");
  expect(current[0]).toHaveTextContent("나 72.40점");
  expect(screen.getByText("선물 컷 65")).toBeInTheDocument();
  expect(card().querySelector(".flow-recap-rank-chip.is-big")).toHaveTextContent("전국 48,213등 · 상위 38%");
});

test("the below-cut deck keeps the server words and never draws the delivery chip", async () => {
  const coalBands = bands.map(band => ({ ...band, current: band.code === "COAL" }));
  const verdict = { ...cards[6], verdict: "내년 유망주", passed: false, grade: "대기만성형", grade_code: "COAL", stamp: "크게 될 상", delivery_eta: null, delivery_label: null, delivery_note: "선물은 내년 크리스마스로 예약됨", band_position: 5, bands: coalBands } as RecapCard;
  renderDeck({ ...recap, skin: "COAL", cards: [cards[4], { ...cards[3], kind: "KEEP", kicker: "산타 픽 · 의외 부문", index: 1 } as RecapCard, verdict] });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(card().querySelector(".flow-recap-kicker")).toHaveTextContent("산타 픽 · 뻔뻔 부문");
  expect(screen.getByText("'고마워' 0번")).toHaveClass("is-giant");
  goTo("다음 →");
  expect(card().querySelector(".flow-recap-kicker")).toHaveTextContent("산타 픽 · 의외 부문");
  goTo("다음 →");
  expect(card()).toHaveClass("is-coal");
  expect(card()).toHaveTextContent("내년 유망주");
  expect(card()).toHaveTextContent("선물은 내년 크리스마스로 예약됨");
  expect(card()).not.toHaveTextContent(/굴뚝 도착|석탄|COAL/);
});

test("the last card reveals the verdict delivery, while a below-cut deck keeps its note", async () => {
  renderDeck(recap);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  goTo("8번째 카드 결론");
  expect(card()).toHaveClass("is-staged");
  expect(card().querySelector(".flow-arrival-date")).toHaveTextContent("12월 25일");
  expect(card().querySelector(".flow-arrival-time")).toHaveTextContent("새벽 2:24");
  expect(card().querySelector(".flow-arrival-gift")).toBeInTheDocument();
  fireEvent.click(card());
  expect(card()).not.toHaveClass("is-staged");
});

test("the last card shows the server note when there is no delivery time", async () => {
  const verdict = { ...cards[6], delivery_eta: null, delivery_label: null, delivery_note: "선물은 내년 크리스마스로 예약됨" } as RecapCard;
  renderDeck({ ...recap, skin: "COAL", cards: [verdict, cards[7]] });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  goTo("2번째 카드 결론");
  expect(card().querySelector(".flow-arrival-note")).toHaveTextContent("선물은 내년 크리스마스로 예약됨");
  expect(card().querySelector(".flow-arrival-time")).toBeNull();
});

test("conclusion highlights draw 0 to 6 cells, switching to a denser grid past four", async () => {
  const six = [...highlights, { label: "최장 말풍선", value: "26자" }, { label: "출석", value: "187일" }];
  renderDeck({ ...recap, cards: [{ ...cards[7], highlights: six } as RecapCard] });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const grid = card().querySelector(".flow-recap-highlights")!;
  expect(grid).toHaveClass("is-dense");
  expect(within(grid as HTMLElement).getAllByRole("definition").map(cell => cell.textContent)).toEqual(six.map(item => item.value));
  expect(card()).toHaveTextContent("내년에도 'ㄱ?' 보이면 산타가 먼저 알아본다.");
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
    expect(deck.querySelector(".flow-recap-top strong")).toHaveTextContent("01 / 08");
    fireEvent.touchEnd(stage, { changedTouches: [{ clientX: 180, clientY: 205 }] });
    expect(stage).toHaveClass("is-settling");
    act(() => vi.advanceTimersByTime(280));
    expect(deck.querySelector(".flow-recap-top strong")).toHaveTextContent("02 / 08");
    expect(stage.querySelector(".flow-recap-slide.is-neighbor")).toBeNull();
    expect(card().querySelector(".flow-recap-kicker")).toHaveTextContent("올해의 기록");
    fireEvent.touchStart(stage, { touches: [{ clientX: 100, clientY: 200 }] });
    fireEvent.touchMove(stage, { touches: [{ clientX: 210, clientY: 205 }] });
    expect(stage.querySelector(".flow-recap-slide.is-previous")).toBeInTheDocument();
    fireEvent.touchEnd(stage, { changedTouches: [{ clientX: 210, clientY: 205 }] });
    act(() => vi.advanceTimersByTime(280));
    expect(deck.querySelector(".flow-recap-top strong")).toHaveTextContent("01 / 08");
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
    expect(deck.querySelector(".flow-recap-top strong")).toHaveTextContent("01 / 08");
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

test("record cards carry their teaser in the card list and evidence without a kicker falls back to 산타 픽", async () => {
  const bare = { ...cards[4], kicker: undefined } as RecapCard;
  renderDeck({ ...recap, cards: [cards[1], { ...bare, index: 1 } as RecapCard] });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(screen.getByRole("button", { name: "1번째 카드 올해의 기록 · 올해 가장 자주 출몰한 시간은" })).toBeInTheDocument();
  expect(card().querySelector(".flow-recap-kicker")).toHaveTextContent(/^올해의 기록$/);
  goTo("2번째 카드 산타 픽");
  expect(card().querySelector(".flow-recap-kicker")).toHaveTextContent(/^산타 픽$/);
});

test("a small ranked population prints the server label on every card", async () => {
  const small = { ...recap, top_percent: null, cards: cards.map(item => ({ ...item, top_percent: null, rank_label: "참가자 4명 중 2등" })) } as RecapResponse;
  renderDeck(small);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  for (const item of small.cards) {
    expect(card().querySelector(".flow-recap-card-top")).toHaveTextContent("참가자 4명 중 2등");
    if (item.index < small.cards.length - 1) goTo("다음 →");
  }
  expect(screen.queryByText(/전국 2등|상위 undefined/)).not.toBeInTheDocument();
});

test("a pending rank prints the server label in the pending style chosen by ranking_pending", async () => {
  const pending = { ...recap, rank: null, top_percent: null, ranking_pending: true, cards: cards.map(item => ({ ...item, rank: null, rank_label: "곧 나올 등수", top_percent: null })) };
  renderDeck(pending);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(card().querySelector(".flow-recap-card-top .is-pending")).toHaveTextContent("곧 나올 등수");
  expect(screen.queryByText(/순위 집계 전/)).not.toBeInTheDocument();
});

test("a deck without any rank_label never composes rank text from rank fields", async () => {
  const unlabeled = { ...recap, rank: 2, top_percent: 12, cards: cards.map(item => ({ ...item, rank: 2, top_percent: 12, rank_label: undefined })) } as RecapResponse;
  renderDeck(unlabeled);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  for (const item of unlabeled.cards) {
    expect(within(card()).getAllByRole("img", { name: "순위 계산 중" })[0]).toHaveClass("flow-recap-rank-skeleton");
    expect(card()).not.toHaveTextContent(/전국|상위 12%/);
    if (item.index < unlabeled.cards.length - 1) goTo("다음 →");
  }
});

test("a card missing rank_label borrows the deck label instead of building one", async () => {
  const mixed = { ...recap, cards: cards.map((item, index) => ({ ...item, rank: 2, top_percent: 12, rank_label: index === 3 ? "참가자 4명 중 2등" : null })) } as RecapResponse;
  renderDeck(mixed);
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(card().querySelector(".flow-recap-card-top")).toHaveTextContent("참가자 4명 중 2등");
  goTo("7번째 카드 최종 판정");
  expect(card().querySelector(".flow-recap-rank-chip.is-big")).toHaveTextContent("참가자 4명 중 2등");
  expect(screen.queryByText(/전국 2등/)).not.toBeInTheDocument();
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

test("a deck saved before v2 still draws its cutline card", async () => {
  const legacy: RecapCard = { ...top, index: 1, kind: "CUTLINE", total: 126000, grade: "굴뚝에 걸쳐서 통과", grade_code: "SCRAPED_THROUGH", band_detail: "바지 걸렸는데 통과", band_position: 2, bands };
  renderDeck({ ...recap, cards: [{ ...cards[6], index: 0, teaser: undefined, bands: undefined } as RecapCard, legacy] });
  await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(card()).toHaveTextContent("착한 아이");
  goTo("2번째 카드 산타컷 표");
  const current = screen.getByRole("list", { name: "산타컷 구간표" }).querySelectorAll("[aria-current=true]");
  expect(current).toHaveLength(1);
  expect(current[0]).toHaveTextContent("나 72.40점");
});

const report: RecapReport = {
  title: "밤 11시의 소집 담당자, 올해 단톡방 감사 보고서",
  lead: "산타 감사팀은 말풍선 3,412개를 모두 검토했다.",
  sections: [
    { key: "overview", heading: "1. 조사 개요", paragraphs: ["이번 감사는 한 해 전체를 본다.", "활동의 꾸준함도 살폈다."], quotes: [{ text: "오늘 뭐 먹지", note: null }] },
    { key: "scenes", heading: "4. 주요 장면", paragraphs: ["첫 장면은 모임을 여는 말이다.", "두 번째 장면은 감사 인사다."], quotes: [
      { text: "이번 주 금요일 다 모여 ㄱㄱ", note: "3월, 모임 날짜를 정하던 중" },
      { text: "고마워 진짜 덕분에 살았다", note: "도움을 받은 뒤 바로 남긴 말" },
    ] },
  ],
};

test("a ready report replaces the carousel with a long-form page on the card skin, keeping rank and card sharing", async () => {
  renderDeck({ ...recap, skin: "COAL", report, report_pending: false, recap_pending: false });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const page = within(region).getByRole("article", { name: report.title });
  expect(page).toHaveClass("flow-recap-card", "flow-recap-report", "is-coal");
  expect(region.querySelector(".flow-recap-stage")).toBeNull();
  expect(screen.queryByText("지금 카드")).toBeNull();
  expect(page.querySelector(".flow-recap-card-top")).toHaveTextContent("전국 48,213등 · 상위 38%");
  expect(within(page).getByRole("heading", { level: 3 })).toHaveTextContent(report.title);
  expect(within(page).getByText(report.lead)).toBeInTheDocument();
  expect(page.querySelector(".flow-recap-chips")).toHaveTextContent("굴뚝에 걸쳐서 통과72.40점컷 +7.40");
  expect(within(page).getAllByRole("heading", { level: 4 }).map(heading => heading.textContent)).toEqual(["1. 조사 개요", "4. 주요 장면"]);
  const overview = within(page).getByRole("region", { name: "1. 조사 개요" });
  expect(Array.from(overview.querySelectorAll("p, blockquote")).map(node => node.textContent)).toEqual(["이번 감사는 한 해 전체를 본다.", "활동의 꾸준함도 살폈다.", "오늘 뭐 먹지"]);
  const scenes = within(page).getByRole("region", { name: "4. 주요 장면" });
  expect(Array.from(scenes.querySelectorAll("blockquote, figcaption, p")).map(node => node.textContent)).toEqual([
    "이번 주 금요일 다 모여 ㄱㄱ", "3월, 모임 날짜를 정하던 중", "첫 장면은 모임을 여는 말이다.",
    "고마워 진짜 덕분에 살았다", "도움을 받은 뒤 바로 남긴 말", "두 번째 장면은 감사 인사다.",
  ]);
  expect(scenes.querySelectorAll(".flow-recap-bubble")).toHaveLength(2);
  expect(screen.getByRole("button", { name: "결론 카드 공유" })).toBeInTheDocument();
  expect(screen.getByRole("button", { name: "전체 8장 개별 저장" })).toBeInTheDocument();
  expect(screen.getByText("서버 공유 문구")).toBeInTheDocument();
  expect(screen.queryByText(/보고서를 쓰는 중/)).toBeNull();
});

test("without a report the cards stay as today, with a small note while the report is still being written", async () => {
  renderDeck({ ...recap, ranking_pending: true, report: null, report_pending: true, recap_pending: false });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(region.querySelector(".flow-recap-stage")).toBeInTheDocument();
  expect(within(region).getByRole("status")).toHaveTextContent("산타 감사팀이 보고서를 쓰는 중이에요");
  expect(region.querySelector(".flow-recap-report")).toBeNull();
});

test("a finished wait without a report keeps the card deck and no pending note", async () => {
  renderDeck({ ...recap, report: null, report_pending: false });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(within(region).getByText("지금 카드").parentElement).toHaveTextContent("01 / 08");
  expect(screen.queryByText(/보고서를 쓰는 중/)).toBeNull();
});

test("polling keeps going while the cards or the report are pending and the report replaces the cards when it lands", async () => {
  const base = { status: "success" as const, dataUpdateCount: 1 };
  expect(recapRefetchInterval({ ...base, data: { ...recap, report_pending: true } })).toBe(RECAP_POLL_MS);
  expect(recapRefetchInterval({ ...base, data: { ...recap, recap_pending: true } })).toBe(RECAP_POLL_MS);
  expect(recapRefetchInterval({ ...base, data: { ...recap, report } })).toBe(false);
  expect(recapRefetchInterval({ ...base, dataUpdateCount: 40, data: { ...recap, report_pending: true } })).toBe(false);

  const waiting = { ...recap, ranking_pending: true, report: null, report_pending: true };
  api.defaults.adapter = vi.fn<AxiosAdapter>()
    .mockImplementationOnce(async request => ({ config: request, status: 200, statusText: "OK", headers: {}, data: waiting }))
    .mockImplementation(async request => ({ config: request, status: 200, statusText: "OK", headers: {}, data: { ...recap, report, report_pending: false } }));
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><ResultExtras recapAvailable /></QueryClientProvider>);
  expect(await screen.findByText("산타 감사팀이 보고서를 쓰는 중이에요")).toBeInTheDocument();
  await act(() => client.refetchQueries({ queryKey: ["me", "recap"] }));
  expect(await screen.findByRole("article", { name: report.title })).toBeInTheDocument();
  expect(screen.queryByText("산타 감사팀이 보고서를 쓰는 중이에요")).toBeNull();
});
