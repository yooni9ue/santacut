import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, within } from "@testing-library/react";
import { type AxiosAdapter } from "axios";
import { afterEach, expect, test, vi } from "vitest";
import { api } from "@/lib/api";
import { formatDeliveryDate, formatKoreanDate, phraseFactLine, scopeDetails, speakerCountLine, timingLine, type AnalysisScope, type RecapDefinitions, type RecapReport, type RecapResponse, type ScoreFormula } from "@/lib/results";
import { rankingBasis } from "@/lib/rankings";
import { recap } from "@/test/recap-deck";
import { LowConfidenceNote, PhraseRecord, ScopeNotice, ScoreDefinitions } from "./result-disclosure";
import { ResultExtras } from "./result-extras";

const original = api.defaults.adapter;
afterEach(() => { api.defaults.adapter = original; });

/** Same shape as the owner's 2019-2026 KakaoTalk file (synthetic values). */
const scope: AnalysisScope = {
  file_message_count: 10_909, file_first_date: "2019-04-01", file_last_date: "2026-12-07", period_start: "2026-01-01", period_end: "2026-12-07",
  analyzed_message_count: 880, analyzed_self_count: 412, sampled: false, sampled_message_count: 880, sampled_self_count: 412,
};
const excluded: ScoreFormula = { version: "EXCLUDE_LOW_CONFIDENCE", total_hundredths: 7800, total_before_hundredths: 7225, excluded_dimensions: ["respectful_communication"] };
const definitions: RecapDefinitions = {
  score_formula: excluded,
  items: [
    { key: "weights", title: "점수 항목과 가중치", text: "공감 30% · 응원 25% · 존중 25% · 협력 20%. 가중치는 산타컷이 정한 값이에요." },
    { key: "burst", title: "연타", text: "사이에 다른 사람 말이 끼지 않고, 앞 말풍선과 3분 안에 이어진 것만 한 묶음으로 세요." },
  ],
};
const report: RecapReport = {
  title: "판결문", lead: "", summary_points: ["요약"],
  sections: [{ key: "ruling", heading: "1. 산타의 판결", headline: "판결", facts: [], paragraphs: ["문단"], quotes: [] }],
};

function renderDeck(data: RecapResponse) {
  api.defaults.adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data }));
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><ResultExtras recapAvailable /></QueryClientProvider>);
}

test("the scope notice says only 2026 was analysed, out of how many messages, the file range and the dropped years", () => {
  render(<ScopeNotice scope={scope} />);
  const notice = screen.getByRole("region", { name: "분석 범위" });
  expect(notice).toHaveTextContent("2026년 대화만 분석했어요");
  expect(notice).toHaveTextContent("분석 메시지 880개(전체 10,909개 중) · 파일 기간 2019.04.01~2026.12.07 · 2019.04.01~2025.12.31은 제외");
  expect(notice).not.toHaveTextContent("일부만 골라");
});

test("the scope notice mentions sampling only when part of the period was scored", () => {
  expect(scopeDetails({ ...scope, sampled: true, sampled_message_count: 6000 })).toContain("메시지가 많아 일부만 골라 분석(6,000개)");
  expect(scopeDetails({ ...scope, file_first_date: "2026-02-01" }).some(line => line.endsWith("제외"))).toBe(false);
});

test("the result opens with the verdict and keeps scope details and definitions folded below the deck", async () => {
  renderDeck({ ...recap, report, report_pending: false, recap_pending: false, scope, definitions });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(region.firstElementChild).toHaveAccessibleName("산타 판정");
  expect(within(region).getByRole("heading", { name: "착한 아이" })).toBeInTheDocument();
  expect(within(region).queryByText("자세한 분석 보기")).toBeNull();
  const context = region.querySelector("details.flow-recap-context");
  expect(context).not.toHaveAttribute("open");
  expect(within(context as HTMLElement).getByRole("region", { name: "분석 범위" })).toHaveTextContent("2026년 대화만 분석했어요");
  expect(within(region).queryByRole("region", { name: "1. 산타의 판결" })).toBeNull();
  const criteria = within(context as HTMLElement).getByRole("region", { name: "점수와 지표 기준" });
  expect(criteria).toHaveTextContent("근거 부족으로 총점에서 뺀 항목: 존중 · 바꾸기 전 72.25점 → 지금 78.00점");
  expect(criteria).toHaveTextContent("3분 안에");
  expect(region.querySelectorAll("details")).toHaveLength(1);
});

test("one folded box below the deck holds scope, criteria, the delivery notice, the phrase record and timing in that order", async () => {
  renderDeck({ ...recap, recap_pending: false, scope, definitions, phrase_facts: [{ phrase: "ㄱㄱ", count: 24, first_at: "03-16 13:56" }], timing: { scored_ms: 6420, report_ms: null } });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  const context = region.querySelector<HTMLElement>("details.flow-recap-context")!;
  expect(context.querySelector("summary")).toHaveTextContent("분석 범위와 기준 확인");
  expect(context.compareDocumentPosition(region.querySelector(".flow-recap-stage")!) & Node.DOCUMENT_POSITION_PRECEDING).toBeTruthy();
  const order = [...context.querySelectorAll("section, .flow-recap-timing")].map(node => node.getAttribute("aria-label") ?? node.className);
  expect(order).toEqual(["분석 범위", "점수와 지표 기준", "배송 시뮬레이션 안내", "입버릇 기록", "flow-recap-timing"]);
  expect(within(context).getByRole("region", { name: "배송 시뮬레이션 안내" })).toHaveTextContent("실제 선물은 보내지 않아요");
  expect(context).not.toHaveTextContent("보고서");
});

test("older results without scope or definitions keep the page as before", async () => {
  renderDeck({ ...recap, recap_pending: false });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(within(region).queryByRole("region", { name: "분석 범위" })).toBeNull();
  expect(within(region).queryByRole("region", { name: "점수와 지표 기준" })).toBeNull();
});

test("the low-confidence note shows only for the new formula with an excluded dimension", () => {
  const { container, rerender } = render(<LowConfidenceNote formula={excluded} />);
  expect(container).toHaveTextContent("근거 부족으로 총점에서 뺀 항목: 존중");
  rerender(<LowConfidenceNote formula={{ ...excluded, excluded_dimensions: [] }} />);
  expect(container).toBeEmptyDOMElement();
  rerender(<LowConfidenceNote formula={{ version: "ALL_DIMENSIONS", total_hundredths: 7000, total_before_hundredths: null, excluded_dimensions: [] }} />);
  expect(container).toBeEmptyDOMElement();
});

test("definitions without items render nothing", () => {
  const { container } = render(<ScoreDefinitions definitions={{ ...definitions, items: [] }} />);
  expect(container).toBeEmptyDOMElement();
});

test("the simulated delivery time shows a Seoul date and rough time of day, never minutes", () => {
  expect(formatDeliveryDate("2026-12-25T17:31:00Z")).toBe("12월 26일 새벽");
  expect(formatDeliveryDate("2026-12-24T21:12:00Z")).toBe("12월 25일 오전");
  expect(formatDeliveryDate("2026-12-25T05:00:00Z")).toBe("12월 25일 오후");
  expect(formatDeliveryDate("2026-12-25T10:00:00Z")).toBe("12월 25일 저녁");
  expect(formatDeliveryDate("2026-12-25T14:59:00Z")).toBe("12월 25일 밤");
  expect(formatKoreanDate("2026-12-25T15:31:00Z")).not.toMatch(/\d+:\d{2}|분/);
  expect(formatKoreanDate(null)).toBe("계산 중");
});

test("the scope notice lists messages per speaker with the server labels, and hides the line for older results (#217)", () => {
  const counts = { ...scope, speaker_counts: [{ speaker: "본인", count: 412 }, { speaker: "상대1", count: 300 }, { speaker: "상대2", count: 168 }] };
  expect(speakerCountLine(counts)).toBe("본인 412개 · 상대1 300개 · 상대2 168개");
  const { rerender } = render(<ScopeNotice scope={counts} />);
  expect(screen.getByRole("region", { name: "분석 범위" })).toHaveTextContent("화자별 메시지: 본인 412개 · 상대1 300개 · 상대2 168개");
  rerender(<ScopeNotice scope={{ ...scope, speaker_counts: null }} />);
  expect(screen.getByRole("region", { name: "분석 범위" })).not.toHaveTextContent("화자별");
  expect(speakerCountLine(scope)).toBeNull();
});

test("the scope notice shows the first message of the analysed period and leaves it out for older results (#226)", () => {
  expect(scopeDetails({ ...scope, first_message_at: "2026-01-16 21:13" })).toContain("2026년 첫 메시지 2026.01.16 21:13");
  expect(scopeDetails({ ...scope, first_message_at: null }).join(" ")).not.toContain("첫 메시지");
  expect(scopeDetails(scope).join(" ")).not.toContain("첫 메시지");
});

test("the phrase record lists counts with first use and renders nothing without facts (#226)", () => {
  const facts = [{ phrase: "ㄱㄱ", count: 24, first_at: "03-16 13:56" }, { phrase: "ㅇㅋ", count: 21, first_at: null }];
  expect(phraseFactLine(facts[0])).toBe("ㄱㄱ 24번 · 첫 03.16 13:56");
  expect(phraseFactLine(facts[1])).toBe("ㅇㅋ 21번");
  const { container, rerender } = render(<PhraseRecord facts={facts} />);
  const record = screen.getByRole("region", { name: "입버릇 기록" });
  expect(within(record).getAllByRole("listitem").map(item => item.textContent)).toEqual(["ㄱㄱ 24번 · 첫 03.16 13:56", "ㅇㅋ 21번"]);
  rerender(<PhraseRecord facts={[]} />);
  expect(container).toBeEmptyDOMElement();
  rerender(<PhraseRecord facts={undefined} />);
  expect(container).toBeEmptyDOMElement();
});

test("the phrase record shows the first bubble next to its first use when the server sent it (#232)", () => {
  expect(phraseFactLine({ phrase: "ㄱㄱ", count: 24, first_at: "03-16 13:56", first_text: "4월첫재쭈 ㄱㄱㅍ" })).toBe("ㄱㄱ 24번 · 첫 03.16 13:56 '4월첫재쭈 ㄱㄱㅍ'");
  expect(phraseFactLine({ phrase: "ㄱㄱ", count: 24, first_at: "03-16 13:56", first_text: null })).toBe("ㄱㄱ 24번 · 첫 03.16 13:56");
  expect(phraseFactLine({ phrase: "ㅇㅋ", count: 21, first_at: null, first_text: "ㅇㅋ" })).toBe("ㅇㅋ 21번");
});

test("the new counting definitions show in the collapsible criteria in server order", () => {
  const items = [{ key: "message_count", title: "메시지 수", text: "말풍선 하나가 하나예요." }, { key: "phrase_count", title: "입버릇 횟수", text: "나온 자리를 모두 세요." }, { key: "question_ratio", title: "물음표 비율", text: "물음표가 든 내 말풍선 수예요." }];
  const { container } = render(<ScoreDefinitions definitions={{ ...definitions, items }} />);
  expect([...container.querySelectorAll("dt")].map(node => node.textContent)).toEqual(["메시지 수", "입버릇 횟수", "물음표 비율"]);
});

test("generation time shows only the score time in seconds with one decimal, never a report part (2026-12-14)", async () => {
  expect(timingLine({ scored_ms: 6420, report_ms: 12_345 })).toBe("점수 6.4초");
  expect(timingLine({ scored_ms: 1420, report_ms: null })).toBe("점수 1.4초");
  expect(timingLine(null)).toBeNull();
  expect(timingLine(undefined)).toBeNull();
  renderDeck({ ...recap, report, report_pending: false, recap_pending: false, scope, timing: { scored_ms: 6420, report_ms: 48_210 } });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(region.querySelector(".flow-recap-timing")).toHaveTextContent(/^생성 시간 점수 6\.4초$/);
  expect(region).not.toHaveTextContent("보고서");
  expect(region.querySelector(".flow-recap-snapshot")).toHaveTextContent("점수와 판정은 생성 시점에 고정돼요");
  expect(region.querySelector(".flow-recap-snapshot")).toHaveTextContent("선물 순서는 다른 참가자 결과에 따라 바뀔 수 있어요");
});

test("older recaps without timing show no generation time", async () => {
  renderDeck({ ...recap, recap_pending: false });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(region.querySelector(".flow-recap-timing")).toBeNull();
});

test("the ranking basis says it is live and shows the participant count and the Seoul time it was computed (#217, #231)", () => {
  expect(rankingBasis({ participant_count: 1280, computed_at: "2026-12-10T05:03:00Z" })).toBe("실시간 순위 · 참가자 1,280명 · 12월 10일 14:03 기준");
  expect(rankingBasis({ participant_count: 0, computed_at: null })).toBe("실시간 순위 · 참가자 0명");
});
