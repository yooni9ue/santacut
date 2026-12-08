"use client";

import type { RecapCard, RecapReport, RecapReportQuote } from "@/lib/results";
import { deckRankLabel, RankText } from "./recap-cards";

function ReportQuote({ quote }: { quote: RecapReportQuote }) {
  return <figure className="flow-recap-report-quote">
    <blockquote className="flow-recap-bubble">{quote.text}</blockquote>
    {quote.note && <figcaption className="flow-recap-chip-note">{quote.note}</figcaption>}
  </figure>;
}

/**
 * Long-form report drawn on the recap card skin. Server text is printed as is.
 * In `scenes` each quote comes right before the paragraph it belongs to; other sections put their quotes after the paragraphs.
 */
export function RecapReportView({ report, cards, skin, pending }: { report: RecapReport; cards: RecapCard[]; skin: string; pending: boolean }) {
  const conclusion = cards.find((card): card is Extract<RecapCard, { kind: "CONCLUSION" | "VERDICT" }> => card.kind === "CONCLUSION" || card.kind === "VERDICT");
  return <article className={`flow-recap-card flow-recap-report ${skin === "COAL" ? "is-coal" : ""}`} aria-label={report.title}>
    <div className="flow-recap-card-top"><span>산타컷</span><RankText label={deckRankLabel(cards)} pending={pending} /></div>
    <p className="flow-recap-kicker">산타 감사 보고서</p>
    <div className="flow-recap-copy">
      <h3 className="flow-recap-report-title">{report.title}</h3>
      {conclusion && <div className="flow-recap-chips"><span>{conclusion.grade}</span><span>{conclusion.score_text}점</span><span>컷 {conclusion.cut_distance}</span></div>}
      <p className="flow-recap-report-lead">{report.lead}</p>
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
