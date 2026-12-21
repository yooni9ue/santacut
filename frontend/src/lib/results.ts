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
  /** How the total was computed (2026-12-10); older servers omit it. */
  score_formula?: ScoreFormula | null;
}
/** Scored total and the formula behind it. EXCLUDE_LOW_CONFIDENCE drops no-evidence dimensions and keeps the old total in total_before_hundredths. */
export interface ScoreFormula { version: "ALL_DIMENSIONS" | "EXCLUDE_LOW_CONFIDENCE"; total_hundredths: number; total_before_hundredths: number | null; excluded_dimensions: string[] }
/** Which part of the uploaded file was analysed (2026-12-10). Dates are Seoul dates (YYYY-MM-DD). Older results and event submissions have none. */
export interface AnalysisScope {
  file_message_count: number; file_first_date: string | null; file_last_date: string | null; period_start: string; period_end: string;
  analyzed_message_count: number; analyzed_self_count: number; sampled: boolean; sampled_message_count: number; sampled_self_count: number;
  /** Messages per speaker in the analysed period (#217): "본인" first, then "상대" or "상대1", "상대2"…; counts sum to analyzed_message_count. Older results omit it or send null. */
  speaker_counts?: Array<{ speaker: string; count: number }> | null;
  /** First and last message in the analysed period (#226), Seoul time "YYYY-MM-DD HH:mm". Older results omit them or send null. */
  first_message_at?: string | null;
  /** Speaker label (본인, 상대1, …) of the first message, as in speaker_counts (#260); older results omit it. */
  first_message_speaker?: string | null;
  last_message_at?: string | null;
}
/**
 * One of the user's tracked phrases (#226): count over every own bubble in the period and first use ("MM-dd HH:mm", null for older results).
 * first_text (#232) is the bubble sent then, names masked and cut like card quotes; null or absent when unknown.
 */
export interface PhraseFact { phrase: string; count: number; first_at: string | null; first_text?: string | null }
/** Server-measured generation time (#217): scored_ms until the score, report_ms (null while writing or after the wait cap) until cards and report were written. */
/** report_ms: accepted → long-form report finished; null while the report is writing or when its wait timed out. */
export interface RecapTiming { scored_ms: number; report_ms: number | null }
export interface RecapDefinition { key: string; title: string; text: string }
/** "점수와 지표 기준" (2026-12-10): server-written definitions plus the score formula. */
export interface RecapDefinitions { items: RecapDefinition[]; score_formula: ScoreFormula }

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
/** Which side of the ledger an evidence card is on (recap deck design 2026-12-15): REASON and KEEP are good deeds, CUT a naughty one. */
export type RecapSide = "NICE" | "NAUGHTY";
/** Summary-card slot copied from the deck's first NICE or NAUGHTY card (best_nice, worst_naughty). */
export interface RecapSlot { label: string; quote: string | null; chip_text: string | null }
export interface RecapChart { type: string; values: number[]; highlight: number }
export interface RecapHighlight { label: string; value: string }
// rank_label is on every card since 2026-12-02 ("곧 나올 등수" while ranking is pending); older decks may omit it.
// gift_eligible on VERDICT and CONCLUSION and delivery_label on CONCLUSION arrived 2026-12-15; older decks omit them and the screen falls back.
// top_nice / top_naughty (up to 3 each, same shape as best_nice) arrived later on 2026-12-15; decks without them use the deck's deed cards.
// phrase_facts on a STAT/NUMBERS card is not sent by the server: drawableRecap copies the recap's phrase_facts onto the catchphrase card (#260) so its TOP 5 shows each first use.
// Since 2026-12-15 new decks carry no STAT card: the NUMBERS card holds the catchphrase TOP 5 (ranking) and the peak hour (peak_line, chart). Older decks still send STAT cards.
export type RecapCard = ({ index: number; score_text: string; width: number; height: number; rank: number | null; rank_label?: string | null; top_percent?: number | null } & (
  | { kind: "NUMBERS"; total?: number | null; teaser: string; message_count: number; big_value: string; comparison: string | null; longest_streak_days: number | null; streak_line: string | null; santa_aside: string; details?: string[]; room_member_count?: number | null; room_rank?: number | null; room_share_percent?: number | null; ranking?: string[]; peak_line?: string | null; chart?: RecapChart | null; phrase_facts?: PhraseFact[] }
  | { kind: "STAT"; total?: number | null; stat: string; metric_key: string; teaser: string; big_value: string; caption: string; comparison: string | null; secondary_line: string | null; secondary_metric_key?: string | null; santa_aside: string; chart: RecapChart | null; reveal: string; details?: string[]; ranking?: string[]; phrase_facts?: PhraseFact[] }
  | { kind: "VERDICT"; verdict: string; passed: boolean; score: number; cut: number; cut_distance: string; cut_distance_value: number; grade: string; grade_code: string; verdict_line: string; delivery_eta: string | null; delivery_label?: string | null; stamp?: string; teaser?: string; bands?: RecapBand[]; band_position?: number; delivery_note?: string | null; gift_eligible?: boolean | null }
  | { kind: "CUTLINE"; total: number | null; grade: string; grade_code: string; band_detail: string; band_position: number; bands: RecapBand[] }
  | { kind: RecapEvidenceKind; ordinal: number; quote: string | null; quote_masked?: boolean; chip_text: string; label: string; line: string | null; dim_tag: string | null; chip_note?: string | null; kicker?: string; side?: RecapSide | null; sent_at?: string | null }
  | { kind: "PERSONA"; kicker: string; title: string; persona_line: string | null; traits: string[]; archetype_code: string; archetype_name: string; type_percent: number | null; hero_quote: string | null; hero_chip_text: string | null; rarity_line?: string | null }
  | { kind: "CONCLUSION"; verdict: string; passed: boolean; grade: string; grade_code: string; band_tag: string; band_position: number; title: string; archetype_code: string; archetype_name: string; type_percent: number | null; hero_quote: string | null; hero_chip_text: string | null; final_line: string; cut_distance: string; friend_call: string; santa_memo?: string | null; highlights?: RecapHighlight[]; best_nice?: RecapSlot | null; worst_naughty?: RecapSlot | null; top_nice?: RecapSlot[] | null; top_naughty?: RecapSlot[] | null; gift_eligible?: boolean | null; delivery_label?: string | null }
));
/** Roasting tone of the v3 judgment deck: the server sends both, the screen draws the chosen one (default spicy). */
export type RecapTone = "mild" | "spicy";
/** Text the server writes in both tones (`<field>_mild` / `<field>_spicy`); a plain `<field>` is the fallback. */
type Toned<K extends string> = { [P in K | `${K}_mild` | `${K}_spicy`]?: string | null };
export interface JudgmentQuoteLine { speaker?: string | null; text?: string | null; sent_at?: string | null }
/**
 * Judgment deck v3 (docs/design/recap-judgment-deck.md, 2026-12-15). Every number is counted by the server; the screen only hides missing
 * parts and never composes numbers. Fields are optional on purpose so a half-filled card still draws.
 */
type JudgmentBase = { index?: number; score_text?: string | null; width?: number; height?: number; rank?: number | null; rank_label?: string | null; top_percent?: number | null };
export type JudgmentCard = JudgmentBase & (
  | ({ kind: "JUDGMENT"; gift_eligible?: boolean | null; verdict_word?: string | null; score?: number | null; cut?: number | null; cut_distance?: string | number | null; cut_distance_text?: string | null; type_title?: string | null } & Toned<"type_line">)
  /** reason (2026-12-18): why this deed raised or cut a score, always sent by newer servers; links shared before it have none and hide the row. */
  | ({ kind: "NICE_TOP" | "NAUGHTY_TOP"; label?: string | null; quote?: string | null; sent_at?: string | null; speaker?: string | null; chip_text?: string | null; reason?: string | null } & Toned<"line">)
  /** SCORE_BREAKDOWN left the deck on 2026-12-18 (owner: "점수 계산서 빼"); only links shared before it still carry one. */
  | { kind: "SCORE_BREAKDOWN"; items?: Array<{ name: string; score: number; weight: number; contribution: number }> | null; excluded?: Array<{ name: string; reason: string }> | null; total?: number | null; weight_sum?: number | null; cut?: number | null; cut_distance?: string | number | null; formula?: string | null }
  | { kind: "ROOM_TITLES"; titles?: Array<{ title: string; rank: number; of: number; value_text?: string | null }> | null; headline?: string | null }
  | ({ kind: "SCENE_OF_YEAR"; date?: string | null; message_count?: number | null; lines?: JudgmentQuoteLine[] | null } & Toned<"line">)
  | { kind: "ACTIVITY"; big_value?: string | null; big_label?: string | null; months?: Array<{ month: number; count: number }> | null; hours?: Array<{ hour: number; count: number }> | null }
  | ({ kind: "RELATION"; partner?: string | null; exchange_count?: number | null; median_reply_minutes?: number | null } & Toned<"line">)
  | ({ kind: "GIFT_SENTENCE"; gift_eligible?: boolean | null; gift_name?: string | null; delivery_label?: string | null } & Toned<"sentence_line">)
  | { kind: "SHARE_SUMMARY"; verdict_word?: string | null; type_title?: string | null; headline_title?: string | null; score_text?: string | null; nice_label?: string | null; naughty_label?: string | null; delivery_label?: string | null }
  | { kind: "GROUP_TABLE"; rows?: Array<{ speaker: string; verdict_word?: string | null; score_text?: string | null; type_title?: string | null; is_self?: boolean | null }> | null; basis?: string | null }
);
export type JudgmentKind = JudgmentCard["kind"];
export const JUDGMENT_KINDS: readonly JudgmentKind[] = ["JUDGMENT", "NICE_TOP", "NAUGHTY_TOP", "SCORE_BREAKDOWN", "ROOM_TITLES", "SCENE_OF_YEAR", "ACTIVITY", "RELATION", "GIFT_SENTENCE", "SHARE_SUMMARY", "GROUP_TABLE"];
export const isJudgmentCard = (card: RecapCard | JudgmentCard): card is JudgmentCard => (JUDGMENT_KINDS as readonly string[]).includes(card.kind);
/** A v3 judgment deck: deck_version 3 or later. Older decks (no version, 1, 2) keep the previous renderer. */
export const isJudgmentDeck = (recap: Pick<RecapResponse, "deck_version">) => typeof recap.deck_version === "number" && recap.deck_version >= 3;
export interface RecapResponse {
  assessment_id: string;
  /** Deck layout version: 3 is the judgment deck (2026-12-15); older decks omit it or send 1 or 2. */
  deck_version?: number | null;
  skin: "GIFT" | "COAL";
  score: number;
  score_text: string;
  /** Explicit gift verdict and delivery order from newer recap APIs. */
  gift_eligible?: boolean;
  delivery_sequence?: number | null;
  share_text: string;
  rank: number | null;
  top_percent: number | null;
  ranking_pending: boolean;
  /** Card text is still being written (2026-12-08). ranking_pending stays true meanwhile. */
  recap_pending?: boolean;
  /** The long-form report is still being written (2026-12-08). ranking_pending stays true meanwhile. */
  report_pending?: boolean;
  /** Long-form report; null since the server turned it off (RECAP_REPORT_ENABLED=false, 2026-12-14). Older results may still carry one; the result page ignores it. */
  report?: RecapReport | null;
  /** Report section keys still being written (2026-12-09), in report order; empty once the report is done. Older servers omit it. */
  report_sections_pending?: string[];
  /** Analysed part of the uploaded file (2026-12-10); absent for older results. */
  scope?: AnalysisScope | null;
  /** Score and metric definitions (2026-12-10); absent on older servers. */
  definitions?: RecapDefinitions | null;
  /** Generation time (2026-12-10, #217); null or absent for older results. */
  timing?: RecapTiming | null;
  /** The user's phrase record (#226), most used first, up to 10. The result page no longer shows it (owner report 2026-12-15). */
  phrase_facts?: PhraseFact[];
  cards: RecapCard[];
  /** Cards of a v3 judgment deck, in contract order; filled from `cards` by drawableRecap. Empty for older decks. */
  judgment_cards?: JudgmentCard[];
}
/** masked (2026-12-10): the server hid a name in text as ○○; older servers omit it. */
/** speaker is "본인" (names are masked); sent_at is Seoul "YYYY-MM-DD HH:mm". Older servers omit both. */
export interface RecapReportQuote { text: string; note: string | null; masked?: boolean; speaker?: string | null; sent_at?: string | null }
/** Section keys (prompt v6, 2026-12-09): ruling, nice, naughty, scenes, scores, advice; reports saved up to v5 keep overview, habits, role, scenes, scores, verdict, advice. In `scenes`, quotes[i] belongs with paragraphs[i]. */
/** headline and facts arrived with report prompt v4 (2026-12-08); older reports omit them or send null and []. */
export interface RecapReportSection { key: string; heading: string; headline?: string | null; facts?: string[]; paragraphs: string[]; quotes: RecapReportQuote[] }
/** summary_points (v4, usually three lines) replaces lead on screen when present; lead stays for older reports. */
export interface RecapReport { title: string; lead: string; summary_points?: string[]; sections: RecapReportSection[] }
// CUTLINE stays for decks saved before 2026-12-02; the v2 deck no longer sends it.
const recapKinds = new Set<string>(["NUMBERS", "STAT", "VERDICT", "CUTLINE", "REASON", "CUT", "KEEP", "PERSONA", "CONCLUSION"]);
/**
 * Decks saved before best_nice/worst_naughty (absent, not null) get them the way the server builds them: copied from the deck's first
 * NICE and NAUGHTY cards. A null from the server means Santa found none and stays null. top_nice / top_naughty fall back to the deck's
 * first three NICE and NAUGHTY cards.
 */
function withSummarySlots(cards: RecapCard[]): RecapCard[] {
  const slotsOf = (side: RecapSide): RecapSlot[] => cards
    .filter((item): item is Extract<RecapCard, { kind: RecapEvidenceKind }> => (item.kind === "REASON" || item.kind === "CUT" || item.kind === "KEEP") && evidenceSide(item) === side)
    .map(card => ({ label: card.label, quote: card.quote, chip_text: card.chip_text || null }));
  return cards.map(card => {
    if (card.kind !== "CONCLUSION") return card;
    const nice = slotsOf("NICE");
    const naughty = slotsOf("NAUGHTY");
    const best_nice = card.best_nice !== undefined ? card.best_nice : nice[0] ?? null;
    const worst_naughty = card.worst_naughty !== undefined ? card.worst_naughty : naughty[0] ?? null;
    // TOP 3 lists: the server's when sent, else the deck's deed cards in order, else the one summary slot.
    const top = (sent: RecapSlot[] | null | undefined, deck: RecapSlot[], slot: RecapSlot | null) =>
      Array.isArray(sent) ? sent.slice(0, 3) : deck.length > 0 ? deck.slice(0, 3) : slot ? [slot] : [];
    return { ...card, best_nice, worst_naughty, top_nice: top(card.top_nice, nice, best_nice), top_naughty: top(card.top_naughty, naughty, worst_naughty) };
  });
}
/** The recap as this build can draw it, from GET /v1/me/recap or a recap stream event. */
function drawableRecap(recap: RecapResponse): RecapResponse | null {
  if (isJudgmentDeck(recap)) {
    // v3: keep only the judgment kinds this build knows, in the server's order. `cards` stays empty so no old renderer path picks them up.
    // The score breakdown card left the deck (2026-12-18); a server still sending it during a deploy does not bring it back.
    const judgment = ((recap.cards ?? []) as Array<RecapCard | JudgmentCard>).filter(isJudgmentCard).filter(card => card.kind !== "SCORE_BREAKDOWN");
    // While the writer is still going the deck is not drawn at all (only a writing slot), so a pending v3 recap is kept even with no cards.
    return judgment.length > 0 || recap.recap_pending ? { ...recap, cards: [], judgment_cards: judgment, report: null } : null;
  }
  // Skip card kinds this build does not know so a newer server deck still renders.
  const facts = recap.phrase_facts ?? [];
  const cards = withSummarySlots((recap.cards ?? []).filter(card => recapKinds.has(card.kind)))
    .map(card => (card.kind === "STAT" || card.kind === "NUMBERS") && card.ranking?.length && facts.length ? { ...card, phrase_facts: facts } : card);
  // A deck with nothing this build can draw is treated like no recap at all.
  // A report without sections cannot be drawn, so the screen falls back to the cards.
  const report = recap.report && Array.isArray(recap.report.sections) ? recap.report : null;
  return cards.length > 0 ? { ...recap, cards, judgment_cards: [], report } : null;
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
/** While the report is still being written, poll faster so the finished report shows up soon after it lands. */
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
/**
 * The loading screen holds the visitor until Santa has written the deck (owner request 2026-12-18), then goes to the result page.
 * It also stops waiting on a recap error or once the recap poll cap is spent (RECAP_POLL_LIMIT updates: about four minutes at
 * RECAP_POLL_MS, longer while the stream's RECAP_STREAM_SAFETY_POLL_MS applies), so a stuck writer never traps the visitor;
 * the result page then shows its writing slot for the rest.
 */
export function isRecapWaitOver(state: { status: "pending" | "error" | "success"; data?: RecapResponse | null; dataUpdateCount: number }) {
  if (state.status === "error") return true;
  if (state.status !== "success") return false;
  return !state.data?.recap_pending || state.dataUpdateCount >= RECAP_POLL_LIMIT;
}
/**
 * The deck text and the report are final: written, or definitively absent (no recap at all counts as final).
 * The recap stream closes on this. The report is off by default since 2026-12-14, so report_pending is normally false.
 */
export const isRecapSettled = (recap: RecapResponse | null) => !recap || (!recap.recap_pending && !recap.report_pending);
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
export async function createShare() {
  const share = (await api.post<ShareResponse>("/shares", { include_quote: false })).data;
  const path = `/s/${encodeURIComponent(share.token)}`;
  return { ...share, url: new URL(path, window.location.origin).href, imageUrl: new URL(`${path}/image.png`, window.location.origin).href };
}

export function resultError(error: unknown) { return getApiErrorMessage(error); }
export const formatScore = (value: number) => (value / 100).toFixed(2);
/** Rough time of day for the simulated delivery: 0-5 새벽, 6-11 오전, 12-17 오후, 18-20 저녁, 21-23 밤 (same bands as the server's delivery_label). */
const dayPeriod = (hour: number) => hour <= 5 ? "새벽" : hour < 12 ? "오전" : hour < 18 ? "오후" : hour < 21 ? "저녁" : "밤";
/**
 * Simulated delivery time as a Seoul date and rough time of day ("12월 26일 새벽"). Minutes are left out so the fun simulation
 * does not read like a real delivery schedule (owner report 2026-12-10).
 */
export function formatDeliveryDate(value: string) {
  const parts = new Intl.DateTimeFormat("ko-KR", { timeZone: "Asia/Seoul", month: "numeric", day: "numeric", hour: "numeric", hourCycle: "h23" }).formatToParts(new Date(value));
  const part = (type: string) => Number(parts.find(item => item.type === type)?.value ?? 0);
  return `${part("month")}월 ${part("day")}일 ${dayPeriod(part("hour") % 24)}`;
}
export const formatKoreanDate = (value: string | null) => value ? formatDeliveryDate(value) : "계산 중";
const DIMENSION_LABELS: Record<string, string> = { care_empathy: "공감", positivity_support: "응원", respectful_communication: "존중", cooperation_sharing: "협력" };
/** Korean labels of the dimensions the formula left out of the total; empty for the old formula. */
export const excludedDimensionLabels = (formula: ScoreFormula | null | undefined) =>
  formula?.version === "EXCLUDE_LOW_CONFIDENCE" ? formula.excluded_dimensions.map(key => DIMENSION_LABELS[key] ?? key) : [];
const dotted = (date: string) => date.replaceAll("-", ".");
const count = (value: number) => value.toLocaleString("ko-KR");
/** The day before a YYYY-MM-DD date, as YYYY-MM-DD. */
const dayBefore = (date: string) => new Date(Date.parse(`${date}T00:00:00Z`) - 86_400_000).toISOString().slice(0, 10);
/** Year the analysis covered ("2026"), from period_start. */
export const scopeYear = (scope: AnalysisScope) => scope.period_start.slice(0, 4);
/** One-line scope under each report heading ("2026년 대화 기준"). */
export const scopeLine = (scope: AnalysisScope) => `${scopeYear(scope)}년 대화 기준`;
/**
 * Scope notice lines: what was analysed out of the whole file, the file's date range, the dropped range before the period,
 * and a sampling note when only part of the period was scored.
 */
export function scopeDetails(scope: AnalysisScope) {
  const details = [`분석 메시지 ${count(scope.analyzed_message_count)}개(전체 ${count(scope.file_message_count)}개 중)`];
  if (scope.file_first_date && scope.file_last_date) details.push(`파일 기간 ${dotted(scope.file_first_date)}~${dotted(scope.file_last_date)}`);
  if (scope.file_first_date && scope.file_first_date < scope.period_start) details.push(`${dotted(scope.file_first_date)}~${dotted(dayBefore(scope.period_start))}은 제외`);
  // The first message can be anyone's, so the speaker label (본인, 상대1, …) rides along when the server sends it (#260).
  if (scope.first_message_at) details.push(`${scopeYear(scope)}년 첫 메시지 ${dotted(scope.first_message_at)}${scope.first_message_speaker ? ` · ${scope.first_message_speaker}` : ""}`);
  if (scope.sampled) details.push(`메시지가 많아 일부만 골라 분석(${count(scope.sampled_message_count)}개)`);
  return details;
}
/** "본인 244개 · 상대1 452개" from scope.speaker_counts, with the server's speaker labels; null when the result has none. */
export const speakerCountLine = (scope: AnalysisScope) =>
  scope.speaker_counts?.length ? scope.speaker_counts.map(item => `${item.speaker} ${count(item.count)}개`).join(" · ") : null;
const seconds = (ms: number) => `${(ms / 1000).toFixed(1)}초`;
/** "점수 6.4초": time from receiving the job to the score. The report part is gone with the report (2026-12-14). No line without timing. */
export function timingLine(timing: RecapTiming | null | undefined) {
  return timing ? `점수 ${seconds(timing.scored_ms)}` : null;
}
/** Side of an evidence card: the server's side, or for decks saved before it the kind (REASON and KEEP are NICE, CUT is NAUGHTY). */
export const evidenceSide = (card: { kind: RecapEvidenceKind; side?: RecapSide | null }): RecapSide =>
  card.side === "NICE" || card.side === "NAUGHTY" ? card.side : card.kind === "CUT" ? "NAUGHTY" : "NICE";
/** "3월 16일 13:56" from a phrase fact's first use, the server's Seoul "MM-dd HH:mm" (#260); null when missing or in any other shape. */
export function firstUseLabel(value: string | null | undefined) {
  const match = value ? /^(\d{2})-(\d{2}) (\d{2}:\d{2})$/.exec(value.trim()) : null;
  return match ? `${Number(match[1])}월 ${Number(match[2])}일 ${match[3]}` : null;
}
/** "3월 16일 13:56" from the server's Seoul "YYYY-MM-DD HH:mm"; null when missing or in any other shape, so nothing half-formed is printed. */
export function sentAtLabel(value: string | null | undefined) {
  const match = value ? /^\d{4}-(\d{2})-(\d{2})[ T](\d{2}:\d{2})/.exec(value.trim()) : null;
  return match ? `${Number(match[1])}월 ${Number(match[2])}일 ${match[3]}` : null;
}
