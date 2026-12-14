import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, within } from "@testing-library/react";
import { type AxiosAdapter } from "axios";
import { afterEach, expect, test, vi } from "vitest";
import { api } from "@/lib/api";
import { RECAP_POLL_LIMIT, RECAP_POLL_MS, RECAP_REPORT_POLL_MS, recapRefetchInterval, type RecapReport, type RecapResponse } from "@/lib/results";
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
  expect(within(region).getByRole("list", { name: "리캡 요약" }).querySelectorAll("li")).toHaveLength(3);
  expect(within(region).getByRole("region", { name: "리캡 핵심" })).toHaveTextContent("이번 주 금요일 다 모여 ㄱㄱ");
  fireEvent.click(within(region).getByText("전체 분석 보기"));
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
  expect(await screen.findByRole("region", { name: "리캡 핵심" })).toHaveTextContent(older.lead);
  fireEvent.click(screen.getByText("전체 분석 보기"));
  const page = await screen.findByRole("article", { name: older.title });
  expect(page.querySelector(".flow-recap-report-lead")).toHaveTextContent(older.lead);
  expect(within(page).queryByRole("list", { name: "분석 요약" })).toBeNull();
  expect(page.querySelector(".flow-recap-report-headline")).toBeNull();
  expect(page.querySelector(".flow-recap-report-facts")).toBeNull();
});

test("finished report sections remain readable while the other sections are being written", async () => {
  renderDeck({ ...recap, report: { ...report, sections: report.sections.slice(0, 1) }, report_pending: true });
  expect(await screen.findByRole("region", { name: "리캡 핵심" })).toHaveTextContent("총점 72.40점으로 선물 컷을 넘겼습니다.");
  expect(screen.getByText("나머지 분석을 작성하고 있어요.")).toBeInTheDocument();
  fireEvent.click(screen.getByText("전체 분석 보기"));
  expect(screen.getByRole("region", { name: "1. 산타의 판결" })).toHaveTextContent("이번 분석은 한 해 전체를 봅니다.");
});

test("a quote the server masked a name in carries the 이름은 가렸어요 note; an unmasked quote does not", async () => {
  const masked: RecapReport = { title: "가림 보고서", lead: "요약입니다.", sections: [{ key: "scenes", heading: "4. 결정적 증거", paragraphs: ["첫 장면.", "둘째 장면."], quotes: [
    { text: "○○ 언제 와", note: "모임 직전", masked: true },
    { text: "일정 픽스된거아님ㅍ", note: null, masked: false },
  ] }] };
  renderDeck({ ...recap, report: masked, report_pending: false });
  expect(await screen.findByRole("region", { name: "리캡 핵심" })).toHaveTextContent("이름은 가렸어요");
  fireEvent.click(screen.getByText("전체 분석 보기"));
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
  fireEvent.click(await screen.findByText("전체 분석 보기"));
  const page = await screen.findByRole("article", { name: attributed.title });
  const figures = page.querySelectorAll(".flow-recap-report-quote");
  expect(figures[0].querySelector(".flow-recap-report-quote-meta")).toHaveTextContent("본인 · 2026.11.23 14:05");
  expect(figures[1].querySelector(".flow-recap-report-quote-meta")).toBeNull();
  expect(within(page).getAllByText("화자 이름은 개인정보 보호를 위해 본인·상대로 바꿔 적어요.")).toHaveLength(1);
});

test("the short verdict shows eligibility and the actual delivery order, including ties", async () => {
  renderDeck({ ...recap, gift_eligible: true, delivery_sequence: 3, rank: 2, report: null });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(within(region).getByRole("heading", { name: "착한 아이" })).toBeInTheDocument();
  expect(within(region).getByText("선물 받을 수 있어요")).toBeInTheDocument();
  expect(within(region).getByText("3번째로 받아요")).toBeInTheDocument();
  expect(within(region).getByRole("region", { name: "리캡 핵심" })).toHaveTextContent("약속 발사대");
  expect(within(region).getByText("전체 분석 보기")).toBeInTheDocument();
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
  const verdict = (await screen.findByRole("heading", { name: "착한 아이" })).closest(".flow-recap-verdict")!;
  expect(within(verdict as HTMLElement).getByText("선물 도착 예정")).toBeInTheDocument();
  expect(within(verdict as HTMLElement).getByText("12월 25일 새벽")).toBeInTheDocument();
});

test("the result API order can fill the gap while an older recap API omits it", async () => {
  api.defaults.adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: recap }));
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><ResultExtras recapAvailable deliverySequence={7} /></QueryClientProvider>);
  expect(await screen.findByText("7번째로 받아요")).toBeInTheDocument();
});

test("pending recaps keep polling until the final verdict settles", () => {
  const base = { status: "success" as const, dataUpdateCount: 1 };
  expect(recapRefetchInterval({ ...base, data: { ...recap, recap_pending: true } })).toBe(RECAP_POLL_MS);
  expect(recapRefetchInterval({ ...base, data: { ...recap, report_pending: true } })).toBe(RECAP_REPORT_POLL_MS);
  expect(recapRefetchInterval({ ...base, data: recap })).toBe(false);
  expect(recapRefetchInterval({ ...base, dataUpdateCount: RECAP_POLL_LIMIT, data: { ...recap, recap_pending: true } })).toBe(false);
});
