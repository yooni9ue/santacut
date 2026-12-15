"use client";

import { useEffect, useState, type CSSProperties } from "react";
import { StuckSanta } from "@/components/stuck-santa";
import { evidenceSide, firstUseLabel, formatDeliveryDate, scopeYear, sentAtLabel, type AnalysisScope, type PhraseFact, type RecapCard, type RecapChart, type RecapEvidenceKind, type RecapResponse, type RecapSide, type RecapSlot } from "@/lib/results";

type EvidenceCard = Extract<RecapCard, { kind: RecapEvidenceKind }>;
export const isEvidence = (card: RecapCard): card is EvidenceCard => card.kind === "REASON" || card.kind === "CUT" || card.kind === "KEEP";
/** Word printed on the side tag; the tag also carries a ribbon or coal mark so the side never rests on color alone. */
export const SIDE_WORD: Record<RecapSide, string> = { NICE: "착한 짓", NAUGHTY: "나쁜 짓" };

/**
 * Kicker on a good or naughty deed card. New decks send "착한 짓 1" / "나쁜 짓"; decks saved before the side kickers keep their
 * category kicker ("산타 픽 · 인정 부문") behind the side word so every card still says which side it is on.
 */
function evidenceKicker(card: EvidenceCard) {
  const word = SIDE_WORD[evidenceSide(card)];
  const kicker = card.kicker?.trim();
  if (!kicker) return word;
  return kicker.startsWith("착한 짓") || kicker.startsWith("나쁜 짓") ? kicker : `${word} · ${kicker}`;
}

/** Kicker printed on the card. Server kickers win; a missing one falls back to a generic name. */
export function recapCardName(card: RecapCard) {
  switch (card.kind) {
    case "NUMBERS": return "올해의 숫자";
    case "STAT": return "올해의 기록";
    case "VERDICT": return "최종 판정";
    case "CUTLINE": return "산타컷 표";
    case "REASON":
    case "CUT":
    case "KEEP": return evidenceKicker(card);
    case "PERSONA": return card.kicker || "올해의 캐릭터";
    case "CONCLUSION": return "결론";
  }
}

/** Name for the contents list and the screen reader announcement; record cards add their teaser and deed cards their award so they read apart. */
export function recapListName(card: RecapCard) {
  const name = recapCardName(card);
  const extra = card.kind === "STAT" ? card.teaser?.replace(/[….]+$/, "").trim() : isEvidence(card) ? card.label?.trim() : "";
  return extra ? `${name} · ${extra}` : name;
}

/**
 * Rank text is always the server's rank_label. A card without one borrows the deck's label;
 * with none anywhere (an older deck still pending) a skeleton holds the slot. The screen never composes rank text.
 */
export function deckRankLabel(cards: RecapCard[]) {
  return cards.find(card => card.rank_label)?.rank_label ?? null;
}

export function RankText({ label, pending, className }: { label: string | null; pending: boolean; className?: string }) {
  if (!label) return <span className={`${className ?? ""} flow-recap-rank-skeleton`} role="img" aria-label="순위 계산 중" />;
  return <span className={`${className ?? ""} ${pending ? "is-pending" : ""}`}>{label}</span>;
}

// Gift cut and band order come from backend GiftVerdict.CUT_HUNDREDTHS (6500) and GiftGrade.
const GIFT_CUT = 65;
const BELOW_CUT_CODES = new Set(["ONE_STEP_SHORT", "OFF_LIST", "COAL"]);
const DELIVERY_SIM_NOTE = "재미로 보는 배송 시뮬레이션이에요";

// Big values are up to 10 characters (emoji count as one); longer ones step down so they stay on one or two lines.
const bigSize = (value: string) => { const length = Array.from(value).length; return length > 8 ? "is-long" : length > 5 ? "is-medium" : ""; };

/** Reveal timeline in seconds: teaser first, the big value about 0.9s later, then the rest in order, all in place within 3s. */
const VALUE_AT = 0.9;
const beat = (seconds: number) => ({ "--beat": `${seconds}s` }) as CSSProperties;
const after = (step: number) => beat(VALUE_AT + 0.4 + step * 0.2);

function prefersReducedMotion() {
  return typeof window === "undefined" || typeof window.matchMedia !== "function" || window.matchMedia("(prefers-reduced-motion: reduce)").matches;
}

/**
 * Counts the first number in the server text up from zero, then settles on the exact server text.
 * The first render and every static render (export, reduced motion, tap-to-skip) is the final text.
 */
function CountUp({ text, animate, at = VALUE_AT }: { text: string; animate: boolean; at?: number }) {
  const [shown, setShown] = useState<string | null>(null);
  useEffect(() => {
    const match = /\d[\d,]*(?:\.(\d+))?/.exec(text);
    const target = match ? Number(match[0].replaceAll(",", "")) : NaN;
    if (!animate || !match || !Number.isFinite(target) || target < 10 || prefersReducedMotion()) return;
    const decimals = match[1]?.length ?? 0;
    const format = new Intl.NumberFormat("en-US", { useGrouping: match[0].includes(","), minimumFractionDigits: decimals, maximumFractionDigits: decimals });
    const render = (value: number) => text.slice(0, match.index) + format.format(value) + text.slice(match.index + match[0].length);
    let frame = 0;
    const start = performance.now() + at * 1000;
    const duration = 900;
    const tick = (now: number) => {
      const progress = Math.min(1, Math.max(0, (now - start) / duration));
      if (progress >= 1) { setShown(null); return; }
      const eased = target * (1 - (1 - progress) ** 3);
      setShown(render(decimals ? eased : Math.round(eased)));
      frame = requestAnimationFrame(tick);
    };
    frame = requestAnimationFrame(tick);
    return () => { cancelAnimationFrame(frame); setShown(null); };
  }, [text, animate, at]);
  return <>{animate && shown != null ? shown : text}</>;
}

function BarChart({ chart }: { chart: RecapChart }) {
  const values = chart.values ?? [];
  const max = Math.max(1, ...values);
  const name = chart.type === "bar24" ? "시간대별 말풍선 막대 그래프" : chart.type === "bar12" ? "달별 말풍선 막대 그래프" : "막대 그래프";
  return <div className={`flow-recap-bars is-${String(chart.type).replace(/[^a-z0-9-]/gi, "")}`} role="img" aria-label={name}>
    {values.map((value, index) => <i key={index} className={index === chart.highlight ? "is-current" : undefined} style={{ height: `${Math.max(4, (value / max) * 100)}%` }} />)}
  </div>;
}

/** Gift box drawn on good deed cards. */
function GiftArt() {
  return <svg className="flow-side-art" viewBox="0 0 112 112" fill="none" aria-hidden="true">
    <circle cx="56" cy="56" r="50" fill="#FFE5A7" />
    <path d="M56 3v10M56 99v10M3 56h10M99 56h10M18 18l7 7M87 87l7 7M94 18l-7 7M25 87l-7 7" stroke="#C93429" strokeWidth="2.5" strokeLinecap="round" />
    <path d="M22 52h68v40H22z" fill="#C93429" stroke="#31231D" strokeWidth="2.5" strokeLinejoin="round" />
    <path d="M18 43h76v14H18z" fill="#E54B3E" stroke="#31231D" strokeWidth="2.5" strokeLinejoin="round" />
    <path d="M51 43h10v49H51z" fill="#FFF3CD" stroke="#31231D" strokeWidth="2" />
    <path d="M56 42c-15-2-24-7-24-15 0-5 4-8 8-8 10 0 16 15 16 23Zm0 0c15-2 24-7 24-15 0-5-4-8-8-8-10 0-16 15-16 23Z" fill="#FFF3CD" stroke="#31231D" strokeWidth="2.5" strokeLinejoin="round" />
  </svg>;
}

/** Lumps of coal drawn on naughty deed cards. */
function CoalArt() {
  return <svg className="flow-side-art" viewBox="0 0 112 112" fill="none" aria-hidden="true">
    <circle cx="56" cy="56" r="50" fill="#3A3835" />
    <path d="M20 84c4-14 14-22 26-22 6-10 22-12 30-2 12 0 20 10 18 24Z" fill="#1A1918" stroke="#F1EFE9" strokeWidth="2.5" strokeLinejoin="round" />
    <path d="M36 62c2-10 10-16 19-15 8 1 13 8 12 15" fill="#2A2927" stroke="#F1EFE9" strokeWidth="2.5" strokeLinejoin="round" />
    <path d="M42 74l6-4m16 6 7-5m-30 13 5-1m28 0 6 1" stroke="#8A8780" strokeWidth="2" strokeLinecap="round" />
    <path d="m82 30 3-8 3 8 8 3-8 3-3 8-3-8-8-3Z" fill="#FFD166" />
  </svg>;
}

/** Small ribbon or coal mark next to the side word on tags. */
export function SideMark({ side }: { side: RecapSide }) {
  return side === "NICE"
    ? <svg className="flow-side-mark" viewBox="0 0 16 16" fill="none" aria-hidden="true"><path d="M8 7C5 6.6 3 5.4 3 3.7 3 2.7 3.8 2 4.6 2 6.6 2 8 5 8 7Zm0 0c3-.4 5-1.6 5-3.3C13 2.7 12.2 2 11.4 2 9.4 2 8 5 8 7Zm0 0-3 7m3-7 3 7" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" /></svg>
    : <svg className="flow-side-mark" viewBox="0 0 16 16" fill="none" aria-hidden="true"><path d="M2 13c.6-2.6 2.4-4 4.4-4 1-1.8 3.8-2.1 5.2-.4 2 0 3.4 1.8 3 4.4Z" fill="currentColor" /><path d="M5 9c.3-1.8 1.7-2.8 3.3-2.6" stroke="currentColor" strokeWidth="1.4" strokeLinecap="round" /></svg>;
}

/** Supporting facts under the big value: a dense dot list that fills the lower half of the card. */
function Details({ items, step }: { items?: string[]; step: number }) {
  const facts = (items ?? []).filter(Boolean);
  if (facts.length === 0) return null;
  return <ul className="flow-recap-details flow-beat" style={after(step)} aria-label="보조 기록">{facts.map((fact, index) => <li key={`${fact}-${index}`}>{fact}</li>)}</ul>;
}

/**
 * Catchphrase TOP 5 in the style of a music recap chart. The count (last word) sits on the right.
 * With the recap's phrase facts (#260) each row also shows when that phrase was first used and the bubble it came in,
 * and one line under the list says how the counts were made (every occurrence in my bubbles).
 */
function Ranking({ items, facts, step }: { items?: string[]; facts?: PhraseFact[]; step: number }) {
  const rows = (items ?? []).filter(Boolean).slice(0, 5);
  if (rows.length === 0) return null;
  const firstOf = (row: string) => {
    const phrase = /^'(.+)'/.exec(row)?.[1];
    const fact = phrase ? facts?.find(item => item.phrase === phrase) : undefined;
    const at = firstUseLabel(fact?.first_at);
    return at ? `첫 ${at}${fact?.first_text ? ` '${fact.first_text}'` : ""}` : null;
  };
  return <>
    <ol className="flow-recap-ranking flow-beat" style={after(step)} aria-label="입버릇 TOP 5">{rows.map((row, index) => {
      const split = /^(.*\S)\s+(\S*\d\S*)$/.exec(row);
      const first = firstOf(row);
      return <li key={`${row}-${index}`} className={index === 0 ? "is-top" : undefined}>
        <b aria-hidden="true">{index + 1}</b>{split ? <><span>{split[1]}</span><em>{split[2]}</em></> : <span>{row}</span>}
        {first && <small>{first}</small>}
      </li>;
    })}</ol>
    {facts?.length ? <p className="flow-recap-ranking-note flow-beat" style={after(step)}>횟수는 내 말풍선에 나온 자리를 모두 센 값</p> : null}
  </>;
}

/** Card body. `live` turns on the reveal timeline; exports and tests pass false and get the final state. */
function RecapContent({ card, rank, pending, live, gift }: { card: RecapCard; rank: string | null; pending: boolean; live: boolean; gift: GiftLine }) {
  switch (card.kind) {
    case "NUMBERS": return <>
      <p className="flow-recap-boxcap flow-beat" style={beat(0)}>{card.teaser}</p>
      <div className="flow-recap-burst flow-beat is-pop" style={beat(VALUE_AT)}><strong className={`flow-recap-big ${bigSize(card.big_value)}`}><CountUp text={card.big_value} animate={live} /></strong></div>
      {card.comparison && <p className="flow-recap-boxcap is-accent flow-beat" style={after(0)}>{card.comparison}</p>}
      {card.streak_line && <p className="flow-recap-streak flow-beat" style={after(1)}>{card.streak_line}</p>}
      {/* Since 2026-12-15 the intro is one card: the catchphrase TOP 5 and the peak hour ride here; the bar chart is left out to keep it fitting at 320px. */}
      <Ranking items={card.ranking} facts={card.phrase_facts} step={2} />
      {card.peak_line && <p className="flow-recap-secondary flow-beat" style={after(3)}>{card.peak_line}</p>}
      <Details items={card.details} step={4} />
      {card.santa_aside && <p className="flow-recap-aside flow-beat" style={after(5)}>{card.santa_aside}</p>}
    </>;
    case "STAT": {
      const reveal = card.reveal === "COUNT_UP" ? "count-up" : card.reveal === "SLOT" ? "slot" : card.reveal === "FLIP" ? "flip" : "plain";
      return <>
        <p className="flow-recap-boxcap flow-beat" style={beat(0)}>{card.teaser}</p>
        <strong className={`flow-recap-big flow-beat is-${reveal} ${bigSize(card.big_value)}`} style={beat(VALUE_AT)}><CountUp text={card.big_value} animate={live && reveal === "count-up"} /></strong>
        {card.chart && <div className="flow-beat" style={after(0)}><BarChart chart={card.chart} /></div>}
        <Ranking items={card.ranking} facts={card.phrase_facts} step={0} />
        {card.caption && <p className="flow-recap-caption flow-beat" style={after(1)}>{card.caption}</p>}
        {card.comparison && <p className="flow-recap-boxcap is-accent flow-beat" style={after(2)}>{card.comparison}</p>}
        {card.secondary_line && <p className="flow-recap-secondary flow-beat" style={after(3)}>{card.secondary_line}</p>}
        <Details items={card.details} step={4} />
        {card.santa_aside && <p className="flow-recap-aside flow-beat" style={after(5)}>{card.santa_aside}</p>}
      </>;
    }
    case "VERDICT": return <VerdictBody card={card} gift={gift} />;
    case "CUTLINE": {
      const cutPosition = card.bands.findIndex(band => BELOW_CUT_CODES.has(band.code));
      return <>
        <h3 className="flow-recap-cut-title">{card.grade}</h3>
        <ol className="flow-recap-bands" aria-label="산타컷 구간표">{card.bands.map((band, index) => <li key={band.code} className={`${band.current ? "is-current" : ""} ${index === cutPosition ? "is-below-cut" : ""}`} aria-current={band.current ? "true" : undefined}>
          {index === cutPosition && <small className="flow-recap-cutline">선물 컷 {GIFT_CUT}</small>}
          <span>{band.label}</span><b>{band.range}</b>{band.current && <em><i aria-hidden="true">●</i><span>나 {card.score_text}점</span></em>}
        </li>)}</ol>
        {rank && <span className="flow-recap-rank-chip">{rank}</span>}
        <p className="flow-recap-line">{card.band_detail}</p>
      </>;
    }
    case "REASON":
    case "CUT":
    case "KEEP": {
      // Award first, then the big quote (or the count when there is no quote), its evidence and date, then the writer's line.
      const chip = card.chip_text?.trim() || null;
      const sent = sentAtLabel(card.sent_at);
      return <>
        {card.dim_tag && <span className="flow-recap-tag">{card.dim_tag}</span>}
        {card.label && <h3 className="flow-recap-label flow-beat" style={beat(0.2)}>{card.label}</h3>}
        {card.quote ? <p className="flow-recap-bubble flow-beat is-rise" style={beat(0.6)}>{card.quote}</p>
          : chip && <p className="flow-recap-chip is-giant flow-beat is-pop" style={beat(0.6)}><CountUp text={chip} animate={live} at={0.6} /></p>}
        {card.quote && chip && <p className="flow-recap-chip flow-beat" style={beat(1.1)}><CountUp text={chip} animate={live} at={1.1} /></p>}
        {card.chip_note && <p className="flow-recap-chip-note flow-beat" style={beat(1.3)}>{card.chip_note}</p>}
        {sent && <p className="flow-recap-sent flow-beat" style={beat(1.4)}><span>보낸 때</span><time dateTime={card.sent_at ?? undefined}>{sent}</time></p>}
        {card.line && <p className="flow-recap-line flow-beat" style={beat(1.7)}>{card.line}</p>}
      </>;
    }
    case "PERSONA": {
      const traits = card.traits ?? [];
      return <>
      <h3 className="flow-recap-persona">{card.title}</h3>
      {card.persona_line && <p className="flow-recap-persona-line">{card.persona_line}</p>}
      {(traits.length > 0 || card.hero_chip_text) && <ul className="flow-recap-traits" aria-label="특징">
        {traits.map((trait, index) => <li key={`${trait}-${index}`}>{trait}</li>)}
        {card.hero_chip_text && <li className="is-hero">{card.hero_chip_text}</li>}
      </ul>}
      {/* rarity_line (server) already carries the type share with its population, so it replaces the bare percent chip. */}
      <p className="flow-recap-archetype"><span>산타 유형</span><b>{card.archetype_name}</b>{!card.rarity_line && card.type_percent != null && <em>이 유형 {card.type_percent}%</em>}</p>
      {card.rarity_line && <p className="flow-recap-rarity">{card.rarity_line}</p>}
      {card.hero_quote && <p className="flow-recap-bubble">{card.hero_quote}</p>}
    </>;
    }
    case "CONCLUSION": return <ConclusionBody card={card} rank={rank} pending={pending} gift={gift} />;
    default: return null;
  }
}

const KID_WORD = { true: "착한 아이", false: "나쁜 아이" } as const;

/** Where a score sits on the 0–100 gauge, kept off the very edges so the marker label stays inside the card. */
const gaugeAt = (value: number) => `${Math.min(94, Math.max(6, value))}%`;

/**
 * Climax of the deck (owner report 2026-12-15 "최종판정 UI 구리고 내용도 구려"), one line of hierarchy like a Wrapped summary card:
 * 착한 아이 / 나쁜 아이 with the server stamp, the grade, the score against the gift cut on one gauge, the deck's 착한 짓 vs 나쁜 짓 tally,
 * the arrival (a simulation), and the server's verdict line as Santa's quote.
 */
function VerdictBody({ card, gift }: { card: Extract<RecapCard, { kind: "VERDICT" }>; gift: GiftLine }) {
  const valueAt = card.teaser ? 0.8 : 0;
  const rest = (step: number) => beat(valueAt + 0.5 + step * 0.2);
  // The big word is always 착한 아이 or 나쁜 아이; the server's own verdict ("내년 유망주") rides on the grade line.
  const kid = KID_WORD[String(gift.gift) as "true" | "false"];
  const score = Number.isFinite(card.score) ? card.score : Number(card.score_text);
  const above = score >= card.cut;
  const tally = gift.tally;
  const total = tally ? tally.nice + tally.naughty : 0;
  return <>
    {card.teaser && <p className="flow-recap-verdict-teaser flow-beat" style={beat(0)}>{card.teaser}</p>}
    <div className="flow-recap-verdict flow-beat is-pop" style={beat(valueAt)}>
      <h3 className={`flow-recap-hero flow-recap-kid is-${gift.gift ? "gift" : "coal"}`}>{kid}</h3>
      {card.stamp && <span className="flow-recap-stamp">{card.stamp}</span>}
    </div>
    <p className="flow-recap-grade flow-beat" style={rest(0)}>{card.grade}{card.verdict && card.verdict !== kid ? ` · ${card.verdict}` : ""}</p>
    <figure className={`flow-recap-gauge flow-beat ${above ? "is-above" : "is-below"}`} style={rest(1)}>
      <div className="flow-recap-gauge-score"><b>{card.score_text}</b><span>점</span><em>컷 {card.cut_distance}</em></div>
      <div className="flow-recap-gauge-track" role="img" aria-label={`점수 ${card.score_text}점, 선물 컷 ${card.cut}점과 차이 ${card.cut_distance}점`}>
        <i className="flow-recap-gauge-fill" style={{ width: gaugeAt(score) }} />
        <i className="flow-recap-gauge-cut" style={{ left: `${card.cut}%` }} />
        <i className="flow-recap-gauge-me" style={{ left: gaugeAt(score) }} />
      </div>
      <figcaption><span>0</span><span className="flow-recap-gauge-cut-label" style={{ left: `${card.cut}%` }}>선물 컷 {card.cut}</span><span>100</span></figcaption>
    </figure>
    {tally && total > 0 && <section className="flow-recap-tally flow-beat" style={rest(2)} aria-label={`착한 짓 ${tally.nice}장, 나쁜 짓 ${tally.naughty}장`}>
      <div className="flow-recap-tally-bar" aria-hidden="true"><i className="is-nice" style={{ flexGrow: tally.nice }} /><i className="is-naughty" style={{ flexGrow: tally.naughty }} /></div>
      <div className="flow-recap-tally-side is-nice"><p><SideMark side="NICE" />착한 짓 <b>{tally.nice}</b></p>{tally.topNice && <span>{tally.topNice}</span>}</div>
      <div className="flow-recap-tally-side is-naughty"><p>나쁜 짓 <b>{tally.naughty}</b><SideMark side="NAUGHTY" /></p>{tally.topNaughty && <span>{tally.topNaughty}</span>}</div>
    </section>}
    {gift.gift || gift.delivery ? <DeliveryLine delivery={gift.delivery} style={rest(3)} />
      : <p className="flow-recap-delivery is-none flow-beat" style={rest(3)}><b>올해 선물은 없어요</b><span>다음 크리스마스에 다시 도전해 봐요</span></p>}
    {card.verdict_line && <blockquote className="flow-recap-verdict-quote flow-beat" style={rest(4)}><p>{card.verdict_line}</p><cite>산타</cite></blockquote>}
  </>;
}

/** Arrival line on the verdict and summary cards: "선물 도착 예정 12월 25일 새벽" with the simulation note, or the server's deferred note. */
function DeliveryLine({ delivery, style, compact = false }: { delivery: DeliveryReveal | null; style: CSSProperties; compact?: boolean }) {
  if (!delivery) return null;
  if (delivery.kind === "deferred") return <p className={`flow-recap-delivery flow-beat${compact ? " is-compact" : ""}`} style={style}><b>{delivery.note}</b></p>;
  return <p className={`flow-recap-delivery flow-beat${compact ? " is-compact" : ""}`} style={style}><b>선물 도착 예정 {delivery.date}{delivery.time ? ` ${delivery.time}` : ""}</b>{!compact && <span>{DELIVERY_SIM_NOTE}</span>}</p>;
}

type LedgerRow = { label: string; text: string; quote: string };
/**
 * A deed row is drawn only when it has a label or a line. The short chip wins over the quote so three rows fit a 320px column;
 * a quote next to a chip rides along and only shows on wider cards (375px screen and the export copy).
 */
function ledgerRows(list: RecapSlot[] | null | undefined, single: RecapSlot | null | undefined): LedgerRow[] {
  const rows = list ?? (single ? [single] : []);
  return rows.map(slot => {
    const chip = slot?.chip_text?.trim() || "";
    const quote = slot?.quote?.trim() || "";
    return { label: slot?.label?.trim() || "", text: chip || quote, quote: chip ? quote : "" };
  }).filter(row => row.label || row.text).slice(0, 3);
}

/** One side of the ledger: 착한 짓 TOP 3 with a ribbon, 나쁜 짓 TOP 3 with coal, numbered; an empty side says Santa found none. */
function LedgerColumn({ side, rows, style }: { side: RecapSide; rows: LedgerRow[]; style: CSSProperties }) {
  const word = SIDE_WORD[side];
  return <section className={`flow-concl-col is-${side.toLowerCase()} flow-beat`} style={style} aria-label={`${word} TOP 3`}>
    <h4 className="flow-concl-col-head"><SideMark side={side} /><span>{word} <b>TOP {Math.max(rows.length, 1)}</b></span></h4>
    {rows.length > 0 ? <ol className="flow-concl-rows">{rows.map((row, index) => <li key={`${row.label}-${index}`}>
      <b aria-hidden="true">{index + 1}</b><div>{row.label && <strong>{row.label}</strong>}{row.text && <span>{row.text}</span>}{row.quote && <span className="is-quote">{row.quote}</span>}</div>
    </li>)}</ol> : <p className="flow-concl-empty">산타가 못 찾았어요</p>}
  </section>;
}

/**
 * Last card of the deck and the shared PNG, redrawn as a year-end poster (owner report 2026-12-15 "결론 아예 새롭게"): the 착한 아이 /
 * 나쁜 아이 stamp with score against the gift cut and grade, the 착한 짓 and 나쁜 짓 TOP 3 side by side, then the character, rank and arrival.
 */
function ConclusionBody({ card, rank, pending, gift }: { card: Extract<RecapCard, { kind: "CONCLUSION" }>; rank: string | null; pending: boolean; gift: GiftLine }) {
  const kid = KID_WORD[String(gift.gift) as "true" | "false"];
  const nice = ledgerRows(card.top_nice, card.best_nice);
  const naughty = ledgerRows(card.top_naughty, card.worst_naughty);
  const character = card.title?.trim() || card.archetype_name?.trim() || "";
  const delivery = gift.delivery;
  return <>
    <header className={`flow-concl-head is-${gift.gift ? "gift" : "coal"} flow-beat`} style={beat(0)}>
      <p className="flow-concl-eyebrow">2026 산타 장부 결산</p>
      <div className="flow-concl-stamp-row">
        <h3 className={`flow-concl-stamp flow-recap-kid is-${gift.gift ? "gift" : "coal"}`}>{kid}</h3>
        <p className="flow-concl-score"><b>{card.score_text}</b><span>점</span></p>
      </div>
      <p className="flow-concl-grade"><span>{card.grade}</span>{card.cut_distance && <em>컷 {GIFT_CUT} · {card.cut_distance}</em>}</p>
    </header>
    <div className="flow-concl-ledger">
      <LedgerColumn side="NICE" rows={nice} style={beat(0.4)} />
      <LedgerColumn side="NAUGHTY" rows={naughty} style={beat(0.7)} />
    </div>
    <dl className="flow-concl-facts flow-beat" style={beat(1)}>
      {character && <div><dt>캐릭터</dt><dd>{character}</dd></div>}
      <div><dt>순위</dt><dd><RankText label={rank} pending={pending} /></dd></div>
      <div className={gift.gift ? "is-gift" : "is-coal"}><dt>{gift.gift ? "선물" : "석탄"}</dt><dd>{delivery?.kind === "scheduled"
        ? <p className="flow-recap-delivery is-compact"><b>선물 도착 예정 {delivery.date}{delivery.time ? ` ${delivery.time}` : ""}</b></p>
        : <p className="flow-recap-delivery is-compact"><b>{delivery?.note || (gift.gift ? "선물 도착 시간 계산 중" : "올해는 석탄 한 덩이, 내년에 다시 도전")}</b></p>}</dd></div>
    </dl>
  </>;
}

export function RecapFace({ card, deckRank, skin, pending, live = false, gift }: { card: RecapCard; deckRank: string | null; skin: string; pending: boolean; live?: boolean; gift?: GiftLine }) {
  const rank = card.rank_label || deckRank;
  const side = isEvidence(card) ? evidenceSide(card) : null;
  return <>
    <div className="flow-recap-card-top"><span>산타컷</span>{card.kind === "CONCLUSION" ? <span>CHRISTMAS 2026</span> : <RankText label={rank} pending={pending} />}</div>
    {card.kind === "CONCLUSION" ? null : side ? <p className={`flow-recap-kicker flow-recap-side is-${side.toLowerCase()}`}><SideMark side={side} /><span>{recapCardName(card)}</span></p>
      : <p className="flow-recap-kicker">{recapCardName(card)}</p>}
    <div className="flow-recap-copy"><RecapContent card={card} rank={rank} pending={pending} live={live} gift={gift ?? giftLine(card, { cards: [card], skin })} /></div>
    {side ? <div className="flow-recap-art is-side" aria-hidden="true">{side === "NICE" ? <GiftArt /> : <CoalArt />}</div>
      : card.kind !== "CUTLINE" && card.kind !== "CONCLUSION" && card.kind !== "VERDICT" && <div className="flow-recap-art" aria-hidden="true"><StuckSanta freed={skin === "GIFT"} /></div>}
    <p className="flow-recap-card-bottom">{card.kind === "CONCLUSION" ? "santacut.me · 2026" : "SANTA CUT · CHRISTMAS 2026"}</p>
  </>;
}

/**
 * Opening card drawn by the screen from scope (recap deck design §4.0): the year, how many messages Santa read, and the road ahead.
 * Not part of the server deck, so it is never saved as a PNG or shared.
 */
export function CoverFace({ scope, live = false }: { scope: AnalysisScope; live?: boolean }) {
  const count = `${scope.analyzed_message_count.toLocaleString("ko-KR")}개`;
  return <>
    <div className="flow-recap-card-top"><span>산타컷</span><span>{scopeYear(scope)} RECAP</span></div>
    <p className="flow-recap-kicker">올해의 산타 리캡</p>
    <div className="flow-recap-copy">
      <p className="flow-recap-boxcap flow-beat" style={beat(0)}>산타가 {scopeYear(scope)}년 대화를 읽었어요</p>
      <div className="flow-recap-burst flow-beat is-pop" style={beat(VALUE_AT)}><strong className={`flow-recap-big ${bigSize(count)}`}><CountUp text={count} animate={live} /></strong></div>
      {scope.sampled && <p className="flow-recap-caption flow-beat" style={after(0)}>이 가운데 {scope.sampled_message_count.toLocaleString("ko-KR")}개로 채점했어요</p>}
      <ol className="flow-recap-road flow-beat" style={after(1)} aria-label="이어지는 카드">
        <li className="is-nice"><SideMark side="NICE" />착한 짓</li>
        <li className="is-naughty"><SideMark side="NAUGHTY" />나쁜 짓</li>
        <li>산타 판정</li>
      </ol>
      <p className="flow-recap-aside flow-beat" style={after(2)}>착한 짓부터 볼게요</p>
    </div>
    <div className="flow-recap-art" aria-hidden="true"><StuckSanta freed={false} /></div>
    <p className="flow-recap-card-bottom">SANTA CUT · CHRISTMAS 2026</p>
  </>;
}
export const COVER_NAME = "표지";

/** Cards that play a reveal timeline; the rest render in their final state right away. */
export const STAGED_KINDS = new Set(["NUMBERS", "STAT", "REASON", "CUT", "KEEP", "VERDICT", "CONCLUSION"]);

/** Article classes shared by the live card and the export copy so both paint the same skin. */
export function recapCardClass(card: RecapCard, skin: string) {
  const stat = card.kind === "STAT" ? ` is-stat-${String(card.stat ?? "").toLowerCase().replace(/[^a-z0-9-]/g, "")}` : "";
  const dense = (card.kind === "STAT" && ((card.ranking?.length ?? 0) > 0 || (card.details?.length ?? 0) > 1)) || (card.kind === "NUMBERS" && ((card.ranking?.length ?? 0) > 0 || (card.details?.length ?? 0) > 1)) ? " is-dense" : "";
  // One stat and nothing under it (no chart, no TOP 5, at most one fact) gets the big centred Wrapped layout.
  const solo = card.kind === "STAT" && !card.chart && !(card.ranking?.length) && (card.details?.length ?? 0) <= 1 ? " is-solo" : "";
  const side = isEvidence(card) ? ` is-side-${evidenceSide(card).toLowerCase()}` : "";
  return `flow-recap-card is-${card.kind.toLowerCase()}${stat}${dense}${solo}${side} ${skin === "COAL" ? "is-coal" : ""}`;
}

export type DeliveryReveal = { kind: "scheduled"; date: string; time: string } | { kind: "deferred"; note: string };

function deliveryOf({ delivery_label, delivery_eta, delivery_note }: { delivery_label?: string | null; delivery_eta?: string | null; delivery_note?: string | null }): DeliveryReveal | null {
  const label = (delivery_label || (delivery_eta ? formatDeliveryDate(delivery_eta) : "")).trim();
  if (label) {
    const parts = /^(.*?일)\s+(.+)$/.exec(label);
    return parts ? { kind: "scheduled", date: parts[1], time: parts[2] } : { kind: "scheduled", date: label, time: "" };
  }
  return delivery_note ? { kind: "deferred", note: delivery_note } : null;
}

const verdictOf = (cards: RecapCard[]) => cards.find((card): card is Extract<RecapCard, { kind: "VERDICT" }> => card.kind === "VERDICT");

/** The delivery answer the verdict card already carries, for the gift-verdict card above the deck (#247). */
export function deckDelivery(cards: RecapCard[]): DeliveryReveal | null {
  const verdict = verdictOf(cards);
  return verdict ? deliveryOf(verdict) : null;
}

/** How many good and naughty deed cards the deck holds, with the award on the first card of each side. */
export type DeedTally = { nice: number; naughty: number; topNice: string | null; topNaughty: string | null };
/** Good or naughty, the arrival, and the deed tally printed on the verdict and summary cards. */
export type GiftLine = { gift: boolean; delivery: DeliveryReveal | null; tally?: DeedTally };

export function deedTally(cards: RecapCard[]): DeedTally {
  const deeds = cards.filter(isEvidence);
  const side = (want: RecapSide) => deeds.filter(card => evidenceSide(card) === want);
  const top = (list: EvidenceCard[]) => list.find(card => card.label?.trim())?.label.trim() ?? null;
  return { nice: side("NICE").length, naughty: side("NAUGHTY").length, topNice: top(side("NICE")), topNaughty: top(side("NAUGHTY")) };
}

/**
 * 착한 아이 / 나쁜 아이 and the arrival for one card (owner report 2026-12-15): the card's own gift_eligible and delivery_label first,
 * then the deck's verdict card, then the response's gift_eligible, then the skin. A scheduled arrival only shows for a gift.
 */
export function giftLine(card: RecapCard, recap: Pick<RecapResponse, "cards" | "gift_eligible"> & { skin: string }): GiftLine {
  const verdict = verdictOf(recap.cards);
  const own = card.kind === "VERDICT" || card.kind === "CONCLUSION" ? card.gift_eligible : undefined;
  const gift = typeof own === "boolean" ? own : typeof verdict?.gift_eligible === "boolean" ? verdict.gift_eligible
    : typeof recap.gift_eligible === "boolean" ? recap.gift_eligible : recap.skin === "GIFT";
  const ownDelivery = card.kind === "CONCLUSION" && card.delivery_label ? deliveryOf(card) : card.kind === "VERDICT" ? deliveryOf(card) : null;
  const delivery = ownDelivery ?? deckDelivery(recap.cards);
  return { gift, delivery: delivery?.kind === "scheduled" && !gift ? null : delivery, tally: deedTally(recap.cards) };
}
