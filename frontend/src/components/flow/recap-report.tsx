"use client";

import { quoteAttribution, type RecapCard, type RecapReport, type RecapReportQuote, type RecapReportSection } from "@/lib/results";
import { deckRankLabel, RankText } from "./recap-cards";

type Card<K extends RecapCard["kind"]> = Extract<RecapCard, { kind: K }>;

/** Section headings the server report uses (prompt v6: ruling, nice, naughty, scenes, scores, advice); the writing skeleton shows them before the text lands. */
export const REPORT_HEADINGS = ["1. 산타의 판결", "2. 착한 짓 장부", "3. 나쁜 짓 장부", "4. 결정적 증거", "5. 항목별 채점", "6. 내년 선물 받는 법"];

/** A section still being written: its heading over placeholder lines. */
function SkeletonSection({ heading }: { heading: string }) {
  return <section className="flow-recap-report-section" aria-label={heading}>
    <h3>{heading}</h3>
    <span className="flow-recap-report-placeholder" aria-hidden="true" />
    <span className="flow-recap-report-placeholder is-short" aria-hidden="true" />
  </section>;
}

function ReportQuote({ quote }: { quote: RecapReportQuote }) {
  const attribution = quoteAttribution(quote);
  return <figure className="flow-recap-report-quote">
    <span className="flow-recap-report-quote-label" aria-hidden="true">대화 속 장면</span>
    {attribution && <span className="flow-recap-report-quote-meta">{attribution}</span>}
    <blockquote className="flow-recap-bubble">{quote.text}</blockquote>
    {quote.note && <figcaption className="flow-recap-chip-note">{quote.note}</figcaption>}
    {quote.masked && <small className="flow-recap-chip-note">이름은 가렸어요</small>}
  </figure>;
}

/** A short first read. Every line comes from the saved report, including the card-based fallback. */
export function RecapDigest({ report }: { report: RecapReport }) {
  const points = (report.summary_points?.filter(Boolean).slice(0, 3) ?? []);
  const headlines = report.sections.map(section => section.headline).filter((line): line is string => Boolean(line?.trim())).slice(0, 3);
  const lines = points.length > 0 ? points : headlines.length > 0 ? headlines : report.lead ? [report.lead] : [];
  const quote = report.sections.find(section => section.key === "scenes" && section.quotes.length > 0)?.quotes[0]
    ?? report.sections.flatMap(section => section.quotes)[0];
  return <section className="flow-recap-digest" aria-label="리캡 핵심">
    <div className="flow-recap-digest-top"><span>THE RECAP</span><span aria-hidden="true">✳</span></div>
    <h3>{report.title}</h3>
    {lines.length > 0 && <ol aria-label="리캡 요약">{lines.map((line, index) => <li key={index}><span aria-hidden="true">{String(index + 1).padStart(2, "0")}</span><p>{line}</p></li>)}</ol>}
    {quote && <figure className="flow-recap-digest-quote">
      <blockquote>“{quote.text}”</blockquote>
      {(quoteAttribution(quote) || quote.note) && <figcaption>{[quoteAttribution(quote), quote.note].filter(Boolean).join(" · ")}</figcaption>}
      {quote.masked && <small>이름은 가렸어요</small>}
    </figure>}
  </section>;
}

function ReportTop({ cards, pending }: { cards: RecapCard[]; pending: boolean }) {
  return <>
    <div className="flow-recap-card-top"><span>SANTA CUT <i aria-hidden="true">✦</i> 2026</span><RankText label={deckRankLabel(cards)} pending={pending} /></div>
  </>;
}

function ReportChips({ cards }: { cards: RecapCard[] }) {
  const conclusion = cards.find((card): card is Card<"CONCLUSION" | "VERDICT"> => card.kind === "CONCLUSION" || card.kind === "VERDICT");
  return conclusion ? <div className="flow-recap-report-score" aria-label="산타 판정 점수">
    <p><strong>{conclusion.score_text}</strong><span>점</span></p>
    <div><span>{conclusion.grade}</span><span>선물 컷 {conclusion.cut_distance}</span></div>
  </div> : null;
}

/** Three-line analysis summary under the title; older reports without summary_points keep their lead paragraph. */
function ReportSummary({ report }: { report: RecapReport }) {
  const points = report.summary_points ?? [];
  if (points.length === 0 && !report.lead) return null;
  return <section className="flow-recap-report-highlights" aria-label="분석 요약">
    <p className="flow-recap-report-highlights-title">판결 한눈에</p>
    {points.length > 0 ? <ul className="flow-recap-report-points" aria-label="분석 요약">{points.map((point, index) => <li key={index}>{point}</li>)}</ul>
      : <p className="flow-recap-report-lead">{report.lead}</p>}
  </section>;
}

const sectionId = (index: number) => `recap-chapter-${index + 1}`;

/** One section: heading, its analysis scope ("2026년 대화 기준"), the one-line verdict, number chips, then short paragraphs with their quotes. */
function ReportSection({ section, index, scopeLabel }: { section: RecapReportSection; index: number; scopeLabel?: string | null }) {
  const facts = section.facts ?? [];
  return <section id={sectionId(index)} className={`flow-recap-report-section is-${section.key.replace(/[^a-z0-9-]/gi, "")}`} aria-label={section.heading}>
    <h3>{section.heading}</h3>
    {scopeLabel && <p className="flow-recap-report-scope">{scopeLabel}</p>}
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
 * It is drawn only once the whole report is done; until then the page shows RecapReportSkeleton.
 */
export function RecapReportView({ report, cards, skin, pending, canShare, scopeLabel }: { report: RecapReport; cards: RecapCard[]; skin: string; pending: boolean; canShare: boolean; scopeLabel?: string | null }) {
  return <article className={`flow-recap-card flow-recap-report ${skinClass(skin)}`} aria-label={report.title}>
    <ReportTop cards={cards} pending={pending} />
    <div className="flow-recap-copy">
      <header className="flow-recap-report-cover">
        <p className="flow-recap-report-eyebrow">SANTA CUT <span>✳</span> MY VERDICT</p>
        <h2 className="flow-recap-report-title">{report.title}</h2>
        <ReportChips cards={cards} />
        {canShare && <a className="flow-recap-cover-share" href="#recap-share-actions">결론 카드 공유하기 <span aria-hidden="true">↗</span></a>}
      </header>
      <ReportSummary report={report} />
      <nav className="flow-recap-report-nav" aria-label="보고서 목차">{report.sections.map((section, index) => <a key={section.key} href={`#${sectionId(index)}`}>{section.heading}</a>)}</nav>
      <div className="flow-recap-report-body">{report.sections.map((section, index) => <ReportSection key={section.key} section={section} index={index} scopeLabel={scopeLabel} />)}</div>
      {report.sections.some(section => section.quotes.length > 0) && <p className="flow-recap-report-privacy">화자 이름은 개인정보 보호를 위해 본인·상대로 바꿔 적어요.</p>}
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
        <p className="flow-recap-report-eyebrow">SANTA CUT <span>✳</span> MY VERDICT</p>
        <h2 className="flow-recap-report-title">올해 대화, 산타가 읽는 중</h2>
        <ReportChips cards={cards} />
        <p className="flow-status-pill flow-recap-report-pending" role="status">산타 분석관이 보고서를 쓰는 중이에요</p>
      </header>
      <div className="flow-recap-report-highlights is-loading" aria-hidden="true"><span className="flow-recap-report-placeholder" /><span className="flow-recap-report-placeholder is-short" /></div>
      <div className="flow-recap-report-body">{REPORT_HEADINGS.map(heading => <SkeletonSection key={heading} heading={heading} />)}</div>
    </div>
    <p className="flow-recap-card-bottom">SANTA CUT <span aria-hidden="true">✦</span> CHRISTMAS 2026</p>
  </article>;
}

const present = (parts: Array<string | null | undefined>) => parts.filter((part): part is string => Boolean(part?.trim()));
const ofKind = <K extends RecapCard["kind"]>(cards: RecapCard[], ...kinds: K[]) => cards.filter((card): card is Card<K> => (kinds as string[]).includes(card.kind));
/** "label: line" for a pick card; a card without a line (null or blank) keeps just its label so "null" never reaches the page (#232). */
const evidenceParagraph = (card: { label: string; line: string | null }) => card.line?.trim() ? `${card.label}: ${card.line.trim()}` : card.label;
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
      paragraphs: [...quoted, ...evidence.filter(card => !card.quote)].map(evidenceParagraph),
      quotes: quoted.map(card => ({ text: card.quote ?? "", note: card.chip_note ?? card.chip_text, masked: card.quote_masked })),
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
