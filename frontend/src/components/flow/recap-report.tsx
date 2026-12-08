"use client";

import type { RecapCard, RecapReport, RecapReportQuote, RecapReportSection } from "@/lib/results";
import { deckRankLabel, RankText } from "./recap-cards";

type Card<K extends RecapCard["kind"]> = Extract<RecapCard, { kind: K }>;

/** Section keys of the server report (prompt v6), in report order. */
export const REPORT_KEYS = ["ruling", "nice", "naughty", "scenes", "scores", "advice"];
/** Section headings the server report uses (prompt v6), by REPORT_KEYS position; the writing skeleton shows them before the text lands. */
export const REPORT_HEADINGS = ["1. 산타의 판결", "2. 착한 짓 장부", "3. 나쁜 짓 장부", "4. 결정적 증거", "5. 항목별 채점", "6. 내년 선물 받는 법"];
const headingOf = (key: string) => REPORT_HEADINGS[REPORT_KEYS.indexOf(key)];
const orderOf = (key: string) => { const index = REPORT_KEYS.indexOf(key); return index < 0 ? REPORT_KEYS.length : index; };

/** A section still being written: its heading over placeholder lines. */
function SkeletonSection({ heading }: { heading: string }) {
  return <section className="flow-recap-report-section" aria-label={heading}>
    <h4>{heading}</h4>
    <span className="flow-recap-report-placeholder" aria-hidden="true" />
    <span className="flow-recap-report-placeholder is-short" aria-hidden="true" />
  </section>;
}

function ReportQuote({ quote }: { quote: RecapReportQuote }) {
  return <figure className="flow-recap-report-quote">
    <span className="flow-recap-report-quote-label" aria-hidden="true">대화 속 장면</span>
    <blockquote className="flow-recap-bubble">{quote.text}</blockquote>
    {quote.note && <figcaption className="flow-recap-chip-note">{quote.note}</figcaption>}
  </figure>;
}

function ReportTop({ cards, pending }: { cards: RecapCard[]; pending: boolean }) {
  return <>
    <div className="flow-recap-card-top"><span>SANTA CUT <i aria-hidden="true">✦</i> 2026</span><RankText label={deckRankLabel(cards)} pending={pending} /></div>
  </>;
}

function ReportChips({ cards }: { cards: RecapCard[] }) {
  const conclusion = cards.find((card): card is Card<"CONCLUSION" | "VERDICT"> => card.kind === "CONCLUSION" || card.kind === "VERDICT");
  return conclusion ? <div className="flow-recap-chips"><span>{conclusion.grade}</span><span>{conclusion.score_text}점</span><span>컷 {conclusion.cut_distance}</span></div> : null;
}

/** Three-line analysis summary under the title; older reports without summary_points keep their lead paragraph. */
function ReportSummary({ report }: { report: RecapReport }) {
  const points = report.summary_points ?? [];
  if (points.length > 0) return <ul className="flow-recap-report-points" aria-label="분석 요약">{points.map((point, index) => <li key={index}>{point}</li>)}</ul>;
  return report.lead ? <p className="flow-recap-report-lead">{report.lead}</p> : null;
}

/** One section: heading, the one-line verdict, number chips, then short paragraphs with their quotes. */
function ReportSection({ section }: { section: RecapReportSection }) {
  const facts = section.facts ?? [];
  return <section className={`flow-recap-report-section is-${section.key.replace(/[^a-z0-9-]/gi, "")}`} aria-label={section.heading}>
    <h4>{section.heading}</h4>
    {section.headline && <p className="flow-recap-report-headline">{section.headline}</p>}
    {facts.length > 0 && <div className="flow-recap-chips flow-recap-report-facts">{facts.map((fact, index) => <span key={index}>{fact}</span>)}</div>}
    {section.key === "scenes"
      ? section.paragraphs.map((paragraph, index) => <div key={index} className="flow-recap-report-scene">
        {section.quotes[index] && <ReportQuote quote={section.quotes[index]} />}
        <p className="flow-recap-line">{paragraph}</p>
      </div>)
      : <>
        {section.paragraphs.map((paragraph, index) => <p key={index} className="flow-recap-line">{paragraph}</p>)}
        {section.quotes.map((quote, index) => <ReportQuote key={index} quote={quote} />)}
      </>}
  </section>;
}

const skinClass = (skin: string) => skin === "COAL" ? "is-coal" : "";

/**
 * Long-form report drawn on the recap card skin. Server text is printed as is.
 * In `scenes` each quote comes right before the paragraph it belongs to; other sections put their quotes after the paragraphs.
 * Sections still being written (pendingKeys) show as skeleton sections in their report place until they land.
 */
export function RecapReportView({ report, cards, skin, pending, pendingKeys = [] }: { report: RecapReport; cards: RecapCard[]; skin: string; pending: boolean; pendingKeys?: string[] }) {
  const waiting = pendingKeys.filter(key => headingOf(key) && !report.sections.some(section => section.key === key));
  const blocks = [...report.sections.map(section => ({ key: section.key, section })), ...waiting.map(key => ({ key, section: null }))]
    .map((block, index) => ({ ...block, index }))
    .sort((a, b) => waiting.length === 0 ? a.index - b.index : orderOf(a.key) - orderOf(b.key) || a.index - b.index);
  return <article className={`flow-recap-card flow-recap-report ${skinClass(skin)}`} aria-label={report.title}>
    <ReportTop cards={cards} pending={pending} />
    <div className="flow-recap-copy">
      <header className="flow-recap-report-cover">
        <p className="flow-recap-report-eyebrow">THE YEAR IN CHAT <span>·</span> 산타 분석 보고서</p>
        <h3 className="flow-recap-report-title">{report.title}</h3>
        <ReportChips cards={cards} />
        <ReportSummary report={report} />
      </header>
      <div className="flow-recap-report-body">{blocks.map(block => block.section
        ? <ReportSection key={block.key} section={block.section} />
        : <SkeletonSection key={block.key} heading={headingOf(block.key) ?? block.key} />)}</div>
    </div>
    <p className="flow-recap-card-bottom">SANTA CUT <span aria-hidden="true">✦</span> CHRISTMAS 2026</p>
  </article>;
}

/** The same report page while the server is still writing: rank bar, title area and section headings over placeholder lines. */
export function RecapReportSkeleton({ cards, skin, pending }: { cards: RecapCard[]; skin: string; pending: boolean }) {
  return <article className={`flow-recap-card flow-recap-report is-writing ${skinClass(skin)}`} aria-label="산타 분석 보고서 작성 중" aria-busy="true">
    <ReportTop cards={cards} pending={pending} />
    <div className="flow-recap-copy">
      <header className="flow-recap-report-cover">
        <p className="flow-recap-report-eyebrow">THE YEAR IN CHAT <span>·</span> 산타 분석 보고서</p>
        <h3 className="flow-recap-report-title">올해 단톡방 분석 보고서</h3>
        <ReportChips cards={cards} />
        <p className="flow-status-pill flow-recap-report-pending" role="status">산타 분석관이 보고서를 쓰는 중이에요</p>
      </header>
      <div className="flow-recap-report-body">{REPORT_HEADINGS.map(heading => <SkeletonSection key={heading} heading={heading} />)}</div>
    </div>
    <p className="flow-recap-card-bottom">SANTA CUT <span aria-hidden="true">✦</span> CHRISTMAS 2026</p>
  </article>;
}

const present = (parts: Array<string | null | undefined>) => parts.filter((part): part is string => Boolean(part?.trim()));
const ofKind = <K extends RecapCard["kind"]>(cards: RecapCard[], ...kinds: K[]) => cards.filter((card): card is Card<K> => (kinds as string[]).includes(card.kind));
const STAT_HEADINGS: Record<string, string> = { TIME: "시간대", HABIT: "입버릇", DAYS: "날짜", STYLE: "말투" };

type DraftSection = { key: string; heading: string; headline?: string | null; facts?: Array<string | null | undefined>; paragraphs: string[]; quotes?: RecapReportQuote[] };

/**
 * Last-resort report built from the card deck when the server report is missing (it failed twice, or the result predates it).
 * Each card keeps the report layout: its main line becomes the headline, its chips and details become fact chips, and its
 * short lines become separate paragraphs. Only server card text is used, so nothing is invented.
 */
export function reportFromCards(cards: RecapCard[]): RecapReport {
  const verdict = ofKind(cards, "VERDICT")[0];
  const conclusion = ofKind(cards, "CONCLUSION")[0];
  const evidence = ofKind(cards, "REASON", "CUT", "KEEP");
  const quoted = evidence.filter(card => card.quote);
  const drafts: DraftSection[] = [
    ...ofKind(cards, "NUMBERS").map(card => ({
      key: "numbers", heading: "올해의 숫자", headline: `${card.teaser} ${card.big_value}`,
      facts: [card.comparison, card.streak_line, ...(card.details ?? [])], paragraphs: present([card.santa_aside]),
    })),
    ...ofKind(cards, "STAT").map(card => ({
      key: `stat-${card.metric_key}`, heading: STAT_HEADINGS[card.stat] ?? "올해의 기록", headline: `${card.teaser} ${card.big_value}`,
      facts: [card.comparison, card.secondary_line, ...(card.details ?? [])], paragraphs: present([card.caption, card.santa_aside]),
    })),
    {
      key: "scenes", heading: "산타 픽 장면", facts: evidence.map(card => card.chip_text),
      paragraphs: [...quoted, ...evidence.filter(card => !card.quote)].map(card => `${card.label}: ${card.line}`),
      quotes: quoted.map(card => ({ text: card.quote ?? "", note: card.chip_note ?? card.chip_text })),
    },
    ...ofKind(cards, "PERSONA").map(card => ({
      key: "persona", heading: "캐릭터", headline: card.title, facts: [card.archetype_name, ...card.traits], paragraphs: present([card.persona_line]),
    })),
    ...(verdict ? [{
      key: "verdict", heading: "판정", headline: verdict.grade, facts: [verdict.verdict, `${verdict.score_text}점`, `컷 ${verdict.cut_distance}`],
      paragraphs: present([verdict.delivery_note, ...ofKind(cards, "CUTLINE").map(card => card.band_detail)]),
    }] : []),
    ...(conclusion ? [{
      key: "conclusion", heading: "결론", headline: conclusion.final_line, facts: (conclusion.highlights ?? []).map(item => `${item.label} ${item.value}`),
      paragraphs: present([conclusion.santa_memo, conclusion.friend_call]),
    }] : []),
  ];
  const sections: RecapReportSection[] = drafts
    .map(draft => ({ ...draft, headline: draft.headline?.trim() || null, facts: present(draft.facts ?? []), quotes: draft.quotes ?? [] }))
    .filter(section => section.headline || section.paragraphs.length > 0 || section.quotes.length > 0)
    .map((section, index) => ({ ...section, heading: `${index + 1}. ${section.heading}` }));
  return {
    title: conclusion?.title || "올해 단톡방 분석 보고서",
    lead: verdict?.verdict_line || conclusion?.final_line || "",
    sections,
  };
}
