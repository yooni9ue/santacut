"use client";

import { api, getApiErrorMessage } from "./api";

export interface RankingRow { nickname: string; rank: number; tied: boolean; score_hundredths: number; eta: string | null; eta_date: string }
export interface RankingPage { season_year: number; participant_count: number; computed_at: string | null; stage: "PREVIEW" | "FINAL"; rows: RankingRow[]; next_cursor: string | null }
export async function getRankings(cursor?: string, signal?: AbortSignal) {
  return (await api.get<RankingPage>("/rankings", { params: cursor ? { cursor } : undefined, signal })).data;
}
/** "실시간 순위 · 참가자 128명 · 12월 10일 14:03 기준" (Seoul time, #217, #231); no time before the first ranking. */
export function rankingBasis(page: Pick<RankingPage, "participant_count" | "computed_at">) {
  const participants = `실시간 순위 · 참가자 ${page.participant_count.toLocaleString("ko-KR")}명`;
  if (!page.computed_at) return participants;
  const parts = Object.fromEntries(new Intl.DateTimeFormat("ko-KR", { timeZone: "Asia/Seoul", month: "numeric", day: "numeric", hour: "2-digit", minute: "2-digit", hourCycle: "h23" })
    .formatToParts(new Date(page.computed_at)).map(part => [part.type, part.value]));
  return `${participants} · ${parts.month}월 ${parts.day}일 ${parts.hour}:${parts.minute} 기준`;
}
export const rankingError = (error: unknown) => getApiErrorMessage(error);
