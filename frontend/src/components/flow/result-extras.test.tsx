import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, render, screen, within } from "@testing-library/react";
import { AxiosError, AxiosHeaders, type AxiosAdapter } from "axios";
import { afterEach, expect, test, vi } from "vitest";
import { api } from "@/lib/api";
import { RECAP_POLL_LIMIT, RECAP_POLL_MS, RECAP_REPORT_POLL_MS, RECAP_STREAM_SAFETY_POLL_MS, recapRefetchInterval, type RecapReport, type RecapResponse } from "@/lib/results";
import { cards, recap } from "@/test/recap-deck";
import { ResultExtras } from "./result-extras";

const original = api.defaults.adapter;
afterEach(() => { api.defaults.adapter = original; });

function renderDeck(data: RecapResponse) {
  api.defaults.adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data }));
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><ResultExtras recapAvailable /></QueryClientProvider>);
}

const report: RecapReport = {
  title: "'고마워' 장인의 밤 11시 소집 판결문",
  lead: "총점 72.40점으로 선물 컷을 넘겼습니다. 밤 11시에 가장 많이 말합니다. 약속을 먼저 꺼내는 소집 담당입니다.",
  summary_points: ["총점 72.40점으로 선물 컷을 넘겼습니다.", "밤 11시에 가장 많이 말합니다.", "약속을 먼저 꺼내는 소집 담당입니다."],
  sections: [
    { key: "ruling", heading: "1. 산타의 판결", headline: "이분이 이 방의 대화량을 떠받칩니다", facts: ["말풍선 3,412개", "방 평균 2.4배"],
      paragraphs: ["이번 분석은 한 해 전체를 봅니다.", "활동의 꾸준함도 살폈습니다."], quotes: [{ text: "오늘 뭐 먹지", note: null }] },
    { key: "scenes", heading: "4. 결정적 증거", headline: null, facts: [], paragraphs: ["첫 장면은 모임을 여는 말입니다.", "두 번째 장면은 감사 인사입니다."], quotes: [
      { text: "이번 주 금요일 다 모여 ㄱㄱ", note: "3월, 모임 날짜를 정하던 중" },
      { text: "고마워 진짜 덕분에 살았다", note: "도움을 받은 뒤 바로 남긴 말" },
    ] },
  ],
};

test("a ready report is drawn as a long-form page with a summary list and per-section headline, fact chips and paragraphs", async () => {
  renderDeck({ ...recap, skin: "COAL", report, report_pending: false, recap_pending: false });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const page = within(region).getByRole("article", { name: report.title });
  expect(page).toHaveClass("flow-recap-card", "flow-recap-report", "is-coal");
  expect(region.querySelector(".flow-recap-stage")).toBeNull();
  expect(screen.queryByText("지금 카드")).toBeNull();
  expect(page.querySelector(".flow-recap-card-top")).toHaveTextContent("참가자 126,000명 중 48,213등 · 상위 38%");
  expect(within(page).getByRole("heading", { level: 2 })).toHaveTextContent(report.title);
  expect(within(within(page).getByRole("list", { name: "분석 요약" })).getAllByRole("listitem").map(item => item.textContent)).toEqual(report.summary_points);
  expect(within(page).queryByText(report.lead)).toBeNull();
  expect(page.querySelector(".flow-recap-report-score")).toHaveTextContent("72.40점굴뚝에 걸쳐서 통과선물 컷 +7.40");
  expect(within(page).getAllByRole("heading", { level: 3 }).map(heading => heading.textContent)).toEqual(["1. 산타의 판결", "4. 결정적 증거"]);
  const overview = within(page).getByRole("region", { name: "1. 산타의 판결" });
  expect(overview.querySelector(".flow-recap-report-headline")).toHaveTextContent("이분이 이 방의 대화량을 떠받칩니다");
  expect(Array.from(overview.querySelectorAll(".flow-recap-report-facts span")).map(node => node.textContent)).toEqual(["말풍선 3,412개", "방 평균 2.4배"]);
  expect(Array.from(overview.querySelectorAll("p.flow-recap-line, blockquote")).map(node => node.textContent)).toEqual(["이번 분석은 한 해 전체를 봅니다.", "활동의 꾸준함도 살폈습니다.", "오늘 뭐 먹지"]);
  const scenes = within(page).getByRole("region", { name: "4. 결정적 증거" });
  expect(scenes.querySelector(".flow-recap-report-headline")).toBeNull();
  expect(scenes.querySelector(".flow-recap-report-facts")).toBeNull();
  expect(Array.from(scenes.querySelectorAll("blockquote, figcaption, p")).map(node => node.textContent)).toEqual([
    "이번 주 금요일 다 모여 ㄱㄱ", "3월, 모임 날짜를 정하던 중", "첫 장면은 모임을 여는 말입니다.",
    "고마워 진짜 덕분에 살았다", "도움을 받은 뒤 바로 남긴 말", "두 번째 장면은 감사 인사입니다.",
  ]);
  expect(scenes.querySelectorAll(".flow-recap-bubble")).toHaveLength(2);
  expect(screen.getByRole("button", { name: "결론 카드 공유" })).toBeInTheDocument();
  expect(screen.getByRole("button", { name: "전체 8장 개별 저장" })).toBeInTheDocument();
  expect(screen.getByText("서버 공유 문구")).toBeInTheDocument();
  expect(screen.queryByText(/보고서를 쓰는 중/)).toBeNull();
});

test("an older report without summary_points, headline or facts keeps its lead paragraph and plain sections", async () => {
  const older: RecapReport = { title: "예전 보고서", lead: "예전 요약 단락입니다.", sections: [{ key: "overview", heading: "1. 조사 개요", paragraphs: ["예전 문단입니다.", "둘째 문단입니다."], quotes: [] }] };
  renderDeck({ ...recap, report: older, report_pending: false });
  const page = await screen.findByRole("article", { name: older.title });
  expect(page.querySelector(".flow-recap-report-lead")).toHaveTextContent(older.lead);
  expect(within(page).queryByRole("list", { name: "분석 요약" })).toBeNull();
  expect(page.querySelector(".flow-recap-report-headline")).toBeNull();
  expect(page.querySelector(".flow-recap-report-facts")).toBeNull();
});

test("a quote the server masked a name in carries the 이름은 가렸어요 note; an unmasked quote does not", async () => {
  const masked: RecapReport = { title: "가림 보고서", lead: "요약입니다.", sections: [{ key: "scenes", heading: "4. 결정적 증거", paragraphs: ["첫 장면.", "둘째 장면."], quotes: [
    { text: "○○ 언제 와", note: "모임 직전", masked: true },
    { text: "일정 픽스된거아님ㅍ", note: null, masked: false },
  ] }] };
  renderDeck({ ...recap, report: masked, report_pending: false });
  const page = await screen.findByRole("article", { name: masked.title });
  const figures = page.querySelectorAll(".flow-recap-report-quote");
  expect(figures).toHaveLength(2);
  expect(within(figures[0] as HTMLElement).getByText("이름은 가렸어요")).toHaveClass("flow-recap-chip-note");
  expect(within(figures[1] as HTMLElement).queryByText("이름은 가렸어요")).toBeNull();
  expect(figures[1]).toHaveTextContent("일정 픽스된거아님ㅍ");
});

test("a quote with speaker and sent_at shows a 본인 · date attribution, and the report notes once that names are swapped (#231)", async () => {
  const attributed: RecapReport = { title: "출처 보고서", lead: "요약입니다.", sections: [{ key: "scenes", heading: "4. 결정적 증거", paragraphs: ["첫 장면.", "둘째 장면."], quotes: [
    { text: "이번 주 금요일 다 모여 ㄱㄱ 늦으면 커피 쏘기로 한 거 잊지 마", note: null, speaker: "본인", sent_at: "2026-11-23 14:05" },
    { text: "고마워", note: null },
  ] }] };
  renderDeck({ ...recap, report: attributed, report_pending: false });
  const page = await screen.findByRole("article", { name: attributed.title });
  const figures = page.querySelectorAll(".flow-recap-report-quote");
  expect(figures[0].querySelector(".flow-recap-report-quote-meta")).toHaveTextContent("본인 · 2026.11.23 14:05");
  expect(figures[1].querySelector(".flow-recap-report-quote-meta")).toBeNull();
  expect(within(page).getAllByText("화자 이름은 개인정보 보호를 위해 본인·상대로 바꿔 적어요.")).toHaveLength(1);
});

test("while the report is being written the same report page shows a skeleton of its seven sections, never the carousel", async () => {
  renderDeck({ ...recap, ranking_pending: true, report: null, report_pending: true, recap_pending: false });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const page = within(region).getByRole("article", { name: "산타 분석 보고서 작성 중" });
  expect(page).toHaveClass("flow-recap-card", "flow-recap-report");
  expect(page).toHaveAttribute("aria-busy", "true");
  expect(page.querySelector(".flow-recap-card-top")).toHaveTextContent("참가자 126,000명 중 48,213등 · 상위 38%");
  expect(within(page).getByRole("status")).toHaveTextContent("산타 분석관이 보고서를 쓰는 중이에요");
  expect(within(page).getByRole("status")).toHaveClass("flow-status-pill");
  expect(within(page).getAllByRole("heading", { level: 3 }).map(heading => heading.textContent)).toEqual([
    "1. 산타의 판결", "2. 착한 짓 장부", "3. 나쁜 짓 장부", "4. 결정적 증거", "5. 항목별 채점", "6. 내년 선물 받는 법",
  ]);
  expect(page.querySelectorAll(".flow-recap-report-placeholder").length).toBeGreaterThan(0);
  expect(region.querySelector(".flow-recap-stage")).toBeNull();
  expect(screen.queryByText("지금 카드")).toBeNull();
  // The share tools wait for the whole report too, so they never sit next to the writing skeleton.
  expect(screen.queryByRole("button", { name: "결론 카드 저장" })).toBeNull();
});

test("while the cards are still being written the skeleton stays and the share tools wait", async () => {
  renderDeck({ ...recap, ranking_pending: true, cards: cards.slice(0, 3), report: null, report_pending: true, recap_pending: true });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(within(region).getByRole("article", { name: "산타 분석 보고서 작성 중" })).toBeInTheDocument();
  expect(screen.queryByRole("button", { name: "결론 카드 저장" })).toBeNull();
  expect(region.querySelector(".flow-recap-stage")).toBeNull();
});

test("a finished wait without a report still reads as a report, each card laid out as headline, fact chips and separate lines", async () => {
  renderDeck({ ...recap, report: null, report_pending: false });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const page = within(region).getByRole("article", { name: "약속 발사대" });
  expect(page).toHaveClass("flow-recap-report");
  expect(region.querySelector(".flow-recap-stage")).toBeNull();
  expect(screen.queryByText("지금 카드")).toBeNull();
  expect(screen.queryByText(/보고서를 쓰는 중/)).toBeNull();
  expect(page.querySelector(".flow-recap-report-lead")).toHaveTextContent("물음표 들고 겨우 통과한 한 해");
  expect(within(page).getAllByRole("heading", { level: 3 }).map(heading => heading.textContent)).toEqual([
    "1. 올해의 숫자", "2. 시간대", "3. 입버릇", "4. 산타 픽 장면", "5. 캐릭터", "6. 판정", "7. 결론",
  ]);
  const section = (name: string) => within(page).getByRole("region", { name });
  const parts = (name: string) => ({
    headline: section(name).querySelector(".flow-recap-report-headline")?.textContent ?? null,
    facts: Array.from(section(name).querySelectorAll(".flow-recap-report-facts span")).map(node => node.textContent),
    lines: Array.from(section(name).querySelectorAll("p.flow-recap-line")).map(node => node.textContent),
  });
  expect(parts("1. 올해의 숫자")).toEqual({
    headline: "올해 단톡방에 보낸 말풍선은… 3,412개", facts: ["방 평균의 2.4배 · 5명 중 1위", "최장 23일 연속 단톡 출근"], lines: ["조용할 틈을 안 주는 타입"],
  });
  expect(parts("2. 시간대")).toEqual({
    headline: "올해 가장 자주 출몰한 시간은… 밤 11시", facts: ["새벽 비율 31%"], lines: ["자기 전 수다가 하루 중 최고치", "내일의 나한테 졸음 떠넘김"],
  });
  const scenes = section("4. 산타 픽 장면");
  expect(parts("4. 산타 픽 장면").facts).toEqual(["'ㄱ?' 19번", "'고마워' 0번"]);
  expect(Array.from(scenes.querySelectorAll("blockquote, figcaption, p.flow-recap-line")).map(node => node.textContent)).toEqual([
    "○○이는 언제 가능?", "내 최다 입버릇", "약속발사상: 판은 늘 여기서 열렸다. 거절은 받아 본 적 없다.", "감사품절상: 고맙다는 말이 품절됐다.",
  ]);
  expect(parts("5. 캐릭터")).toEqual({ headline: "약속 발사대", facts: ["호들갑 원탑", "최고 17연타", "평균 11자"], lines: ["설명은 길게 하고 답장은 짧게 닫는 사람."] });
  expect(parts("6. 판정")).toEqual({ headline: "굴뚝에 걸쳐서 통과", facts: ["착한 아이", "72.40점", "컷 +7.40"], lines: [] });
  expect(parts("7. 결론")).toEqual({
    headline: "약속은 네가 쏘고 선물은 산타가.", facts: ["말풍선 3,412개", "단톡 지분 41%", "최장 연속 23일", "올해 ㅋㅎ 4,210개"],
    lines: ["내년에도 'ㄱ?' 보이면 산타가 먼저 알아본다.", "우리 방에서 나보다 착한 애 나와"],
  });
  expect(screen.getByRole("button", { name: "결론 카드 공유" })).toBeInTheDocument();
  expect(screen.getByRole("button", { name: "전체 8장 개별 저장" })).toBeInTheDocument();
});

test("a fallback report never prints null for a pick card without a line: it keeps only the award label (#232)", async () => {
  const lineless = cards.map(card => card.kind === "REASON" || card.kind === "CUT" ? { ...card, line: null } : card);
  renderDeck({ ...recap, cards: lineless, report: null, report_pending: false });
  const page = await screen.findByRole("article", { name: "약속 발사대" });
  const scenes = within(page).getByRole("region", { name: "4. 산타 픽 장면" });
  expect(Array.from(scenes.querySelectorAll("p.flow-recap-line")).map(node => node.textContent)).toEqual(["약속발사상", "감사품절상"]);
  expect(page.textContent).not.toMatch(/null|undefined/);
});

test("a fallback report marks an evidence quote whose name the server masked", async () => {
  const maskedCards = cards.map(card => card.kind === "REASON" ? { ...card, quote_masked: true } : card);
  renderDeck({ ...recap, cards: maskedCards, report: null, report_pending: false });
  const page = await screen.findByRole("article", { name: "약속 발사대" });
  const quote = page.querySelector(".flow-recap-report-quote");
  expect(quote).toHaveTextContent("이름은 가렸어요");
});

test("a partly written report is never drawn: the whole-report skeleton stays until the report is done", async () => {
  const lead: RecapReport = { ...report, sections: [report.sections[0], { ...report.sections[0], key: "scores", heading: "5. 항목별 채점", quotes: [] }] };
  renderDeck({ ...recap, ranking_pending: true, report: lead, report_pending: true, recap_pending: false, report_sections_pending: ["nice", "naughty", "scenes", "advice"] });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const page = within(region).getByRole("article", { name: "산타 분석 보고서 작성 중" });
  expect(within(page).getByRole("status")).toHaveTextContent("산타 분석관이 보고서를 쓰는 중이에요");
  expect(within(page).getAllByRole("heading", { level: 3 }).map(heading => heading.textContent)).toEqual([
    "1. 산타의 판결", "2. 착한 짓 장부", "3. 나쁜 짓 장부", "4. 결정적 증거", "5. 항목별 채점", "6. 내년 선물 받는 법",
  ]);
  expect(screen.queryByRole("article", { name: report.title })).toBeNull();
  expect(screen.queryByText(report.sections[0].headline!)).toBeNull();
});

test("sections that never land are left out once the report is settled", async () => {
  renderDeck({ ...recap, report, report_pending: false, recap_pending: false, report_sections_pending: [] });
  const page = await screen.findByRole("article", { name: report.title });
  expect(within(page).getAllByRole("heading", { level: 3 }).map(heading => heading.textContent)).toEqual(["1. 산타의 판결", "4. 결정적 증거"]);
  expect(page.querySelector(".flow-recap-report-placeholder")).toBeNull();
});

test("a failed rank refresh stops polling and shows the error next to the last page", async () => {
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

test("polling keeps going while the cards or the report are pending and the report replaces the skeleton when it lands", async () => {
  const base = { status: "success" as const, dataUpdateCount: 1 };
  expect(recapRefetchInterval({ ...base, data: { ...recap, report_pending: true } })).toBe(RECAP_REPORT_POLL_MS);
  expect(recapRefetchInterval({ ...base, data: { ...recap, recap_pending: true } })).toBe(RECAP_POLL_MS);
  expect(recapRefetchInterval({ ...base, data: { ...recap, report } })).toBe(false);
  expect(recapRefetchInterval({ ...base, dataUpdateCount: RECAP_POLL_LIMIT, data: { ...recap, report_pending: true } })).toBe(false);

  const waiting = { ...recap, ranking_pending: true, report: null, report_pending: true };
  api.defaults.adapter = vi.fn<AxiosAdapter>()
    .mockImplementationOnce(async request => ({ config: request, status: 200, statusText: "OK", headers: {}, data: waiting }))
    .mockImplementation(async request => ({ config: request, status: 200, statusText: "OK", headers: {}, data: { ...recap, report, report_pending: false } }));
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><ResultExtras recapAvailable /></QueryClientProvider>);
  expect(await screen.findByText("산타 분석관이 보고서를 쓰는 중이에요")).toBeInTheDocument();
  await act(() => client.refetchQueries({ queryKey: ["me", "recap"] }));
  expect(await screen.findByRole("article", { name: report.title })).toBeInTheDocument();
  expect(screen.queryByText("산타 분석관이 보고서를 쓰는 중이에요")).toBeNull();
});

test("while the recap stream is live the page only polls slowly, and only the pushed finished report replaces the skeleton", async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true });
  try {
    const waiting = { ...recap, ranking_pending: true, recap_pending: true, report: null, report_pending: true };
    const adapter = vi.fn<AxiosAdapter>(async request => ({ config: request, status: 200, statusText: "OK", headers: {}, data: waiting }));
    api.defaults.adapter = adapter;
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(<QueryClientProvider client={client}><ResultExtras recapAvailable streaming /></QueryClientProvider>);
    expect(await screen.findByText("산타 분석관이 보고서를 쓰는 중이에요")).toBeInTheDocument();
    await act(() => vi.advanceTimersByTimeAsync(RECAP_STREAM_SAFETY_POLL_MS - 500));
    expect(adapter).toHaveBeenCalledTimes(1);
    act(() => { client.setQueryData(["me", "recap"], { ...waiting, recap_pending: false, report, report_sections_pending: ["nice"] }); });
    expect(screen.getByRole("article", { name: "산타 분석 보고서 작성 중" })).toBeInTheDocument();
    expect(screen.queryByRole("article", { name: report.title })).toBeNull();
    act(() => { client.setQueryData(["me", "recap"], { ...waiting, recap_pending: false, report, report_pending: false, report_sections_pending: [] }); });
    expect(await screen.findByRole("article", { name: report.title })).toBeInTheDocument();
    expect(screen.queryByText("산타 분석관이 보고서를 쓰는 중이에요")).toBeNull();
  } finally { vi.useRealTimers(); }
});
