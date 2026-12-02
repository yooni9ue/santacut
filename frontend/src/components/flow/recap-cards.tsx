"use client";

import { useEffect, useState, type CSSProperties } from "react";
import { StuckSanta } from "@/components/stuck-santa";
import type { RecapBand, RecapCard, RecapChart, RecapHighlight } from "@/lib/results";

/** Card name for the kicker, the progress buttons and the contents list. Server kickers win. */
export function recapCardName(card: RecapCard) {
  switch (card.kind) {
    case "NUMBERS": return "올해의 숫자";
    case "STAT": return "올해의 기록";
    case "VERDICT": return "최종 판정";
    case "CUTLINE": return "산타컷 표";
    case "REASON": return card.kicker ?? `선물 받는 이유 ${card.ordinal}`;
    case "CUT": return card.kicker ?? `점수 깎인 말 ${card.ordinal}`;
    case "KEEP": return card.kicker ?? "살아남은 말";
    case "PERSONA": return card.kicker;
    case "CONCLUSION": return "결론";
  }
}

/** Server rank text. Older decks without rank_label fall back to the field values; null means still pending. */
function recapRankLabel(card: RecapCard): string | null {
  if (card.rank_label) return card.rank_label;
  if (card.rank == null) return null;
  return card.top_percent == null ? `전국 ${card.rank}등` : `전국 ${card.rank}등 · 상위 ${card.top_percent}%`;
}

function RankText({ card, pending, className }: { card: RecapCard; pending: boolean; className?: string }) {
  const label = recapRankLabel(card);
  if (!label) return <span className={`${className ?? ""} flow-recap-rank-skeleton`} role="img" aria-label="순위 계산 중" />;
  return <span className={`${className ?? ""} ${pending ? "is-pending" : ""}`}>{label}</span>;
}

// Gift cut and band order come from backend GiftVerdict.CUT_HUNDREDTHS (6500) and GiftGrade.
const GIFT_CUT = 65;
const BELOW_CUT_CODES = new Set(["ONE_STEP_SHORT", "OFF_LIST", "COAL"]);
const formatKoreanDay = (value: string) => new Date(value).toLocaleDateString("ko-KR", { timeZone: "Asia/Seoul", month: "long", day: "numeric" });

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
    const match = /\d[\d,]*/.exec(text);
    const target = match ? Number(match[0].replaceAll(",", "")) : NaN;
    if (!animate || !match || !Number.isFinite(target) || target < 10 || prefersReducedMotion()) return;
    const grouped = match[0].includes(",");
    const render = (value: number) => text.slice(0, match.index) + (grouped ? value.toLocaleString("en-US") : String(value)) + text.slice(match.index + match[0].length);
    let frame = 0;
    const start = performance.now() + VALUE_AT * 1000;
    const duration = 900;
    const tick = (now: number) => {
      const progress = Math.min(1, Math.max(0, (now - start) / duration));
      if (progress >= 1) { setShown(null); return; }
      setShown(render(Math.round(target * (1 - (1 - progress) ** 3))));
      frame = requestAnimationFrame(tick);
    };
    frame = requestAnimationFrame(tick);
    return () => { cancelAnimationFrame(frame); setShown(null); };
  }, [text, animate]);
  return <>{animate && shown != null ? shown : text}</>;
}

function BarChart({ chart }: { chart: RecapChart }) {
  const max = Math.max(1, ...chart.values);
  const name = chart.type === "bar24" ? "시간대별 말풍선 막대 그래프" : chart.type === "bar12" ? "달별 말풍선 막대 그래프" : "막대 그래프";
  return <div className={`flow-recap-bars is-${chart.type}`} role="img" aria-label={name}>
    {chart.values.map((value, index) => <i key={index} className={index === chart.highlight ? "is-current" : undefined} style={{ height: `${Math.max(4, (value / max) * 100)}%` }} />)}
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

function RecapQuote({ quote, chip }: { quote: string | null; chip: string | null }) {
  if (!quote) return chip ? <p className="flow-recap-chip is-giant">{chip}</p> : null;
  return <><p className="flow-recap-bubble">{quote}</p>{chip && <p className="flow-recap-chip">{chip}</p>}</>;
}

/** Card body. `live` turns on the reveal timeline; exports and tests pass false and get the final state. */
function RecapContent({ card, pending, live }: { card: RecapCard; pending: boolean; live: boolean }) {
  switch (card.kind) {
    case "NUMBERS": return <>
      <p className="flow-recap-boxcap flow-beat" style={beat(0)}>{card.teaser}</p>
      <div className="flow-recap-burst flow-beat is-pop" style={beat(VALUE_AT)}><strong className={`flow-recap-big ${bigSize(card.big_value)}`}><CountUp text={card.big_value} animate={live} /></strong></div>
      {card.comparison && <p className="flow-recap-boxcap is-accent flow-beat" style={after(0)}>{card.comparison}</p>}
      {card.streak_line && <p className="flow-recap-streak flow-beat" style={after(1)}>{card.streak_line}</p>}
      <p className="flow-recap-aside flow-beat" style={after(2)}>{card.santa_aside}</p>
    </>;
    case "STAT": {
      const reveal = ["COUNT_UP", "SLOT", "FLIP"].includes(card.reveal) ? card.reveal.toLowerCase().replace("_", "-") : "plain";
      return <>
        <p className="flow-recap-boxcap flow-beat" style={beat(0)}>{card.teaser}</p>
        <strong className={`flow-recap-big flow-beat is-${reveal} ${bigSize(card.big_value)}`} style={beat(VALUE_AT)}><CountUp text={card.big_value} animate={live && reveal === "count-up"} /></strong>
        {card.chart && <div className="flow-beat" style={after(0)}><BarChart chart={card.chart} /></div>}
        <p className="flow-recap-caption flow-beat" style={after(1)}>{card.caption}</p>
        {card.comparison && <p className="flow-recap-boxcap is-accent flow-beat" style={after(2)}>{card.comparison}</p>}
        {card.secondary_line && <p className="flow-recap-secondary flow-beat" style={after(3)}>{card.secondary_line}</p>}
        <p className="flow-recap-aside flow-beat" style={after(4)}>{card.santa_aside}</p>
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
        <div className="flow-beat" style={rest(1)}><RankText card={card} pending={pending} className="flow-recap-rank-chip is-big" /></div>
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
      const rank = recapRankLabel(card);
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
    case "PERSONA": return <>
      <h3 className="flow-recap-persona">{card.title}</h3>
      {card.persona_line && <p className="flow-recap-persona-line">{card.persona_line}</p>}
      {(card.traits.length > 0 || card.hero_chip_text) && <ul className="flow-recap-traits" aria-label="특징">
        {card.traits.map((trait, index) => <li key={`${trait}-${index}`}>{trait}</li>)}
        {card.hero_chip_text && <li className="is-hero">{card.hero_chip_text}</li>}
      </ul>}
      <p className="flow-recap-archetype"><span>산타 유형</span><b>{card.archetype_name}</b>{card.type_percent != null && <em>이 유형 {card.type_percent}%</em>}</p>
      {card.hero_quote && <p className="flow-recap-bubble">{card.hero_quote}</p>}
    </>;
    case "CONCLUSION": return <>
      <h3 className="flow-recap-band">{card.grade}</h3>
      <p className="flow-recap-title">{card.title} · {card.archetype_name}</p>
      <RankText card={card} pending={pending} className="flow-recap-rank-chip" />
      {card.hero_quote && <p className="flow-recap-bubble">{card.hero_quote}</p>}
      <Highlights items={card.highlights ?? []} />
      <p className="flow-recap-line">{card.final_line}</p>
      <div className="flow-recap-chips"><span>{card.score_text}점</span><span>컷 {card.cut_distance}</span>{card.type_percent != null && <span>이 유형 {card.type_percent}%</span>}{card.hero_chip_text && <span>{card.hero_chip_text}</span>}</div>
      {card.santa_memo && <p className="flow-recap-memo">{card.santa_memo}</p>}<p className="flow-recap-friend">{card.friend_call}</p>
      <p className="flow-recap-hashtags">#산타컷 #{card.band_tag}</p>
    </>;
    default: return null;
  }
}


export function RecapFace({ card, skin, pending, live = false }: { card: RecapCard; skin: string; pending: boolean; live?: boolean }) {
  return <>
    <div className="flow-recap-card-top"><span>산타컷</span><RankText card={card} pending={pending} /></div>
    <p className="flow-recap-kicker">{recapCardName(card)}</p>
    <div className="flow-recap-copy"><RecapContent card={card} pending={pending} live={live} /></div>
    {card.kind !== "CUTLINE" && <div className="flow-recap-art" aria-hidden="true"><StuckSanta freed={skin === "GIFT"} /></div>}
    <p className="flow-recap-card-bottom">SANTA CUT · CHRISTMAS 2026</p>
  </>;
}

/** Cards that play a reveal timeline; the rest render in their final state right away. */
export const STAGED_KINDS = new Set(["NUMBERS", "STAT", "VERDICT"]);

/** Article classes shared by the live card and the export copy so both paint the same skin. */
export function recapCardClass(card: RecapCard, skin: string) {
  const stat = card.kind === "STAT" ? ` is-stat-${card.stat.toLowerCase().replace(/[^a-z0-9-]/g, "")}` : "";
  return `flow-recap-card is-${card.kind.toLowerCase()}${stat} ${skin === "COAL" ? "is-coal" : ""}`;
}
