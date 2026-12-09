"use client";

import { isAxiosError } from "axios";
import { api, getApiErrorMessage } from "./api";

export interface AnalysisResult {
  score_hundredths: number;
  verdict: string;
  comment: string;
  archetype?: { code: string; name: string } | null;
  rank: number | null;
  tied: boolean;
  eta: string | null;
  delivery_sequence: number | null;
  computed_at: string | null;
  ranking_pending: boolean;
  stage?: "PREVIEW" | "FINAL";
  dimension_scores?: Array<{ key: string; label: string; score: number }>;
  weakest_dimension?: { key: string; label: string; score: number } | null;
  top_percent?: number | null;
  recap_available?: boolean;
  low_confidence_dimensions?: string[];
}

export async function getMyResult(signal?: AbortSignal) {
  try { return (await api.get<AnalysisResult>("/me/result", { signal })).data; }
  catch (error) {
    if (isAxiosError(error) && error.response?.status === 404) return null;
    throw error;
  }
}
export interface ShareResponse { token: string; url: string; imageUrl: string }
export interface RecapBand { code: string; label: string; range: string; current: boolean }
export type RecapEvidenceKind = "REASON" | "CUT" | "KEEP";
export interface RecapChart { type: string; values: number[]; highlight: number }
export interface RecapHighlight { label: string; value: string }
// rank_label is on every card since 2026-12-02 ("곧 나올 등수" while ranking is pending); older decks may omit it.
export type RecapCard = ({ index: number; score_text: string; width: number; height: number; rank: number | null; rank_label?: string | null; top_percent?: number | null } & (
  | { kind: "NUMBERS"; total?: number | null; teaser: string; message_count: number; big_value: string; comparison: string | null; longest_streak_days: number | null; streak_line: string | null; santa_aside: string; details?: string[]; room_member_count?: number | null; room_rank?: number | null; room_share_percent?: number | null }
  | { kind: "STAT"; total?: number | null; stat: string; metric_key: string; teaser: string; big_value: string; caption: string; comparison: string | null; secondary_line: string | null; secondary_metric_key?: string | null; santa_aside: string; chart: RecapChart | null; reveal: string; details?: string[]; ranking?: string[] }
  | { kind: "VERDICT"; verdict: string; passed: boolean; score: number; cut: number; cut_distance: string; cut_distance_value: number; grade: string; grade_code: string; verdict_line: string; delivery_eta: string | null; delivery_label?: string | null; stamp?: string; teaser?: string; bands?: RecapBand[]; band_position?: number; delivery_note?: string | null }
  | { kind: "CUTLINE"; total: number | null; grade: string; grade_code: string; band_detail: string; band_position: number; bands: RecapBand[] }
  | { kind: RecapEvidenceKind; ordinal: number; quote: string | null; chip_text: string; label: string; line: string; dim_tag: string | null; chip_note?: string | null; kicker?: string }
  | { kind: "PERSONA"; kicker: string; title: string; persona_line: string | null; traits: string[]; archetype_code: string; archetype_name: string; type_percent: number | null; hero_quote: string | null; hero_chip_text: string | null }
  | { kind: "CONCLUSION"; verdict: string; passed: boolean; grade: string; grade_code: string; band_tag: string; band_position: number; title: string; archetype_code: string; archetype_name: string; type_percent: number | null; hero_quote: string | null; hero_chip_text: string | null; final_line: string; cut_distance: string; friend_call: string; santa_memo?: string; highlights?: RecapHighlight[] }
));
export interface RecapResponse {
  assessment_id: string;
  skin: "GIFT" | "COAL";
  score: number;
  score_text: string;
  share_text: string;
  rank: number | null;
  top_percent: number | null;
  ranking_pending: boolean;
  /** Card text is still being written (2026-12-08). ranking_pending stays true meanwhile. */
  recap_pending?: boolean;
  /** The long-form report is still being written (2026-12-08). ranking_pending stays true meanwhile. */
  report_pending?: boolean;
  /** Long-form report; null until its lead part (ruling, scores, title) lands, when it failed checks, or for older results. */
  report?: RecapReport | null;
  /** Report section keys still being written (2026-12-09), in report order; empty once the report is done. Older servers omit it. */
  report_sections_pending?: string[];
  cards: RecapCard[];
}
export interface RecapReportQuote { text: string; note: string | null }
/** Section keys (prompt v6, 2026-12-09): ruling, nice, naughty, scenes, scores, advice; reports saved up to v5 keep overview, habits, role, scenes, scores, verdict, advice. In `scenes`, quotes[i] belongs with paragraphs[i]. */
/** headline and facts arrived with report prompt v4 (2026-12-08); older reports omit them or send null and []. */
export interface RecapReportSection { key: string; heading: string; headline?: string | null; facts?: string[]; paragraphs: string[]; quotes: RecapReportQuote[] }
/** summary_points (v4, usually three lines) replaces lead on screen when present; lead stays for older reports. */
export interface RecapReport { title: string; lead: string; summary_points?: string[]; sections: RecapReportSection[] }
// CUTLINE stays for decks saved before 2026-12-02; the v2 deck no longer sends it.
const recapKinds = new Set<string>(["NUMBERS", "STAT", "VERDICT", "CUTLINE", "REASON", "CUT", "KEEP", "PERSONA", "CONCLUSION"]);
/** The recap as this build can draw it, from GET /v1/me/recap or a recap stream event. */
function drawableRecap(recap: RecapResponse): RecapResponse | null {
  // Skip card kinds this build does not know so a newer server deck still renders.
  const cards = (recap.cards ?? []).filter(card => recapKinds.has(card.kind));
  // A deck with nothing this build can draw is treated like no recap at all.
  // A report without sections cannot be drawn, so the screen falls back to the cards.
  const report = recap.report && Array.isArray(recap.report.sections) ? recap.report : null;
  return cards.length > 0 ? { ...recap, cards, report } : null;
}
export async function getMyRecap(signal?: AbortSignal) {
  try {
    return drawableRecap((await api.get<RecapResponse>("/me/recap", { signal })).data);
  } catch (error) {
    if (isAxiosError(error) && error.response?.status === 404) return null;
    throw error;
  }
}
export const RECAP_POLL_MS = 3_000;
/** While report sections are still being written, poll faster so each finished section shows up soon after it lands. */
export const RECAP_REPORT_POLL_MS = 1_500;
/** While the recap SSE stream is open, a slow safety poll still runs so the page never freezes if the stream goes quiet (time-based pending ends, ranking). */
export const RECAP_STREAM_SAFETY_POLL_MS = 5_000;
/** Polls while the rank, the card text or the report is pending; stops after 80 polls (about two minutes at the report pace). */
export const RECAP_POLL_LIMIT = 80;
export function recapRefetchInterval(state: { status: "pending" | "error" | "success"; data?: RecapResponse | null; dataUpdateCount: number }) {
  if (state.status === "error" || state.dataUpdateCount >= RECAP_POLL_LIMIT) return false;
  const data = state.data;
  if (data?.report_pending) return RECAP_REPORT_POLL_MS;
  return data?.ranking_pending || data?.recap_pending ? RECAP_POLL_MS : false;
}
/** Report section keys still being written and not yet in the report; empty when nothing is pending. */
export function pendingReportSections(recap: Pick<RecapResponse, "report" | "report_pending" | "report_sections_pending">) {
  if (!recap.report_pending) return [];
  const written = new Set((recap.report?.sections ?? []).map(section => section.key));
  return (recap.report_sections_pending ?? []).filter(key => !written.has(key));
}
/** The deck text and the report are final: written, or definitively absent (no recap at all counts as final). */
export const isRecapSettled = (recap: RecapResponse | null) => !recap || (!recap.recap_pending && !recap.report_pending);
/**
 * The result page can open: the report is visible (its lead part landed) or will not come.
 * It does not wait for the card text (recap_pending): the result page shows the early cards and the rest arrive there.
 */
export const isRecapShowable = (recap: RecapResponse | null) => !recap || recap.report != null || !recap.report_pending;
/**
 * Recap stream (SSE, GET /v1/me/recap/events): the server sends the current recap at once and again whenever the card text or a report part lands.
 * Closes itself once the recap is settled (the browser would otherwise reconnect after the server closes). onDisconnect runs once if the stream
 * cannot open, drops, or sends a broken event, so the caller can fall back to polling.
 */
export function watchRecap(onRecap: (recap: RecapResponse | null) => void, onDisconnect: () => void) {
  let source: EventSource;
  try { source = new EventSource("/v1/me/recap/events", { withCredentials: true }); }
  catch { onDisconnect(); return () => {}; }
  let closed = false;
  function stop() { if (!closed) { closed = true; source.close(); } }
  function disconnect() { if (!closed) { stop(); onDisconnect(); } }
  source.addEventListener("recap", event => {
    if (closed) return;
    let recap: RecapResponse | null;
    try { recap = drawableRecap(JSON.parse((event as MessageEvent).data)); } catch { disconnect(); return; }
    if (isRecapSettled(recap)) stop();
    onRecap(recap);
  });
  source.addEventListener("error", disconnect);
  return stop;
}
export const RECAP_WAIT_POLL_MS = 2_500;
/** The server gives the report up to 100s; past this the result page's own skeleton and polling take over. */
export const RECAP_WAIT_CAP_MS = 110_000;
/**
 * Waits until the recap can be shown (isRecapShowable) or RECAP_WAIT_CAP_MS passes. Listens to the recap stream first; if it cannot open or drops,
 * polls right away and then every RECAP_WAIT_POLL_MS. Fetch errors keep waiting. onDone gets that recap, or the last good one (undefined if none) at the cap.
 * Returns a cleanup that stops listening and polling.
 */
export function waitForSettledRecap(onDone: (recap: RecapResponse | null | undefined) => void) {
  const controller = new AbortController();
  let timer: ReturnType<typeof setTimeout> | undefined;
  let last: RecapResponse | null | undefined;
  let stopStream = () => {};
  const stop = () => { clearTimeout(timer); clearTimeout(cap); stopStream(); controller.abort(); };
  const finish = () => { if (controller.signal.aborted) return; stop(); onDone(last); };
  const cap = setTimeout(finish, RECAP_WAIT_CAP_MS);
  async function check() {
    try {
      last = await getMyRecap(controller.signal);
      if (controller.signal.aborted) return;
      if (isRecapShowable(last)) { finish(); return; }
    } catch {
      if (controller.signal.aborted) return;
    }
    timer = setTimeout(check, RECAP_WAIT_POLL_MS);
  }
  stopStream = watchRecap(recap => { last = recap; if (isRecapShowable(recap)) finish(); }, () => { if (!controller.signal.aborted) void check(); });
  return stop;
}
export async function createShare() {
  const share = (await api.post<ShareResponse>("/shares", { include_quote: false })).data;
  const path = `/s/${encodeURIComponent(share.token)}`;
  return { ...share, url: new URL(path, window.location.origin).href, imageUrl: new URL(`${path}/image.png`, window.location.origin).href };
}

export function resultError(error: unknown) { return getApiErrorMessage(error); }
export const formatScore = (value: number) => (value / 100).toFixed(2);
export const formatKoreanDate = (value: string | null) => value ? new Date(value).toLocaleString("ko-KR", { timeZone: "Asia/Seoul", month: "long", day: "numeric", hour: "numeric", minute: "2-digit" }) : "계산 중";
