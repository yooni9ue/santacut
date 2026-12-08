"use client";

import { useEffect, useState, type CSSProperties } from "react";
import { StuckSanta } from "@/components/stuck-santa";
import type { RecapBand, RecapCard, RecapChart, RecapHighlight } from "@/lib/results";

/** Kicker printed on the card. Server kickers win; a missing one falls back to a generic name. */
export function recapCardName(card: RecapCard) {
  switch (card.kind) {
    case "NUMBERS": return "올해의 숫자";
    case "STAT": return "올해의 기록";
    case "VERDICT": return "최종 판정";
    case "CUTLINE": return "산타컷 표";
    case "REASON":
    case "CUT":
    case "KEEP": return card.kicker || "산타 픽";
    case "PERSONA": return card.kicker || "올해의 캐릭터";
    case "CONCLUSION": return "결론";
  }
}

/** Name for the progress buttons and the contents list; record cards add their teaser so they read apart. */
export function recapListName(card: RecapCard) {
  const name = recapCardName(card);
  const teaser = card.kind === "STAT" ? card.teaser?.replace(/[….]+$/, "").trim() : "";
  return teaser ? `${name} · ${teaser}` : name;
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
const formatKoreanDay = (value: string) => new Date(value).toLocaleDateString("ko-KR", { timeZone: "Asia/Seoul", month: "long", day: "numeric" });

export type DeliveryReveal = { kind: "scheduled"; date: string; time: string } | { kind: "deferred"; note: string };

/** The last card borrows the already-computed delivery answer from the verdict card. */
export function deckDelivery(cards: RecapCard[]): DeliveryReveal | null {
  const verdict = cards.find((card): card is Extract<RecapCard, { kind: "VERDICT" }> => card.kind === "VERDICT");
  if (!verdict) return null;
  const label = verdict.delivery_label || (verdict.delivery_eta ? new Date(verdict.delivery_eta).toLocaleString("ko-KR", {
    timeZone: "Asia/Seoul", month: "long", day: "numeric", hour: "numeric", minute: "2-digit",
  }) : "");
  if (label) {
    const parts = /^(.*?일)\s+(.+)$/.exec(label.trim());
    return { kind: "scheduled", date: parts?.[1] ?? "선물 도착 예정", time: parts?.[2] ?? label };
  }
  return verdict.delivery_note ? { kind: "deferred", note: verdict.delivery_note } : null;
}

// Big values are up to 10 characters (emoji count as one); longer ones step down so they stay on one or two lines.
const bigSize = (value: string) => { const length = Array.from(value).length; return length > 8 ? "is-long" : length > 5 ? "is-medium" : ""; };

/** Reveal timeline in seconds: teaser first, the big value about 1.2s later, then the rest in order. */
const VALUE_AT = 1.2;
const beat = (seconds: number) => ({ "--beat": `${seconds}s` }) as CSSProperties;
const after = (step: number) => beat(VALUE_AT + 0.6 + step * 0.25);

function prefersReducedMotion() {
  return typeof window === "undefined" || typeof window.matchMedia !== "function" || window.matchMedia("(prefers-reduced-motion: reduce)").matches;
}

/**
 * Counts the first number in the server text up from zero, then settles on the exact server text.
 * The first render and every static render (export, reduced motion, tap-to-skip) is the final text.
 */
function CountUp({ text, animate }: { text: string; animate: boolean }) {
  const [shown, setShown] = useState<string | null>(null);
  useEffect(() => {
    const match = /\d[\d,]*(?:\.(\d+))?/.exec(text);
    const target = match ? Number(match[0].replaceAll(",", "")) : NaN;
    if (!animate || !match || !Number.isFinite(target) || target < 10 || prefersReducedMotion()) return;
    const decimals = match[1]?.length ?? 0;
    const format = new Intl.NumberFormat("en-US", { useGrouping: match[0].includes(","), minimumFractionDigits: decimals, maximumFractionDigits: decimals });
    const render = (value: number) => text.slice(0, match.index) + format.format(value) + text.slice(match.index + match[0].length);
    let frame = 0;
    const start = performance.now() + VALUE_AT * 1000;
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
  }, [text, animate]);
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

function MiniBands({ bands, scoreText, cut }: { bands: RecapBand[]; scoreText: string; cut: number }) {
  const cutPosition = bands.findIndex(band => BELOW_CUT_CODES.has(band.code));
  return <ol className="flow-recap-minibands" aria-label="산타컷 구간표">{bands.map((band, index) => <li key={band.code} className={`${band.current ? "is-current" : ""} ${index === cutPosition ? "is-below-cut" : ""}`} aria-current={band.current ? "true" : undefined}>
    {index === cutPosition && <small>선물 컷 {cut}</small>}
    <span>{band.label}</span><b>{band.range}</b>{band.current && <em>나 {scoreText}점</em>}
  </li>)}</ol>;
}

function Highlights({ items }: { items: RecapHighlight[] }) {
  if (items.length === 0) return null;
  return <dl className={`flow-recap-highlights ${items.length > 4 ? "is-dense" : ""}`} aria-label="올해 요약">{items.map((item, index) => <div key={`${item.label}-${index}`}><dt>{item.label}</dt><dd>{item.value}</dd></div>)}</dl>;
}

function DeliveryArt() {
  return <svg className="flow-arrival-gift" viewBox="0 0 112 112" fill="none" aria-hidden="true">
    <circle cx="56" cy="56" r="50" fill="#FFE5A7" />
    <path d="M56 3v10M56 99v10M3 56h10M99 56h10M18 18l7 7M87 87l7 7M94 18l-7 7M25 87l-7 7" stroke="#C93429" strokeWidth="2.5" strokeLinecap="round" />
    <path d="M22 52h68v40H22z" fill="#C93429" stroke="#31231D" strokeWidth="2.5" strokeLinejoin="round" />
    <path d="M18 43h76v14H18z" fill="#E54B3E" stroke="#31231D" strokeWidth="2.5" strokeLinejoin="round" />
    <path d="M51 43h10v49H51z" fill="#FFF3CD" stroke="#31231D" strokeWidth="2" />
    <path d="M56 42c-15-2-24-7-24-15 0-5 4-8 8-8 10 0 16 15 16 23Zm0 0c15-2 24-7 24-15 0-5-4-8-8-8-10 0-16 15-16 23Z" fill="#FFF3CD" stroke="#31231D" strokeWidth="2.5" strokeLinejoin="round" />
  </svg>;
}

function ArrivalReveal({ delivery }: { delivery: DeliveryReveal }) {
  return <div className={`flow-arrival-panel ${delivery.kind === "deferred" ? "is-deferred" : ""}`}>
    <span className="flow-arrival-drumroll" aria-hidden="true">두구두구<span>•••</span></span>
    <span className="flow-arrival-ta-da" aria-hidden="true">{delivery.kind === "scheduled" ? "짠!" : "내년에!"}</span>
    <div className="flow-arrival-answer">
      <span className="flow-arrival-label">{delivery.kind === "scheduled" ? "SANTA DELIVERY · 선물 도착 예정" : "SANTA DELIVERY · 산타의 안내"}</span>
      {delivery.kind === "scheduled" ? <><span className="flow-arrival-date">{delivery.date}</span><strong className="flow-arrival-time">{delivery.time}</strong><span className="flow-arrival-caption">굴뚝 도착 · 산타 썰매 배차 완료</span></>
        : <strong className="flow-arrival-note">{delivery.note}</strong>}
    </div>
    <DeliveryArt />
  </div>;
}

/** Supporting facts under the big value: a dense dot list that fills the lower half of the card. */
function Details({ items, step }: { items?: string[]; step: number }) {
  const facts = (items ?? []).filter(Boolean);
  if (facts.length === 0) return null;
  return <ul className="flow-recap-details flow-beat" style={after(step)} aria-label="보조 기록">{facts.map((fact, index) => <li key={`${fact}-${index}`}>{fact}</li>)}</ul>;
}

/** Catchphrase TOP 5 in the style of a music recap chart. The count (last word) sits on the right. */
function Ranking({ items, step }: { items?: string[]; step: number }) {
  const rows = (items ?? []).filter(Boolean).slice(0, 5);
  if (rows.length === 0) return null;
  return <ol className="flow-recap-ranking flow-beat" style={after(step)} aria-label="입버릇 TOP 5">{rows.map((row, index) => {
    const split = /^(.*\S)\s+(\S*\d\S*)$/.exec(row);
    return <li key={`${row}-${index}`} className={index === 0 ? "is-top" : undefined}>
      <b aria-hidden="true">{index + 1}</b>{split ? <><span>{split[1]}</span><em>{split[2]}</em></> : <span>{row}</span>}
    </li>;
  })}</ol>;
}

function RecapQuote({ quote, chip }: { quote: string | null; chip: string | null }) {
  if (!quote) return chip ? <p className="flow-recap-chip is-giant">{chip}</p> : null;
  return <><p className="flow-recap-bubble">{quote}</p>{chip && <p className="flow-recap-chip">{chip}</p>}</>;
}

/** Card body. `live` turns on the reveal timeline; exports and tests pass false and get the final state. */
function RecapContent({ card, rank, pending, live, delivery }: { card: RecapCard; rank: string | null; pending: boolean; live: boolean; delivery?: DeliveryReveal | null }) {
  switch (card.kind) {
    case "NUMBERS": return <>
      <p className="flow-recap-boxcap flow-beat" style={beat(0)}>{card.teaser}</p>
      <div className="flow-recap-burst flow-beat is-pop" style={beat(VALUE_AT)}><strong className={`flow-recap-big ${bigSize(card.big_value)}`}><CountUp text={card.big_value} animate={live} /></strong></div>
      {card.comparison && <p className="flow-recap-boxcap is-accent flow-beat" style={after(0)}>{card.comparison}</p>}
      {card.streak_line && <p className="flow-recap-streak flow-beat" style={after(1)}>{card.streak_line}</p>}
      <Details items={card.details} step={2} />
      <p className="flow-recap-aside flow-beat" style={after(3)}>{card.santa_aside}</p>
    </>;
    case "STAT": {
      const reveal = card.reveal === "COUNT_UP" ? "count-up" : card.reveal === "SLOT" ? "slot" : card.reveal === "FLIP" ? "flip" : "plain";
      return <>
        <p className="flow-recap-boxcap flow-beat" style={beat(0)}>{card.teaser}</p>
        <strong className={`flow-recap-big flow-beat is-${reveal} ${bigSize(card.big_value)}`} style={beat(VALUE_AT)}><CountUp text={card.big_value} animate={live && reveal === "count-up"} /></strong>
        {card.chart && <div className="flow-beat" style={after(0)}><BarChart chart={card.chart} /></div>}
        <Ranking items={card.ranking} step={0} />
        <p className="flow-recap-caption flow-beat" style={after(1)}>{card.caption}</p>
        {card.comparison && <p className="flow-recap-boxcap is-accent flow-beat" style={after(2)}>{card.comparison}</p>}
        {card.secondary_line && <p className="flow-recap-secondary flow-beat" style={after(3)}>{card.secondary_line}</p>}
        <Details items={card.details} step={4} />
        <p className="flow-recap-aside flow-beat" style={after(5)}>{card.santa_aside}</p>
      </>;
    }
    case "VERDICT": {
      const valueAt = card.teaser ? 1 : 0;
      const rest = (step: number) => beat(valueAt + 0.5 + step * 0.2);
      return <>
        {card.teaser && <p className="flow-recap-teaser flow-beat" style={beat(0)}>{card.teaser}</p>}
        <div className="flow-recap-verdict flow-beat is-pop" style={beat(valueAt)}>
          <h3 className="flow-recap-hero">{card.verdict}</h3>
          {card.stamp && <span className="flow-recap-stamp">{card.stamp}</span>}
        </div>
        <p className="flow-recap-grade flow-beat" style={rest(0)}>{card.grade}</p>
        <div className="flow-beat" style={rest(1)}><RankText label={rank} pending={pending} className="flow-recap-rank-chip is-big" /></div>
        <p className="flow-recap-line flow-beat" style={rest(2)}>{card.verdict_line}</p>
        <div className="flow-recap-chips flow-beat" style={rest(3)}><span>{card.score_text}점</span><span>컷 {card.cut_distance}</span></div>
        {card.delivery_label ? <p className="flow-recap-delivery flow-beat" style={rest(3)}><b>{card.delivery_label} 굴뚝 도착</b><span>산타 썰매 배차 완료</span></p>
          : card.delivery_note ? <p className="flow-recap-delivery flow-beat" style={rest(3)}><b>{card.delivery_note}</b></p>
            : card.delivery_eta && <p className="flow-recap-delivery flow-beat" style={rest(3)}><b>선물 도착 {formatKoreanDay(card.delivery_eta)}</b></p>}
        {card.bands && card.bands.length > 0 && <div className="flow-beat" style={rest(4)}><MiniBands bands={card.bands} scoreText={card.score_text} cut={card.cut} /></div>}
      </>;
    }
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
    case "KEEP": return <>
      {card.dim_tag && <span className="flow-recap-tag">{card.dim_tag}</span>}
      <RecapQuote quote={card.quote} chip={card.chip_text} />
      {card.chip_note && <p className="flow-recap-chip-note">{card.chip_note}</p>}
      <h3 className="flow-recap-label">{card.label}</h3>
      <p className="flow-recap-line">{card.line}</p>
    </>;
    case "PERSONA": {
      const traits = card.traits ?? [];
      return <>
      <h3 className="flow-recap-persona">{card.title}</h3>
      {card.persona_line && <p className="flow-recap-persona-line">{card.persona_line}</p>}
      {(traits.length > 0 || card.hero_chip_text) && <ul className="flow-recap-traits" aria-label="특징">
        {traits.map((trait, index) => <li key={`${trait}-${index}`}>{trait}</li>)}
        {card.hero_chip_text && <li className="is-hero">{card.hero_chip_text}</li>}
      </ul>}
      <p className="flow-recap-archetype"><span>산타 유형</span><b>{card.archetype_name}</b>{card.type_percent != null && <em>이 유형 {card.type_percent}%</em>}</p>
      {card.hero_quote && <p className="flow-recap-bubble">{card.hero_quote}</p>}
    </>;
    }
    case "CONCLUSION": return <>
      <h3 className="flow-recap-band">{card.grade}</h3>
      <p className="flow-recap-title">{card.title} · {card.archetype_name}</p>
      <RankText label={rank} pending={pending} className="flow-recap-rank-chip" />
      {card.hero_quote && <p className="flow-recap-bubble">{card.hero_quote}</p>}
      <Highlights items={card.highlights ?? []} />
      <p className="flow-recap-line">{card.final_line}</p>
      {!delivery && <div className="flow-recap-chips"><span>{card.score_text}점</span><span>컷 {card.cut_distance}</span>{card.type_percent != null && <span>이 유형 {card.type_percent}%</span>}{card.hero_chip_text && <span>{card.hero_chip_text}</span>}</div>}
      {!delivery && card.santa_memo && <p className="flow-recap-memo">{card.santa_memo}</p>}{!delivery && <p className="flow-recap-friend">{card.friend_call}</p>}
      <p className="flow-recap-hashtags">#산타컷 #{card.band_tag}</p>
    </>;
    default: return null;
  }
}

export function RecapFace({ card, deckRank, skin, pending, delivery, live = false }: { card: RecapCard; deckRank: string | null; skin: string; pending: boolean; delivery?: DeliveryReveal | null; live?: boolean }) {
  const rank = card.rank_label || deckRank;
  return <>
    <div className="flow-recap-card-top"><span>산타컷</span><RankText label={rank} pending={pending} /></div>
    <p className="flow-recap-kicker">{recapCardName(card)}</p>
    <div className="flow-recap-copy"><RecapContent card={card} rank={rank} pending={pending} live={live} delivery={delivery} /></div>
    {card.kind === "CONCLUSION" && delivery ? <div className="flow-recap-art is-arrival"><ArrivalReveal delivery={delivery} /></div>
      : card.kind !== "CUTLINE" && <div className="flow-recap-art" aria-hidden="true"><StuckSanta freed={skin === "GIFT"} /></div>}
    <p className="flow-recap-card-bottom">SANTA CUT · CHRISTMAS 2026</p>
  </>;
}

/** Cards that play a reveal timeline; the rest render in their final state right away. */
export const STAGED_KINDS = new Set(["NUMBERS", "STAT", "VERDICT", "CONCLUSION"]);

/** Article classes shared by the live card and the export copy so both paint the same skin. */
export function recapCardClass(card: RecapCard, skin: string) {
  const stat = card.kind === "STAT" ? ` is-stat-${String(card.stat ?? "").toLowerCase().replace(/[^a-z0-9-]/g, "")}` : "";
  const dense = (card.kind === "STAT" && ((card.ranking?.length ?? 0) > 0 || (card.details?.length ?? 0) > 1)) || (card.kind === "NUMBERS" && (card.details?.length ?? 0) > 1) ? " is-dense" : "";
  return `flow-recap-card is-${card.kind.toLowerCase()}${stat}${dense} ${skin === "COAL" ? "is-coal" : ""}`;
}
