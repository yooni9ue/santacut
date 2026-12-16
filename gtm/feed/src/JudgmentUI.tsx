import React from "react";
import { interpolate, useCurrentFrame } from "remotion";
import { FONT_CARD } from "./brand";
import { clamp, ExampleTag, Santa, usePop } from "./components";

// 지금 결과 화면(심판 덱 deck_version 3)의 생김새를 옮긴 영상용 부품. 데이터는 모두 지어낸 예시다.
// 기준: frontend/src/components/flow/judgment-cards.tsx(JudgmentFace), result-extras.tsx(GiftVerdict, 덱 머리·진행 막대·넘김 버튼),
// shared-deck.tsx(공유 링크 /s/{token}), 색·글자 크기는 frontend/src/app/(flow)/result-polish.css 마지막 정리 블록.
// 크기는 제품 카드 폭 340px을 기준으로 잡고 s(배율)를 곱한다.

export const R = {
  page: "#f3f4f2",
  stage: "#e9ebe8",
  line: "#e1e3df",
  ink: "#292725",
  red: "#b7352e",
  verdictRed: "#c93429",
  muted: "#6f6b67",
  soft: "#f8eeeb",
  quote: "#fdf6f3",
  quoteLine: "#efdfd9",
  coalCard: "#30302f",
  coalPanel: "#292929",
  niceSide: "#d9362b",
};

export type Side = "NICE" | "NAUGHTY";
export type Item = { name: string; score: string; weight: number; contribution: string };
export type Row = { who: string; verdict: "착한 아이" | "나쁜 아이"; score: string; type: string; self?: boolean };
export type Judge =
  | { kind: "JUDGMENT"; gift: boolean; type: string; score: string; cutDistance: string; typeLine: string; rank: string }
  | { kind: "NICE_TOP" | "NAUGHTY_TOP"; ordinal: 1 | 2; label: string; chip: string; quote?: string; sentAt?: string; line: string }
  | { kind: "SCORE_BREAKDOWN"; items: Item[]; total: string; cutDistance: string; formula: string }
  | { kind: "GIFT_SENTENCE"; gift: boolean; giftName: string; delivery?: string; line: string }
  | { kind: "SHARE_SUMMARY"; gift: boolean; score: string; type: string; headline?: string; nice?: string; naughty?: string; delivery?: string }
  | { kind: "GROUP_TABLE"; rows: Row[]; basis: string };

const KIND_NAME: Record<Judge["kind"], string> = {
  JUDGMENT: "산타의 판정",
  NICE_TOP: "착한 짓",
  NAUGHTY_TOP: "나쁜 짓",
  SCORE_BREAKDOWN: "점수 계산서",
  GIFT_SENTENCE: "최종 선고",
  SHARE_SUMMARY: "판결 요약",
  GROUP_TABLE: "우리 방 판결표",
};
export const cardName = (c: Judge) => (c.kind === "NICE_TOP" || c.kind === "NAUGHTY_TOP" ? `${KIND_NAME[c.kind]} ${c.ordinal}위` : KIND_NAME[c.kind]);
const isDark = (c: Judge) => (c.kind === "JUDGMENT" || c.kind === "SHARE_SUMMARY") && !c.gift;

// 착한 짓(리본)·나쁜 짓(석탄) 표시. recap-cards.tsx의 SideMark와 같은 그림.
export const SideMark: React.FC<{ side: Side; size: number }> = ({ side, size }) =>
  side === "NICE" ? (
    <svg width={size} height={size} viewBox="0 0 16 16" fill="none">
      <path d="M8 7C5 6.6 3 5.4 3 3.7 3 2.7 3.8 2 4.6 2 6.6 2 8 5 8 7Zm0 0c3-.4 5-1.6 5-3.3C13 2.7 12.2 2 11.4 2 9.4 2 8 5 8 7Zm0 0-3 7m3-7 3 7" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  ) : (
    <svg width={size} height={size} viewBox="0 0 16 16" fill="none">
      <path d="M2 13c.6-2.6 2.4-4 4.4-4 1-1.8 3.8-2.1 5.2-.4 2 0 3.4 1.8 3 4.4Z" fill="currentColor" />
      <path d="M5 9c.3-1.8 1.7-2.8 3.3-2.6" stroke="currentColor" strokeWidth="1.4" strokeLinecap="round" />
    </svg>
  );

// 카드 안 요소가 차례로 떠오르는 박자(제품의 flow-beat). at은 초가 아니라 프레임이다.
const Beat: React.FC<{ at: number; base: number; children: React.ReactNode; pop?: boolean; style?: React.CSSProperties }> = ({ at, base, children, pop, style }) => {
  const frame = useCurrentFrame();
  const t = frame - base - at;
  const o = base < 0 ? 1 : interpolate(t, [0, 6], [0, 1], clamp);
  const y = base < 0 ? 0 : interpolate(t, [0, 6], [10, 0], clamp);
  const sc = base < 0 || !pop ? 1 : interpolate(t, [0, 4, 8], [1.5, 0.95, 1], clamp);
  return <div style={{ opacity: o, transform: `translateY(${y}px) scale(${sc})`, transformOrigin: "left center", ...style }}>{children}</div>;
};

const Stamp: React.FC<{ gift: boolean; s: number; dark: boolean }> = ({ gift, s, dark }) => (
  <span style={{ display: "inline-block", padding: `${3 * s}px ${8 * s}px`, border: `${2 * s}px solid currentColor`, borderRadius: 6 * s, fontSize: 12 * s, fontWeight: 900, transform: "rotate(-6deg)", color: gift ? R.red : dark ? "#c9c4bf" : "#55514e", whiteSpace: "nowrap" }}>
    {gift ? "선물 명단 등재" : "석탄 배송 확정"}
  </span>
);

const Big: React.FC<{ value: string; unit?: string; s: number; color?: string }> = ({ value, unit, s, color }) => {
  const len = Array.from(value).length;
  const size = len > 8 ? 34 : len > 5 ? 48 : 62;
  return (
    <p style={{ margin: 0, display: "flex", alignItems: "baseline", gap: 4 * s, lineHeight: 1, color }}>
      <b style={{ fontSize: size * s, fontWeight: 900, letterSpacing: -0.04 * size * s }}>{value}</b>
      {unit ? <span style={{ fontSize: 16 * s, fontWeight: 800 }}>{unit}</span> : null}
    </p>
  );
};

/**
 * 심판 덱 카드 한 장(9:16). base는 카드가 처음 보이는 프레임이고, 그 뒤로 요소가 제품처럼 차례로 나온다. base가 음수면 처음부터 다 보인다.
 */
export const JudgeCard: React.FC<{ card: Judge; width: number; base?: number; example?: boolean }> = ({ card, width, base = -1, example = true }) => {
  const s = width / 340;
  const dark = isDark(card);
  const fg = dark ? "#fff" : R.ink;
  const side: Side | null = card.kind === "NICE_TOP" ? "NICE" : card.kind === "NAUGHTY_TOP" ? "NAUGHTY" : null;
  const top = card.kind === "SHARE_SUMMARY" || card.kind === "GROUP_TABLE" ? "santacut.me ✳" : "산타 심판 2026";
  const small: React.CSSProperties = { margin: 0, fontSize: 12 * s, lineHeight: 1.4, color: dark ? "#d9d5d0" : R.muted };
  const line: React.CSSProperties = { margin: 0, fontSize: 15 * s, fontWeight: 700, lineHeight: 1.4 };
  const chip: React.CSSProperties = { display: "inline-block", padding: `${4 * s}px ${10 * s}px`, borderRadius: 999, background: dark ? "#ffffff1f" : R.soft, fontSize: 12 * s, fontWeight: 800 };
  const b = base;

  const body = (() => {
    switch (card.kind) {
      case "JUDGMENT":
        return (
          <>
            <Beat at={0} base={b}><p style={{ ...small, fontSize: 13 * s, fontWeight: 700 }}>산타가 올해 대화를 다 읽고 내린 결론</p></Beat>
            <Beat at={9} base={b} pop>
              <div style={{ display: "flex", flexWrap: "wrap", alignItems: "center", gap: 8 * s }}>
                <h3 style={{ margin: 0, fontSize: 50 * s, fontWeight: 900, letterSpacing: -0.05 * 50 * s, lineHeight: 1, color: card.gift ? R.verdictRed : "#fff" }}>{card.gift ? "착한 아이" : "나쁜 아이"}</h3>
                <Stamp gift={card.gift} s={s} dark={dark} />
              </div>
            </Beat>
            <Beat at={21} base={b}>
              <p style={{ margin: 0, display: "flex", alignItems: "baseline", gap: 8 * s }}>
                <span style={{ fontSize: 12 * s, fontWeight: 700, opacity: 0.7 }}>유형</span>
                <b style={{ fontSize: 20 * s, fontWeight: 900 }}>{card.type}</b>
              </p>
            </Beat>
            <Beat at={27} base={b} pop><Big value={card.score} unit="점" s={s} /></Beat>
            <Beat at={33} base={b}><span style={chip}>선물 컷 65 · {card.cutDistance}</span></Beat>
            <Beat at={39} base={b}><p style={line}>{card.typeLine}</p></Beat>
            <Beat at={45} base={b}><p style={small}>{card.rank}</p></Beat>
          </>
        );
      case "NICE_TOP":
      case "NAUGHTY_TOP":
        return (
          <>
            <Beat at={3} base={b}><h3 style={{ margin: 0, fontSize: 22 * s, fontWeight: 900, lineHeight: 1.2, letterSpacing: -0.03 * 22 * s }}>{card.label}</h3></Beat>
            <Beat at={12} base={b} pop><Big value={card.chip} s={s} /></Beat>
            {card.quote ? (
              <Beat at={24} base={b}>
                <figure style={{ margin: 0, padding: `${10 * s}px ${12 * s}px`, borderRadius: `${14 * s}px ${14 * s}px ${14 * s}px ${4 * s}px`, border: `1px solid ${R.quoteLine}`, background: R.quote }}>
                  <blockquote style={{ margin: 0, fontSize: 15 * s, fontWeight: 700, lineHeight: 1.4 }}>{card.quote}</blockquote>
                  <figcaption style={{ display: "flex", gap: 8 * s, marginTop: 6 * s, fontSize: 11 * s, color: "#62625b" }}>
                    <span>본인</span>
                    {card.sentAt ? <span>{card.sentAt}</span> : null}
                  </figcaption>
                </figure>
              </Beat>
            ) : null}
            <Beat at={36} base={b}><p style={line}>{card.line}</p></Beat>
          </>
        );
      case "SCORE_BREAKDOWN":
        return (
          <>
            <Beat at={6} base={b} pop><Big value={card.total} unit="점" s={s} /></Beat>
            <Beat at={18} base={b}><p style={line}>선물 컷 65점과 {card.cutDistance}점 차이</p></Beat>
            <Beat at={27} base={b}>
              <div style={{ display: "grid", gap: 4 * s, fontSize: 12 * s }}>
                {card.items.map((it) => (
                  <div key={it.name} style={{ display: "grid", gridTemplateColumns: "1fr auto auto", gap: 8 * s, alignItems: "baseline", paddingBottom: 3 * s, borderBottom: `1px dashed #31231d33` }}>
                    <span>{it.name}</span>
                    <em style={{ fontStyle: "normal", opacity: 0.7 }}>{it.score} × {it.weight}%</em>
                    <b>{it.contribution}</b>
                  </div>
                ))}
              </div>
            </Beat>
            <Beat at={36} base={b}><p style={{ margin: 0, fontSize: 11 * s, lineHeight: 1.4, opacity: 0.7 }}>{card.formula}</p></Beat>
          </>
        );
      case "GIFT_SENTENCE":
        return (
          <>
            <Beat at={0} base={b}><p style={{ ...small, fontSize: 13 * s, fontWeight: 700 }}>산타 법정 · 선고</p></Beat>
            <Beat at={12} base={b}><p style={small}>위 증거를 모두 살펴 본인에게 다음과 같이 선고한다</p></Beat>
            <Beat at={27} base={b} pop><h3 style={{ margin: 0, fontSize: (Array.from(card.giftName).length > 8 ? 34 : 46) * s, fontWeight: 900, lineHeight: 1.05, letterSpacing: -0.04 * 40 * s, color: card.gift ? R.verdictRed : R.ink }}>{card.giftName}</h3></Beat>
            {card.delivery ? (
              <Beat at={39} base={b}>
                <p style={{ margin: 0, display: "flex", flexDirection: "column", gap: 2 * s }}>
                  <span style={{ fontSize: 12 * s, fontWeight: 700, opacity: 0.7 }}>{card.gift ? "도착" : "배송"}</span>
                  <b style={{ fontSize: 18 * s, fontWeight: 900 }}>{card.delivery}</b>
                </p>
              </Beat>
            ) : null}
            <Beat at={48} base={b}><p style={line}>{card.line}</p></Beat>
            <Beat at={57} base={b}><p style={{ margin: 0, fontSize: 12 * s, fontWeight: 900, letterSpacing: "0.3em", opacity: 0.55 }}>탕 탕 탕</p></Beat>
          </>
        );
      case "SHARE_SUMMARY":
        return (
          <>
            <div style={{ display: "flex", flexWrap: "wrap", alignItems: "center", gap: 8 * s }}>
              <h3 style={{ margin: 0, fontSize: 44 * s, fontWeight: 900, letterSpacing: -0.05 * 44 * s, lineHeight: 1, color: card.gift ? R.verdictRed : "#fff" }}>{card.gift ? "착한 아이" : "나쁜 아이"}</h3>
              <Stamp gift={card.gift} s={s} dark={dark} />
            </div>
            <Big value={card.score} unit="점" s={s} />
            <p style={{ margin: 0, display: "flex", alignItems: "baseline", gap: 8 * s }}>
              <span style={{ fontSize: 12 * s, fontWeight: 700, opacity: 0.7 }}>유형</span>
              <b style={{ fontSize: 20 * s, fontWeight: 900 }}>{card.type}</b>
            </p>
            {card.headline ? <p style={line}>방 안 칭호 · {card.headline}</p> : null}
            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 6 * s }}>
              {[["NICE", "착한 짓", card.nice], ["NAUGHTY", "나쁜 짓", card.naughty]].map(([sd, name, val]) =>
                val ? (
                  <div key={name} style={{ padding: 8 * s, borderRadius: 10 * s, background: dark ? "#ffffff14" : R.soft }}>
                    <div style={{ display: "flex", gap: 4 * s, alignItems: "center", fontSize: 11 * s, fontWeight: 700, opacity: 0.75 }}><SideMark side={sd as Side} size={11 * s} />{name}</div>
                    <div style={{ marginTop: 2 * s, fontSize: 14 * s, fontWeight: 900 }}>{val}</div>
                  </div>
                ) : null,
              )}
            </div>
            {card.delivery ? (
              <p style={{ margin: 0, display: "flex", flexDirection: "column", gap: 2 * s }}>
                <span style={{ fontSize: 12 * s, fontWeight: 700, opacity: 0.7 }}>{card.gift ? "선물 도착" : "석탄 도착"}</span>
                <b style={{ fontSize: 18 * s, fontWeight: 900 }}>{card.delivery}</b>
              </p>
            ) : null}
          </>
        );
      case "GROUP_TABLE":
        return (
          <>
            <Beat at={3} base={b} pop><Big value={String(card.rows.length)} unit="명의 판결" s={s} /></Beat>
            <Beat at={15} base={b}>
              <div style={{ fontSize: 12 * s }}>
                <div style={{ display: "grid", gridTemplateColumns: "1.5fr 1fr 0.9fr", padding: `${4 * s}px ${3 * s}px`, fontSize: 11 * s, opacity: 0.65, borderBottom: "1px solid #31231d1f" }}>
                  <span>누구</span><span>판정</span><span style={{ textAlign: "right" }}>점수</span>
                </div>
                {card.rows.map((r, i) => (
                  <div key={i} style={{ display: "grid", gridTemplateColumns: "1.5fr 1fr 0.9fr", padding: `${4 * s}px ${3 * s}px`, borderBottom: "1px solid #31231d1f", background: r.self ? "#f8eded" : "transparent" }}>
                    <span style={{ fontWeight: 700 }}>{r.who}<small style={{ display: "block", fontSize: 10 * s, fontWeight: 500, opacity: 0.7 }}>{r.type}</small></span>
                    <span style={{ color: r.verdict === "착한 아이" ? R.verdictRed : "#6b6863", fontWeight: r.verdict === "착한 아이" ? 800 : 500 }}>{r.verdict}</span>
                    <span style={{ textAlign: "right", fontWeight: 800 }}>{r.score}</span>
                  </div>
                ))}
              </div>
            </Beat>
            <Beat at={27} base={b}><p style={{ margin: 0, fontSize: 11 * s, lineHeight: 1.4, opacity: 0.7 }}>{card.basis}</p></Beat>
          </>
        );
    }
  })();

  return (
    <div style={{ position: "relative", width, height: (width * 16) / 9, display: "flex", flexDirection: "column", padding: `${16 * s}px ${18 * s}px 0`, border: `1px solid ${dark ? "#dedbd7" : "#e4e0dc"}`, borderRadius: `${16 * s}px ${13 * s}px ${17 * s}px ${12 * s}px`, background: dark ? R.coalCard : "#fff", color: fg, fontFamily: FONT_CARD, letterSpacing: "-0.025em", overflow: "hidden", boxShadow: `0 ${10 * s}px ${25 * s}px #1f29231c` }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 10 * s }}>
        <span style={{ fontSize: 13 * s, fontWeight: 900 }}>산타컷</span>
        <span style={{ fontSize: 12 * s, fontWeight: 700, color: dark ? "#f5f5f3" : "#77716d" }}>{top}</span>
      </div>
      {side ? (
        <p style={{ margin: `${14 * s}px 0 0`, alignSelf: "flex-start", display: "inline-flex", alignItems: "center", gap: 6 * s, padding: `${5 * s}px ${11 * s}px ${5 * s}px ${9 * s}px`, borderRadius: 999, border: `${2 * s}px solid ${side === "NICE" ? R.niceSide : R.ink}`, background: side === "NICE" ? R.niceSide : "transparent", color: side === "NICE" ? "#fff" : R.ink, fontSize: 13 * s, fontWeight: 900, transform: side === "NAUGHTY" ? "rotate(-4deg)" : "none", transformOrigin: "left center" }}>
          <SideMark side={side} size={14 * s} />
          {cardName(card)}
        </p>
      ) : (
        <p style={{ margin: `${14 * s}px 0 0`, color: dark ? "#f5dcd8" : R.red, fontSize: 13 * s, fontWeight: 800 }}>{cardName(card)}</p>
      )}
      <div style={{ flex: 1, display: "flex", flexDirection: "column", justifyContent: "center", gap: 11 * s, minHeight: 0 }}>{body}</div>
      <p style={{ margin: `0 ${-18 * s}px`, padding: 9 * s, borderTop: `1px solid ${dark ? "#ffffff2e" : "#eee9e5"}`, background: dark ? "#0000002e" : "#fffdfb", color: dark ? "#ffffffb3" : "#8c8580", textAlign: "center", fontSize: 10 * s, letterSpacing: "0.13em" }}>SANTA CUT · 착한 아이·나쁜 아이 심판 2026</p>
      {example ? <ExampleTag style={{ position: "absolute", right: 14 * s, top: 40 * s, fontSize: 11 * s, padding: `${2 * s}px ${8 * s}px`, borderWidth: Math.max(2, s), color: R.ink }} /> : null}
    </div>
  );
};

/**
 * 덱 위 선물 판정(result-extras.tsx GiftVerdict, 공유 링크는 shared-deck.tsx SharedGiftVerdict).
 * shared면 공유 링크 판: 선물 순서 줄과 결론 카드 공유 버튼이 없고 도착은 날짜만 보인다.
 */
export const VerdictPanel: React.FC<{ gift: boolean; score: string; rank: string; order?: string; delivery?: string; width: number; shared?: boolean; button?: boolean; heroAt?: number; nickname?: string }> = ({
  gift,
  score,
  rank,
  order,
  delivery,
  width,
  shared,
  button = !shared,
  heroAt,
  nickname,
}) => {
  const frame = useCurrentFrame();
  const s = width / 340;
  const dark = !gift;
  const hero = heroAt === undefined ? 1 : interpolate(frame - heroAt, [0, 4, 7, 10], [2.2, 0.92, 1.05, 1], clamp);
  const heroO = heroAt === undefined ? 1 : interpolate(frame - heroAt, [0, 3], [0, 1], clamp);
  const rows: Array<[string, string, boolean?]> = [
    ["선물 판정", gift ? "선물 받을 수 있어요" : "올해 선물은 없어요"],
    ["전체 등수", rank],
  ];
  if (gift && !shared) rows.push(["선물 순서", order ?? "순서를 정하고 있어요"]);
  if (gift && delivery) rows.push(["선물 도착 예정", delivery, true]);
  if (!gift) rows.push(["선물 순서", "해당 없음"]);
  return (
    <div style={{ width, boxSizing: "border-box", padding: `0 ${22 * s}px ${22 * s}px`, border: `1px solid ${dark ? "#292929" : R.line}`, borderTop: `${4 * s}px solid ${dark ? "#d8d8d6" : R.red}`, borderRadius: 18 * s, background: dark ? R.coalPanel : "#fff", color: dark ? "#fff" : "#242424", fontFamily: FONT_CARD, letterSpacing: "-0.025em", boxShadow: `0 ${8 * s}px ${24 * s}px #1f29230d` }}>
      <div style={{ display: "flex", alignItems: "baseline", justifyContent: "space-between", gap: 12 * s, margin: `${20 * s}px 0 ${12 * s}px` }}>
        <p style={{ margin: 0, color: dark ? "#e9dfd8" : R.red, fontSize: 11 * s, fontWeight: 750, letterSpacing: "0.035em" }}>2026 산타컷 판정{nickname ? ` · ${nickname}` : ""}</p>
        <span style={{ color: dark ? "#fff" : R.red, fontSize: 23 * s, fontWeight: 800, lineHeight: 1.1, letterSpacing: "-0.04em" }}>
          {score}
          <small style={{ fontSize: 11 * s }}>점</small>
        </span>
      </div>
      <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", margin: `0 0 ${12 * s}px` }}>
        <h2 style={{ margin: 0, fontSize: 42 * s, fontWeight: 800, letterSpacing: "-0.055em", lineHeight: 1.18, transform: `scale(${hero})`, transformOrigin: "left center", opacity: heroO }}>{gift ? "착한 아이" : "나쁜 아이"}</h2>
        <div style={{ width: 84 * s, display: "flex", justifyContent: "flex-end" }}>
          <Santa width={84 * s} freed={gift ? 1 : 0} />
        </div>
      </div>
      <div style={{ borderTop: `1px solid ${dark ? "#5c5c5c" : "#daddd8"}` }}>
        {rows.map(([k, v, hi], i) => (
          <div key={k} style={{ display: "grid", gridTemplateColumns: "minmax(0,1fr) auto", alignItems: "center", gap: 10 * s, minHeight: 50 * s, padding: `${10 * s}px 0`, borderTop: i ? `1px solid ${dark ? "#505050" : "#e5e7e3"}` : "none" }}>
            <span style={{ color: dark ? "#c7c7c7" : "#747a74", fontSize: 12 * s, fontWeight: 600 }}>{k}</span>
            <strong style={{ maxWidth: 210 * s, textAlign: "right", color: hi ? "#a62926" : dark ? "#fff" : "#2d302d", fontSize: 16 * s, fontWeight: 750, lineHeight: 1.35, wordBreak: "keep-all" }}>{v}</strong>
          </div>
        ))}
      </div>
      <p style={{ margin: `${12 * s}px 0 0`, color: dark ? "#c7c7c7" : "#777d77", fontSize: 12 * s, fontWeight: 500, lineHeight: 1.55 }}>{gift ? "산타의 배송 명단에 올랐어요." : "다음 크리스마스에는 다시 도전해 봐요."}</p>
      {button ? (
        <div style={{ display: "flex", justifyContent: "center", marginTop: 16 * s, minHeight: 46 * s, alignItems: "center", borderRadius: 10 * s, background: dark ? "#fff" : R.red, color: dark ? "#292929" : "#fff", fontSize: 14 * s, fontWeight: 750 }}>결론 카드 공유하기 ↗</div>
      ) : null}
    </div>
  );
};

/** 덱 머리(지금 카드 NN / NN)와 착한 짓·나쁜 짓 칸 색이 다른 진행 막대. */
export const DeckHead: React.FC<{ index: number; sides: Array<Side | null>; width: number }> = ({ index, sides, width }) => {
  const s = width / 340;
  const n = sides.length;
  return (
    <div style={{ width, fontFamily: FONT_CARD }}>
      <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", minHeight: 40 * s, color: "#514b44" }}>
        <strong style={{ color: "#25221e", fontSize: 18 * s, letterSpacing: "-0.03em" }}>
          <span style={{ marginRight: 8 * s, color: "#625a51", fontSize: 12 * s, fontWeight: 600 }}>지금 카드</span>
          {String(index + 1).padStart(2, "0")} <i style={{ fontStyle: "normal", color: "#b2a89c", fontSize: 14 * s, fontWeight: 400 }}>/</i> {String(n).padStart(2, "0")}
        </strong>
        <span style={{ padding: `${6 * s}px ${14 * s}px`, border: "1px solid #d9dcd7", borderRadius: 999, background: "#fff", fontSize: 13 * s, fontWeight: 700 }}>목차 ⌄</span>
      </div>
      <div style={{ display: "flex", gap: 3 * s, height: 14 * s, alignItems: "center", marginBottom: 8 * s }}>
        {sides.map((sd, i) => {
          const done = i < index;
          const active = i === index;
          const bg = active ? (sd === "NAUGHTY" ? R.ink : R.verdictRed) : done ? (sd === "NICE" ? R.niceSide : sd === "NAUGHTY" ? "#242424" : "#8f8a83") : "#d7dad5";
          return <span key={i} style={{ flex: 1, height: (active ? 8 : 5) * s, borderRadius: 3 * s, background: bg }} />;
        })}
      </div>
    </div>
  );
};

/** 카드 아래 이전·다음 줄. */
export const DeckNav: React.FC<{ name: string; width: number }> = ({ name, width }) => {
  const s = width / 340;
  const btn: React.CSSProperties = { padding: `${8 * s}px ${12 * s}px`, border: "1px solid #d9dcd7", borderRadius: 8 * s, background: "#fff", fontSize: 12 * s, fontWeight: 700 };
  return (
    <div style={{ width, display: "flex", alignItems: "center", justifyContent: "space-between", fontFamily: FONT_CARD, margin: `${12 * s}px 0`, color: "#514b44" }}>
      <span style={btn}>← 이전</span>
      <span style={{ fontSize: 13 * s, fontWeight: 700 }}>{name}</span>
      <span style={btn}>다음 →</span>
    </div>
  );
};

/** 휴대폰 틀. 화면 안은 결과 화면 바탕색이고, children은 화면 폭(520px) 기준이다. */
export const Phone: React.FC<{ children: React.ReactNode; tilt?: number; style?: React.CSSProperties }> = ({ children, tilt = -2, style }) => (
  <div style={{ width: 560, height: 990, borderRadius: 64, background: "#1d1d1d", padding: "33px 20px", boxShadow: "0 30px 60px rgba(0,0,0,.18)", transform: `rotate(${tilt}deg)`, position: "relative", ...style }}>
    <div style={{ position: "absolute", top: 12, left: "50%", width: 120, height: 12, marginLeft: -60, borderRadius: 6, background: "#000" }} />
    <div style={{ width: 520, height: 924, borderRadius: 40, overflow: "hidden", position: "relative", background: R.page }}>{children}</div>
  </div>
);

// 판정 카드(예시). 덱 위 선물 판정 모양을 쓰고, 큰 글자 착한 아이·나쁜 아이가 stampDelay에 쾅 박힌다.
export const VerdictCard: React.FC<{
  kind: "good" | "bad";
  score: string;
  rank: string;
  delivery?: string;
  order?: string;
  delay: number;
  stampDelay: number;
  width?: number;
  nickname?: string;
  fromY?: number;
}> = ({ kind, score, rank, delivery, order, delay, stampDelay, width = 780, nickname, fromY = 300 }) => {
  const p = usePop(delay, 14);
  return (
    <div style={{ position: "relative", transform: `translateY(${(1 - p) * fromY}px) rotate(${(1 - p) * -8}deg)`, opacity: Math.min(1, p * 1.6) }}>
      <VerdictPanel gift={kind === "good"} score={score} rank={rank} order={order} delivery={delivery} width={width} button={false} heroAt={stampDelay} nickname={nickname} />
      <ExampleTag style={{ position: "absolute", right: 18, top: -22, fontSize: (24 * width) / 780, padding: `${(3 * width) / 780}px ${(12 * width) / 780}px` }} />
    </div>
  );
};

/** 판정 카드 딱지("선물 명단 등재"·"석탄 배송 확정")를 크게 쾅 찍는 장면용. */
export const PillStamp: React.FC<{ gift: boolean; delay: number; size?: number; rotate?: number }> = ({ gift, delay, size = 100, rotate = -6 }) => {
  const frame = useCurrentFrame();
  const t = frame - delay;
  if (t < 0) return null;
  const scale = interpolate(t, [0, 4, 7, 10], [2.6, 0.92, 1.05, 1], clamp);
  const color = gift ? R.red : "#55514e";
  return (
    <span style={{ display: "inline-block", padding: `${size * 0.18}px ${size * 0.5}px`, border: `${size * 0.12}px solid ${color}`, borderRadius: size * 0.36, color, background: "rgba(255,255,255,.85)", fontFamily: FONT_CARD, fontSize: size, fontWeight: 900, letterSpacing: -size * 0.03, whiteSpace: "nowrap", transform: `rotate(${rotate}deg) scale(${scale})`, opacity: interpolate(t, [0, 3], [0, 1], clamp) }}>
      {gift ? "선물 명단 등재" : "석탄 배송 확정"}
    </span>
  );
};
