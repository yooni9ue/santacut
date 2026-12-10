import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, within } from "@testing-library/react";
import { type AxiosAdapter } from "axios";
import { afterEach, expect, test, vi } from "vitest";
import { api } from "@/lib/api";
import { formatDeliveryDate, formatKoreanDate, scopeDetails, type AnalysisScope, type RecapDefinitions, type RecapReport, type RecapResponse, type ScoreFormula } from "@/lib/results";
import { recap } from "@/test/recap-deck";
import { LowConfidenceNote, ScopeNotice, ScoreDefinitions } from "./result-disclosure";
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

test("the report page opens with the scope notice, puts a scope line under every section heading and ends with collapsible definitions", async () => {
  renderDeck({ ...recap, report, report_pending: false, recap_pending: false, scope, definitions });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(region.firstElementChild).toHaveAccessibleName("분석 범위");
  const ruling = within(region).getByRole("region", { name: "1. 산타의 판결" });
  expect(ruling.querySelector(".flow-recap-report-scope")).toHaveTextContent("2026년 대화 기준");
  const details = region.querySelector("details.flow-definitions");
  expect(details).not.toBeNull();
  expect(details).not.toHaveAttribute("open");
  expect(details).toHaveTextContent("점수와 지표 기준");
  expect(details).toHaveTextContent("근거 부족으로 총점에서 뺀 항목: 존중 · 바꾸기 전 72.25점 → 지금 78.00점");
  expect(details).toHaveTextContent("3분 안에");
});

test("older results without scope or definitions keep the page as before", async () => {
  renderDeck({ ...recap, report, report_pending: false, recap_pending: false });
  const region = await screen.findByRole("region", { name: "팩폭 산타 카드" });
  expect(within(region).queryByRole("region", { name: "분석 범위" })).toBeNull();
  expect(region.querySelector(".flow-recap-report-scope")).toBeNull();
  expect(region.querySelector("details.flow-definitions")).toBeNull();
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
