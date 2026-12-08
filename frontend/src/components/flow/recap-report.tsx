"use client";

import type { RecapCard, RecapReport, RecapReportQuote, RecapReportSection } from "@/lib/results";
import { deckRankLabel, RankText } from "./recap-cards";

type Card<K extends RecapCard["kind"]> = Extract<RecapCard, { kind: K }>;

/** Section headings the server report uses; the writing skeleton shows them before the text lands. */
export const REPORT_HEADINGS = ["1. 조사 개요", "2. 대화 습관 분석", "3. 대화 속 역할", "4. 주요 장면", "5. 항목별 평가", "6. 종합 판정", "7. 산타의 권고"];

function ReportQuote({ quote }: { quote: RecapReportQuote }) {
  return <figure className="flow-recap-report-quote">
    <blockquote className="flow-recap-bubble">{quote.text}</blockquote>
    {quote.note && <figcaption className="flow-recap-chip-note">{quote.note}</figcaption>}
  </figure>;
}

function ReportTop({ cards, pending }: { cards: RecapCard[]; pending: boolean }) {
  return <>
    <div className="flow-recap-card-top"><span>산타컷</span><RankText label={deckRankLabel(cards)} pending={pending} /></div>
    <p className="flow-recap-kicker">산타 감사 보고서</p>
  </>;
}

function ReportChips({ cards }: { cards: RecapCard[] }) {
  const conclusion = cards.find((card): card is Card<"CONCLUSION" | "VERDICT"> => card.kind === "CONCLUSION" || card.kind === "VERDICT");
  return conclusion ? <div className="flow-recap-chips"><span>{conclusion.grade}</span><span>{conclusion.score_text}점</span><span>컷 {conclusion.cut_distance}</span></div> : null;
}

const skinClass = (skin: string) => skin === "COAL" ? "is-coal" : "";

/**
 * Long-form report drawn on the recap card skin. Server text is printed as is.
 * In `scenes` each quote comes right before the paragraph it belongs to; other sections put their quotes after the paragraphs.
 */
export function RecapReportView({ report, cards, skin, pending }: { report: RecapReport; cards: RecapCard[]; skin: string; pending: boolean }) {
  return <article className={`flow-recap-card flow-recap-report ${skinClass(skin)}`} aria-label={report.title}>
    <ReportTop cards={cards} pending={pending} />
    <div className="flow-recap-copy">
      <h3 className="flow-recap-report-title">{report.title}</h3>
      <ReportChips cards={cards} />
      {report.lead && <p className="flow-recap-report-lead">{report.lead}</p>}
      {report.sections.map(section => <section key={section.key} className="flow-recap-report-section" aria-label={section.heading}>
        <h4>{section.heading}</h4>
        {section.key === "scenes"
          ? section.paragraphs.map((paragraph, index) => <div key={index} className="flow-recap-report-scene">
            {section.quotes[index] && <ReportQuote quote={section.quotes[index]} />}
            <p className="flow-recap-line">{paragraph}</p>
          </div>)
          : <>
            {section.paragraphs.map((paragraph, index) => <p key={index} className="flow-recap-line">{paragraph}</p>)}
            {section.quotes.map((quote, index) => <ReportQuote key={index} quote={quote} />)}
          </>}
      </section>)}
    </div>
    <p className="flow-recap-card-bottom">SANTA CUT · CHRISTMAS 2026</p>
  </article>;
}

/** The same report page while the server is still writing: rank bar, title area and section headings over placeholder lines. */
export function RecapReportSkeleton({ cards, skin, pending }: { cards: RecapCard[]; skin: string; pending: boolean }) {
  return <article className={`flow-recap-card flow-recap-report is-writing ${skinClass(skin)}`} aria-label="산타 감사 보고서 작성 중" aria-busy="true">
    <ReportTop cards={cards} pending={pending} />
    <div className="flow-recap-copy">
      <h3 className="flow-recap-report-title">올해 단톡방 감사 보고서</h3>
      <ReportChips cards={cards} />
      <p className="flow-status-pill flow-recap-report-pending" role="status">산타 감사팀이 보고서를 쓰는 중이에요</p>
      {REPORT_HEADINGS.map(heading => <section key={heading} className="flow-recap-report-section" aria-label={heading}>
        <h4>{heading}</h4>
        <span className="flow-recap-report-placeholder" aria-hidden="true" />
        <span className="flow-recap-report-placeholder is-short" aria-hidden="true" />
      </section>)}
    </div>
    <p className="flow-recap-card-bottom">SANTA CUT · CHRISTMAS 2026</p>
  </article>;
}

const joined = (parts: Array<string | null | undefined>) => parts.filter((part): part is string => Boolean(part?.trim())).join(" · ");
const ofKind = <K extends RecapCard["kind"]>(cards: RecapCard[], ...kinds: K[]) => cards.filter((card): card is Card<K> => (kinds as string[]).includes(card.kind));

/**
 * Last-resort report built from the card deck when the server report is missing (it failed twice, or the result predates it).
 * Only server card text is used, so the screen keeps the report form without inventing anything.
 */
export function reportFromCards(cards: RecapCard[]): RecapReport {
  const verdict = ofKind(cards, "VERDICT")[0];
  const conclusion = ofKind(cards, "CONCLUSION")[0];
  const numbers = [
    ...ofKind(cards, "NUMBERS").map(card => joined([`${card.teaser} ${card.big_value}`, card.comparison, card.streak_line, ...(card.details ?? []), card.santa_aside])),
    ...ofKind(cards, "STAT").map(card => joined([`${card.teaser} ${card.big_value}`, card.caption, card.comparison, card.secondary_line, ...(card.details ?? []), card.santa_aside])),
  ];
  const evidence = ofKind(cards, "REASON", "CUT", "KEEP");
  const quoted = evidence.filter(card => card.quote);
  const scenes = [...quoted, ...evidence.filter(card => !card.quote)].map(card => joined([card.label, card.quote ? null : card.chip_text, card.line]));
  const persona = ofKind(cards, "PERSONA").map(card => joined([`${card.title}(${card.archetype_name})`, card.persona_line, card.traits.join(", ")]));
  const verdicts = [
    ...ofKind(cards, "VERDICT").map(card => joined([card.verdict, card.grade, card.verdict_line, card.delivery_note])),
    ...ofKind(cards, "CUTLINE").map(card => joined([card.grade, card.band_detail])),
  ];
  const ending = conclusion ? [joined([conclusion.final_line, conclusion.santa_memo]), conclusion.friend_call].filter(Boolean) : [];
  const sections: RecapReportSection[] = [
    { key: "numbers", heading: "올해의 숫자", paragraphs: numbers, quotes: [] },
    { key: "scenes", heading: "산타 픽 장면", paragraphs: scenes, quotes: quoted.map(card => ({ text: card.quote ?? "", note: card.chip_note ?? card.chip_text })) },
    { key: "persona", heading: "캐릭터", paragraphs: persona, quotes: [] },
    { key: "verdict", heading: "판정", paragraphs: verdicts, quotes: [] },
    { key: "conclusion", heading: "결론", paragraphs: ending, quotes: [] },
  ].filter(section => section.paragraphs.length > 0).map((section, index) => ({ ...section, heading: `${index + 1}. ${section.heading}` }));
  return {
    title: conclusion?.title || "올해 단톡방 감사 보고서",
    lead: verdict?.verdict_line || conclusion?.final_line || "",
    sections,
  };
}
