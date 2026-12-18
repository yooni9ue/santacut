"use client";

import type { CSSProperties } from "react";
import { sentAtLabel, type JudgmentCard, type JudgmentKind, type RecapTone } from "@/lib/results";
import { SideMark } from "./recap-cards";

/**
 * Judgment deck v3 (docs/design/recap-judgment-deck.md): Santa rules whether you were good enough for a gift (착한 아이) or not (나쁜 아이),
 * and every card is evidence. One card holds one big number and one line. Missing parts are hidden; nothing prints "null" or "undefined".
 */

/** How the viewer wants the share cards drawn: partner labels hidden, quotes hidden. */
export type JudgmentShareOptions = { maskNames: boolean; hideQuotes: boolean };

const KIND_NAME: Record<JudgmentKind, string> = {
  JUDGMENT: "산타의 판정", NICE_TOP: "착한 짓 1위", NAUGHTY_TOP: "나쁜 짓 1위", SCORE_BREAKDOWN: "점수 계산서", ROOM_TITLES: "방 안 칭호",
  SCENE_OF_YEAR: "올해의 장면", ACTIVITY: "올해의 활동", RELATION: "올해의 단짝", GIFT_SENTENCE: "최종 선고", SHARE_SUMMARY: "판결 요약", GROUP_TABLE: "우리 방 판결표",
};
export function judgmentCardName(card: JudgmentCard, deck: JudgmentCard[] = []): string {
  if (card.kind !== "NICE_TOP" && card.kind !== "NAUGHTY_TOP") return KIND_NAME[card.kind];
  const at = deck.indexOf(card);
  if (at < 0) return KIND_NAME[card.kind];
  const ordinal = deck.slice(0, at + 1).filter(item => item.kind === card.kind).length;
  return `${card.kind === "NICE_TOP" ? "착한 짓" : "나쁜 짓"} ${ordinal}위`;
}
/** Cards that carry the share toggles (이름 가리기, 인용문 숨기기). */
export const isShareCard = (card: JudgmentCard) => card.kind === "SHARE_SUMMARY" || card.kind === "GROUP_TABLE";

/** Server text, trimmed; empty text and stray "null" / "undefined" words count as missing. */
export function text(value: unknown): string | null {
  if (typeof value === "number") return Number.isFinite(value) ? String(value) : null;
  if (typeof value !== "string") return null;
  const trimmed = value.trim();
  return trimmed && trimmed !== "null" && trimmed !== "undefined" ? trimmed : null;
}
const count = (value: unknown) => typeof value === "number" && Number.isFinite(value) ? value.toLocaleString("ko-KR") : null;
/** The chosen tone of a field the server writes twice (`line_mild` / `line_spicy`), else the other tone, else the plain field. */
export function toned(card: JudgmentCard, field: "type_line" | "line" | "sentence_line", tone: RecapTone): string | null {
  const values = card as unknown as Record<string, unknown>;
  return text(values[`${field}_${tone}`]) ?? text(values[field]) ?? text(values[`${field}_${tone === "mild" ? "spicy" : "mild"}`]);
}
/** "+7.40" from the server; a bare number gets its sign so the distance reads both ways. */
function distance(value: unknown) {
  if (typeof value === "number" && Number.isFinite(value)) return `${value >= 0 ? "+" : ""}${value.toFixed(2)}`;
  return text(value);
}
/** Masked speaker label: the uploader is always 나, everyone else becomes ○○ when names are hidden. */
function speakerLabel(speaker: unknown, mask: boolean, self = false) {
  const label = text(speaker);
  if (self || label === "본인") return mask ? "나" : label ?? "나";
  return mask ? "○○" : label;
}
const beat = (seconds: number) => ({ "--beat": `${seconds}s` }) as CSSProperties;
const weightPercent = (weight: number, weightSum: number | null | undefined) =>
  weightSum && weightSum > 0 && weightSum !== 100 ? Number(((weight * 100) / weightSum).toFixed(1)) : weight;
const bigSize = (value: string) => { const length = Array.from(value).length; return length > 8 ? "is-long" : length > 5 ? "is-medium" : ""; };
const giftOf = (card: { gift_eligible?: boolean | null; verdict_word?: string | null }) =>
  typeof card.gift_eligible === "boolean" ? card.gift_eligible : text(card.verdict_word) !== "나쁜 아이";

function Big({ value, unit, at = 0.4, className = "" }: { value: string | null; unit?: string; at?: number; className?: string }) {
  if (!value) return null;
  return <p className={`flow-judge-big flow-beat is-pop ${bigSize(value)} ${className}`} style={beat(at)}><b>{value}</b>{unit && <span>{unit}</span>}</p>;
}
function Line({ value, at = 1 }: { value: string | null; at?: number }) {
  return value ? <p className="flow-judge-line flow-beat" style={beat(at)}>{value}</p> : null;
}
/** Quote bubble with its real date and masked speaker; the quote is hidden on request. */
function Quote({ quote, speaker, sentAt, options, at }: { quote: unknown; speaker: unknown; sentAt: unknown; options: JudgmentShareOptions; at: number }) {
  const body = text(quote);
  if (!body || options.hideQuotes) return null;
  const who = speakerLabel(speaker, options.maskNames);
  const when = sentAtLabel(text(sentAt));
  return <figure className="flow-judge-quote flow-beat is-rise" style={beat(at)}>
    <blockquote>{body}</blockquote>
    {(who || when) && <figcaption>{who && <span>{who}</span>}{when && <time dateTime={text(sentAt) ?? undefined}>{when}</time>}</figcaption>}
  </figure>;
}

function Bars({ values, highlight, name, className }: { values: number[]; highlight: number; name: string; className: string }) {
  const max = Math.max(1, ...values);
  return <div className={`flow-judge-bars ${className}`} role="img" aria-label={name}>
    {values.map((value, index) => <i key={index} className={index === highlight ? "is-current" : undefined} style={{ height: `${Math.max(6, (value / max) * 100)}%` }} />)}
  </div>;
}

function CoalStamp({ gift }: { gift: boolean }) {
  return <span className={`flow-judge-stamp is-${gift ? "gift" : "coal"}`}>{gift ? "선물 명단 등재" : "석탄 배송 확정"}</span>;
}

function Body({ card, tone, options, deck }: { card: JudgmentCard; tone: RecapTone; options: JudgmentShareOptions; deck: JudgmentCard[] }) {
  switch (card.kind) {
    case "JUDGMENT": {
      const gift = giftOf(card);
      const word = text(card.verdict_word) ?? (gift ? "착한 아이" : "나쁜 아이");
      const gap = text(card.cut_distance_text) ?? distance(card.cut_distance);
      const cut = count(card.cut);
      return <>
        <p className="flow-judge-eyebrow flow-beat" style={beat(0)}>산타가 올해 대화를 다 읽고 내린 결론</p>
        <div className={`flow-judge-verdict is-${gift ? "gift" : "coal"} flow-beat is-pop`} style={beat(0.3)}>
          <h3>{word}</h3><CoalStamp gift={gift} />
        </div>
        {text(card.type_title) && <p className="flow-judge-type flow-beat" style={beat(0.7)}><span>유형</span><b>{text(card.type_title)}</b></p>}
        <Big value={text(card.score_text)} unit="점" at={0.9} />
        {(cut || gap) && <p className="flow-judge-chip flow-beat" style={beat(1.1)}>{cut && `선물 컷 ${cut}`}{cut && gap && " · "}{gap}</p>}
        <Line value={toned(card, "type_line", tone)} at={1.3} />
        {text(card.rank_label) && <p className="flow-judge-small flow-beat" style={beat(1.5)}>{text(card.rank_label)}</p>}
      </>;
    }
    case "NICE_TOP":
    case "NAUGHTY_TOP": return <>
      {text(card.label) && <h3 className="flow-judge-title flow-beat" style={beat(0.1)}>{text(card.label)}</h3>}
      {/* Why it counts as a good or bad deed, right under the title (owner rule 2026-12-18 "이유 필수"); old shared links without it hide the row. */}
      {text(card.reason) && <p className="flow-judge-reason flow-beat" style={beat(0.2)}><span>이유</span>{text(card.reason)}</p>}
      <Big value={text(card.chip_text)} at={0.4} />
      <Quote quote={card.quote} speaker={card.speaker} sentAt={card.sent_at} options={options} at={0.8} />
      <Line value={toned(card, "line", tone)} at={1.2} />
    </>;
    case "SCORE_BREAKDOWN": {
      const items = (card.items ?? []).filter(item => text(item?.name));
      const excluded = (card.excluded ?? []).filter(item => text(item?.name));
      const gap = distance(card.cut_distance);
      const total = typeof card.total === "number" && Number.isFinite(card.total) ? card.total.toFixed(2) : text(card.score_text);
      return <>
        <Big value={total} unit="점" at={0.2} />
        {gap && <p className="flow-judge-line flow-beat" style={beat(0.6)}>선물 컷 {count(card.cut) ?? 65}점과 {gap}점 차이</p>}
        {items.length > 0 && <ol className="flow-judge-ledger flow-beat" style={beat(0.9)} aria-label="점수 항목">{items.map((item, index) => <li key={`${item.name}-${index}`}>
          <span>{item.name}</span><em>{item.score} × {weightPercent(item.weight, card.weight_sum)}%</em><b>{typeof item.contribution === "number" ? item.contribution.toFixed(2) : item.contribution}</b>
        </li>)}</ol>}
        {excluded.length > 0 && <p className="flow-judge-small flow-beat" style={beat(1.1)}>{excluded.map(item => `${item.name} 제외${text(item.reason) ? `(${text(item.reason)})` : ""}`).join(" · ")}</p>}
        {text(card.formula) && <p className="flow-judge-formula flow-beat" style={beat(1.2)}>{text(card.formula)}</p>}
      </>;
    }
    case "ROOM_TITLES": {
      const titles = (card.titles ?? []).filter(item => text(item?.title));
      const head = titles.find(item => item.title === text(card.headline)) ?? titles[0];
      const headline = text(card.headline) ?? (head ? text(head.title) : null);
      const rest = titles.filter(item => item !== head);
      return <>
        <p className="flow-judge-eyebrow flow-beat" style={beat(0)}>이 방에서만 비교했어요</p>
        {headline && <h3 className="flow-judge-title is-big flow-beat is-pop" style={beat(0.3)}>{headline}</h3>}
        {head && count(head.rank) && count(head.of) && <Big value={`${head.rank}등`} unit={`/ ${head.of}명`} at={0.6} />}
        {head && text(head.value_text) && <Line value={text(head.value_text)} at={0.9} />}
        {rest.length > 0 && <ul className="flow-judge-tags flow-beat" style={beat(1.2)} aria-label="다른 칭호">{rest.map((item, index) => <li key={`${item.title}-${index}`}>{item.title}{count(item.rank) && count(item.of) ? ` ${item.rank}/${item.of}` : ""}</li>)}</ul>}
      </>;
    }
    case "SCENE_OF_YEAR": {
      const day = sentAtLabel(text(card.date) ? `${text(card.date)} 00:00` : null)?.replace(/ 00:00$/, "") ?? null;
      const lines = options.hideQuotes ? [] : (card.lines ?? []).filter(line => text(line?.text)).slice(0, 6);
      const messages = count(card.message_count);
      return <>
        {day && <p className="flow-judge-eyebrow flow-beat" style={beat(0)}>{day}</p>}
        <Big value={messages} unit="개" at={0.3} />
        {messages && <p className="flow-judge-small flow-beat" style={beat(0.5)}>그날 하루 오간 메시지</p>}
        {lines.length > 0 && <ol className="flow-judge-dialogue flow-beat" style={beat(0.8)} aria-label="그날 대화">{lines.map((line, index) => {
          const who = speakerLabel(line.speaker, options.maskNames);
          return <li key={index} className={text(line.speaker) === "본인" ? "is-self" : undefined}>{who && <span>{who}</span>}<p>{text(line.text)}</p></li>;
        })}</ol>}
        <Line value={toned(card, "line", tone)} at={1.2} />
      </>;
    }
    case "ACTIVITY": {
      const months = (card.months ?? []).filter(item => Number.isFinite(item?.count));
      const hours = (card.hours ?? []).filter(item => Number.isFinite(item?.count));
      const peak = (list: Array<{ count: number }>) => list.reduce((best, item, index) => item.count > list[best].count ? index : best, 0);
      return <>
        <Big value={text(card.big_value)} at={0.2} />
        <Line value={text(card.big_label)} at={0.6} />
        {months.length > 0 && <div className="flow-judge-chart flow-beat" style={beat(0.9)}><span>달별</span><Bars values={months.map(item => item.count)} highlight={peak(months)} name="달별 메시지 막대 그래프" className="is-months" /></div>}
        {hours.length > 0 && <div className="flow-judge-chart flow-beat" style={beat(1.1)}><span>시간대별</span><Bars values={hours.map(item => item.count)} highlight={peak(hours)} name="시간대별 메시지 막대 그래프" className="is-hours" /></div>}
      </>;
    }
    case "RELATION": {
      const partner = speakerLabel(card.partner, options.maskNames);
      const reply = count(card.median_reply_minutes);
      return <>
        {partner && <p className="flow-judge-eyebrow flow-beat" style={beat(0)}>가장 많이 주고받은 상대 <b>{partner}</b></p>}
        <Big value={count(card.exchange_count)} unit="번" at={0.3} />
        {reply && <p className="flow-judge-chip flow-beat" style={beat(0.7)}>답장까지 보통 {reply}분</p>}
        <Line value={toned(card, "line", tone)} at={1} />
      </>;
    }
    case "GIFT_SENTENCE": {
      const gift = giftOf(card);
      const name = text(card.gift_name) ?? (gift ? null : "석탄");
      const delivery = text(card.delivery_label);
      return <>
        <p className="flow-judge-eyebrow flow-beat" style={beat(0)}>산타 법정 · 선고</p>
        <p className="flow-judge-small flow-beat" style={beat(0.4)}>위 증거를 모두 살펴 본인에게 다음과 같이 선고한다</p>
        {name && <h3 className={`flow-judge-sentence is-${gift ? "gift" : "coal"} flow-beat is-pop`} style={beat(0.9)}>{name}</h3>}
        {delivery && <p className="flow-judge-delivery flow-beat" style={beat(1.3)}><span>{gift ? "도착" : "배송"}</span><b>{delivery}</b></p>}
        <Line value={toned(card, "sentence_line", tone)} at={1.6} />
        <p className="flow-judge-gavel flow-beat" style={beat(1.9)} aria-hidden="true">탕 탕 탕</p>
      </>;
    }
    case "SHARE_SUMMARY": {
      const gift = text(card.verdict_word) !== "나쁜 아이";
      const nice = text(card.nice_label);
      const naughty = text(card.naughty_label);
      // The deck's own NICE_TOP / NAUGHTY_TOP quotes ride along under the labels; 인용문 숨기기 drops them.
      const quoteOf = (kind: "NICE_TOP" | "NAUGHTY_TOP") => {
        const top = deck.find(item => item.kind === kind);
        return !options.hideQuotes && top && (top.kind === "NICE_TOP" || top.kind === "NAUGHTY_TOP") ? text(top.quote) : null;
      };
      const niceQuote = quoteOf("NICE_TOP");
      const naughtyQuote = quoteOf("NAUGHTY_TOP");
      return <>
        <div className={`flow-judge-verdict is-${gift ? "gift" : "coal"} is-poster`}><h3>{text(card.verdict_word) ?? (gift ? "착한 아이" : "나쁜 아이")}</h3><CoalStamp gift={gift} /></div>
        <Big value={text(card.score_text)} unit="점" at={0} />
        {text(card.type_title) && <p className="flow-judge-type"><span>유형</span><b>{text(card.type_title)}</b></p>}
        {text(card.headline_title) && <p className="flow-judge-line">방 안 칭호 · {text(card.headline_title)}</p>}
        {(nice || naughty) && <dl className="flow-judge-sides">
          {nice && <div className="is-nice"><dt><SideMark side="NICE" />착한 짓</dt><dd>{nice}{niceQuote && <q>{niceQuote}</q>}</dd></div>}
          {naughty && <div className="is-naughty"><dt><SideMark side="NAUGHTY" />나쁜 짓</dt><dd>{naughty}{naughtyQuote && <q>{naughtyQuote}</q>}</dd></div>}
        </dl>}
        {text(card.delivery_label) && <p className="flow-judge-delivery"><span>{gift ? "선물 도착" : "석탄 도착"}</span><b>{text(card.delivery_label)}</b></p>}
      </>;
    }
    case "GROUP_TABLE": {
      const rows = (card.rows ?? []).filter(row => text(row?.speaker) || row?.is_self);
      return <>
        <Big value={rows.length > 0 ? String(rows.length) : null} unit="명의 판결" at={0} />
        {rows.length > 0 && <table className="flow-judge-table"><thead><tr><th scope="col">누구</th><th scope="col">판정</th><th scope="col">점수</th></tr></thead><tbody>
          {rows.map((row, index) => <tr key={index} className={`${row.is_self ? "is-self" : ""} ${text(row.verdict_word) === "나쁜 아이" ? "is-coal" : "is-gift"}`}>
            <th scope="row">{speakerLabel(row.speaker, options.maskNames, Boolean(row.is_self))}{text(row.type_title) && <small>{text(row.type_title)}</small>}</th>
            <td>{text(row.verdict_word) ?? ""}</td><td>{text(row.score_text) ?? ""}</td>
          </tr>)}
        </tbody></table>}
        {text(card.basis) && <p className="flow-judge-formula">{text(card.basis)}</p>}
      </>;
    }
    default: return null;
  }
}

/** One judgment card face, always drawn in its final state (the deck has no reveal motion). */
export function JudgmentFace({ card, tone, options, deck = [] }: { card: JudgmentCard; tone: RecapTone; options: JudgmentShareOptions; deck?: JudgmentCard[] }) {
  const side = card.kind === "NICE_TOP" ? "NICE" : card.kind === "NAUGHTY_TOP" ? "NAUGHTY" : null;
  return <>
    <div className="flow-recap-card-top"><span>산타컷</span><span>{card.kind === "SHARE_SUMMARY" || card.kind === "GROUP_TABLE" ? "santacut.me ✳" : "산타 심판 2026"}</span></div>
    {side ? <p className={`flow-recap-kicker flow-recap-side is-${side.toLowerCase()}`}><SideMark side={side} /><span>{judgmentCardName(card, deck)}</span></p>
      : <p className="flow-recap-kicker">{judgmentCardName(card, deck)}</p>}
    <div className="flow-recap-copy flow-judge-copy"><Body card={card} tone={tone} options={options} deck={deck} /></div>
    <p className="flow-recap-card-bottom">SANTA CUT · 착한 아이·나쁜 아이 심판 2026</p>
  </>;
}

/** Article classes shared by the live card and the export copy. */
export function judgmentCardClass(card: JudgmentCard) {
  const gift = card.kind === "JUDGMENT" || card.kind === "GIFT_SENTENCE" ? (giftOf(card) ? " is-gift" : " is-coal")
    : card.kind === "SHARE_SUMMARY" ? (text(card.verdict_word) === "나쁜 아이" ? " is-coal" : " is-gift") : "";
  return `flow-recap-card flow-judge-card is-${card.kind.toLowerCase().replaceAll("_", "-")}${gift}`;
}
