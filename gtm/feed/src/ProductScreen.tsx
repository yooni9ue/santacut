import React from "react";
import { interpolate, useCurrentFrame } from "remotion";
import motion from "../../../frontend/src/components/flow/center-motion.json";
import { C } from "./brand";
import { clamp, Santa } from "./components";
import { Dancer } from "./DanceCharacter";
import { CUT, cutGap, gift, giftName, orderLabel, Person, rankLabel, typeLine, verdictWord } from "./data";

// 지금 제품 결과 화면(develop)을 Remotion으로 옮긴 근사치. 데이터는 지어낸 예시다.
// - 심판 덱 카드: frontend/src/components/flow/judgment-cards.tsx JudgmentFace, (flow)/flow.css .flow-recap-card*, result-polish.css .flow-judge-*
//   (맨 끝 2026-12-18 블록: 착한 짓 크림 #fffaf0 + 빨간 칠 띠, 나쁜 짓 검정 #161514 + 흰 테두리 띠(기울이지 않음), 이유 줄 .flow-judge-reason)
// - 덱 화면(지금 카드 N / 12, 진행 막대, 무대): result-extras.tsx ResultExtras, result-polish.css .flow-recap-top/.flow-recap-progress/.flow-recap-stage
// - 판정 패널: result-extras.tsx GiftVerdict, .flow-gift-verdict*
// - 공유 이미지(판정서 포스터): result-extras.tsx ConclusionPoster, .flow-conclusion-poster*
// - 대기 화면: screens.tsx 분석 화면(산타·루돌프 춤 + "산타가 리캡 카드를 만드는 중.")
// 덱 순서는 docs/design/recap-judgment-deck.md: 착한 짓 1·2위 → 나쁜 짓 1·2위 → 산타의 판정 → 방 안 칭호 → 올해의 장면 → 올해의 활동 → 올해의 단짝 → 최종 선고 → 판결 요약 → 우리 방 판결표.

export const SCREEN_W = 520;
export const SCREEN_H = 924;
const kp = SCREEN_W / 360; // 360px 폰 화면 → 520px
const RED = "#b7352e";
const INK = "#242424";

// ---------------------------------------------------------------- 심판 덱 카드(JudgmentFace)
type Side = { label: string; reason: string; chip: string; quote: string; sentAt: string; line: string };
export type JCard =
  | ({ kind: "NICE_TOP" | "NAUGHTY_TOP"; ordinal: 1 | 2 } & Side)
  | { kind: "JUDGMENT"; p: Person; room: string }
  | { kind: "ROOM_TITLES"; titles: Array<{ title: string; rank: number; of: number; value: string }> }
  | { kind: "SCENE_OF_YEAR"; day: string; count: string; lines: Array<{ who: string; text: string }>; line: string }
  | { kind: "ACTIVITY"; big: string; label: string; months: number[]; peak: number }
  | { kind: "RELATION"; partner: string; count: string; reply: string; line: string }
  | { kind: "GIFT_SENTENCE"; p: Person; line: string }
  | { kind: "SHARE_SUMMARY"; p: Person; headline: string; nice: string; niceQuote: string; naughty: string; naughtyQuote: string }
  | { kind: "GROUP_TABLE"; rows: Array<{ who: string; p: Person; self?: boolean }> };

const KIND_NAME: Record<JCard["kind"], string> = {
  NICE_TOP: "착한 짓", NAUGHTY_TOP: "나쁜 짓", JUDGMENT: "산타의 판정", ROOM_TITLES: "방 안 칭호", SCENE_OF_YEAR: "올해의 장면",
  ACTIVITY: "올해의 활동", RELATION: "올해의 단짝", GIFT_SENTENCE: "최종 선고", SHARE_SUMMARY: "판결 요약", GROUP_TABLE: "우리 방 판결표",
};
/** 목차·진행 막대에 쓰는 카드 이름(착한 짓·나쁜 짓은 순위를 붙인다, judgmentCardName) */
export const cardName = (card: JCard) => ("ordinal" in card ? `${KIND_NAME[card.kind]} ${card.ordinal}위` : KIND_NAME[card.kind]);

// 착한 짓·나쁜 짓 표식(recap-cards.tsx SideMark: 리본 / 석탄 덩이)
export const SideMark: React.FC<{ side: "NICE" | "NAUGHTY"; size: number }> = ({ side, size }) =>
  side === "NICE" ? (
    <svg width={size} height={size} viewBox="0 0 16 16" fill="none" style={{ flex: "none" }}><path d="M8 7C5 6.6 3 5.4 3 3.7 3 2.7 3.8 2 4.6 2 6.6 2 8 5 8 7Zm0 0c3-.4 5-1.6 5-3.3C13 2.7 12.2 2 11.4 2 9.4 2 8 5 8 7Zm0 0-3 7m3-7 3 7" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" /></svg>
  ) : (
    <svg width={size} height={size} viewBox="0 0 16 16" fill="none" style={{ flex: "none" }}><path d="M2 13c.6-2.6 2.4-4 4.4-4 1-1.8 3.8-2.1 5.2-.4 2 0 3.4 1.8 3 4.4Z" fill="currentColor" /><path d="M5 9c.3-1.8 1.7-2.8 3.3-2.6" stroke="currentColor" strokeWidth="1.4" strokeLinecap="round" /></svg>
  );

/** 착한 짓·나쁜 짓 띠(.flow-recap-kicker.flow-recap-side). 착한 짓은 빨간 칠, 나쁜 짓은 흰 테두리·흰 글자, 둘 다 기울이지 않는다. */
export const SidePill: React.FC<{ naughty?: boolean; text: string; k: number }> = ({ naughty, text, k }) => (
  <span style={{ display: "inline-flex", alignItems: "center", gap: 6 * k, padding: `${5 * k}px ${12 * k}px ${5 * k}px ${10 * k}px`, border: `${2 * k}px solid ${naughty ? "#fff" : "#d9362b"}`, borderRadius: 999, background: naughty ? "transparent" : "#d9362b", color: "#fff", fontSize: 14 * k, fontWeight: 900, lineHeight: 1.25, letterSpacing: "-0.01em", whiteSpace: "nowrap" }}>
    <SideMark side={naughty ? "NAUGHTY" : "NICE"} size={16 * k} />
    {text}
  </span>
);

const bigSize = (value: string) => {
  const len = Array.from(value).length;
  return len > 8 ? 40 : len > 5 ? 54 : 68;
};

const CardBody: React.FC<{ card: JCard; k: number; focus?: number }> = ({ card, k, focus = 0 }) => {
  const Big = ({ value, unit, color }: { value: string; unit?: string; color?: string }) => (
    <p style={{ margin: 0, display: "flex", alignItems: "baseline", gap: 4 * k, lineHeight: 1, color }}>
      <b style={{ fontSize: bigSize(value) * k, fontWeight: 900, letterSpacing: "-0.04em", lineHeight: 1.08, wordBreak: "keep-all" }}>{value}</b>
      {unit ? <span style={{ fontSize: 16 * k, fontWeight: 800 }}>{unit}</span> : null}
    </p>
  );
  const eyebrow: React.CSSProperties = { margin: 0, fontSize: 13 * k, fontWeight: 700, color: "#6f6b67" };
  const line: React.CSSProperties = { margin: 0, fontSize: 15 * k, fontWeight: 700, lineHeight: 1.4, wordBreak: "keep-all" };
  const small: React.CSSProperties = { margin: 0, fontSize: 12 * k, lineHeight: 1.4, color: "#6f6b67", wordBreak: "keep-all" };
  const chip: React.CSSProperties = { margin: 0, alignSelf: "flex-start", padding: `${4 * k}px ${10 * k}px`, borderRadius: 999, background: "#f8eeeb", fontSize: 12 * k, fontWeight: 800 };
  const quoteBox = (dark: boolean): React.CSSProperties => ({ margin: 0, padding: `${10 * k}px ${12 * k}px`, border: "1px solid #efdfd9", borderRadius: `${14 * k}px ${14 * k}px ${14 * k}px ${4 * k}px`, background: dark ? "#fff" : "#fdf6f3", color: dark ? "#161514" : INK });
  const stamp = (g: boolean) => <span style={{ padding: `${3 * k}px ${8 * k}px`, border: "2px solid currentColor", borderRadius: 6 * k, fontSize: 12 * k, fontWeight: 900, transform: "rotate(-6deg)", color: g ? RED : "#55514e", whiteSpace: "nowrap" }}>{g ? "선물 명단 등재" : "석탄 배송 확정"}</span>;
  const verdict = (p: Person) => (
    <div style={{ display: "flex", flexWrap: "wrap", alignItems: "center", gap: 8 * k }}>
      <h3 style={{ margin: 0, fontSize: 52 * k, fontWeight: 900, letterSpacing: "-0.05em", lineHeight: 1, color: gift(p) ? "#c93429" : "#292725" }}>{verdictWord(p)}</h3>
      {stamp(gift(p))}
    </div>
  );
  const type = (p: Person) => (
    <p style={{ margin: 0, display: "flex", alignItems: "baseline", gap: 8 * k }}>
      <span style={{ fontSize: 12 * k, fontWeight: 700, opacity: 0.7 }}>유형</span>
      <b style={{ fontSize: 20 * k, fontWeight: 900 }}>{p.type}</b>
    </p>
  );
  switch (card.kind) {
    case "NICE_TOP":
    case "NAUGHTY_TOP": {
      const dark = card.kind === "NAUGHTY_TOP";
      // focus(0~1): 이유 줄에 노란 테두리를 둘러 짚는다(릴스 설명용 표시, 제품에는 없음).
      return (
        <>
          <h3 style={{ margin: 0, fontSize: 22 * k, fontWeight: 900, lineHeight: 1.2, letterSpacing: "-0.03em", color: dark ? "#fff" : undefined }}>{card.label}</h3>
          <p style={{ margin: 0, display: "flex", alignItems: "flex-start", gap: 8 * k, padding: `${9 * k}px ${11 * k}px`, borderRadius: 10 * k, background: dark ? "#ffffff1a" : "#f4ead8", color: dark ? "#f6f3ea" : "#31231d", fontSize: 14 * k, fontWeight: 700, lineHeight: 1.45, wordBreak: "keep-all", boxShadow: focus > 0 ? `0 0 0 ${5 * k * focus}px #ffd166` : "none" }}>
            <span style={{ flex: "none", padding: `${1 * k}px ${7 * k}px`, borderRadius: 999, background: dark ? "#fff" : "#d9362b", color: dark ? "#161514" : "#fff", fontSize: 12 * k, fontWeight: 900, lineHeight: 1.6 }}>이유</span>
            {card.reason}
          </p>
          <Big value={card.chip} color={dark ? "#ff7a6e" : undefined} />
          <figure style={quoteBox(dark)}>
            <blockquote style={{ margin: 0, fontSize: 15 * k, fontWeight: 700, lineHeight: 1.4, wordBreak: "keep-all" }}>{card.quote}</blockquote>
            <figcaption style={{ display: "flex", gap: 8 * k, marginTop: 6 * k, fontSize: 11 * k, color: "#62625b" }}>
              <span>본인</span>
              <span>{card.sentAt}</span>
            </figcaption>
          </figure>
          <p style={{ ...line, color: dark ? "#e9e6df" : undefined }}>{card.line}</p>
        </>
      );
    }
    case "JUDGMENT":
      return (
        <>
          <p style={eyebrow}>산타가 올해 대화를 다 읽고 내린 결론</p>
          {verdict(card.p)}
          {type(card.p)}
          <Big value={card.p.score} unit="점" />
          <p style={chip}>선물 컷 {CUT} · {cutGap(card.p)}</p>
          <p style={line}>{typeLine(card.p)}</p>
          <p style={small}>{rankLabel(card.p)} · {card.room}</p>
        </>
      );
    case "ROOM_TITLES": {
      const [head, ...rest] = card.titles;
      return (
        <>
          <p style={eyebrow}>이 방에서만 비교했어요</p>
          <h3 style={{ margin: 0, fontSize: 40 * k, fontWeight: 900, color: "#d9362b", letterSpacing: "-0.03em", lineHeight: 1.2 }}>{head.title}</h3>
          <Big value={`${head.rank}등`} unit={`/ ${head.of}명`} />
          <p style={line}>{head.value}</p>
          <ul style={{ display: "flex", flexWrap: "wrap", gap: 6 * k, margin: 0, padding: 0, listStyle: "none" }}>
            {rest.map((t) => (
              <li key={t.title} style={{ padding: `${3 * k}px ${8 * k}px`, borderRadius: 999, background: "#f8eeeb", fontSize: 12 * k, fontWeight: 700 }}>{t.title} {t.rank}/{t.of}</li>
            ))}
          </ul>
        </>
      );
    }
    case "SCENE_OF_YEAR":
      return (
        <>
          <p style={eyebrow}>{card.day}</p>
          <Big value={card.count} unit="개" />
          <p style={small}>그날 하루 오간 메시지</p>
          <ol style={{ display: "grid", gap: 5 * k, margin: 0, padding: 0, listStyle: "none" }}>
            {card.lines.map((l, i) => (
              <li key={i} style={{ display: "flex", gap: 6 * k, alignItems: "flex-start", fontSize: 12 * k, lineHeight: 1.35 }}>
                <span style={{ flex: "none", minWidth: 34 * k, fontWeight: 800, opacity: 0.7 }}>{l.who}</span>
                <p style={{ margin: 0, padding: `${4 * k}px ${8 * k}px`, border: "1px solid #efdfd9", borderRadius: 10 * k, background: l.who === "본인" ? "#f8eded" : "#fdf6f3" }}>{l.text}</p>
              </li>
            ))}
          </ol>
          <p style={line}>{card.line}</p>
        </>
      );
    case "ACTIVITY": {
      const max = Math.max(...card.months);
      return (
        <>
          <Big value={card.big} />
          <p style={line}>{card.label}</p>
          <div style={{ display: "grid", gap: 3 * k, fontSize: 11 * k, fontWeight: 700, opacity: 0.9 }}>
            <span>달별</span>
            <div style={{ display: "flex", alignItems: "flex-end", gap: 2 * k, height: 44 * k }}>
              {card.months.map((m, i) => (
                <i key={i} style={{ flex: 1, height: `${Math.max(6, (m / max) * 100)}%`, borderRadius: `${2 * k}px ${2 * k}px 0 0`, background: i === card.peak ? "#d9362b" : "#31231d33" }} />
              ))}
            </div>
          </div>
        </>
      );
    }
    case "RELATION":
      return (
        <>
          <p style={eyebrow}>
            가장 많이 주고받은 상대 <b>{card.partner}</b>
          </p>
          <Big value={card.count} unit="번" />
          <p style={chip}>답장까지 보통 {card.reply}분</p>
          <p style={line}>{card.line}</p>
        </>
      );
    case "GIFT_SENTENCE": {
      const g = gift(card.p);
      const name = giftName(card.p);
      return (
        <>
          <p style={eyebrow}>산타 법정 · 선고</p>
          <p style={small}>위 증거를 모두 살펴 본인에게 다음과 같이 선고한다</p>
          <h3 style={{ margin: 0, fontSize: (Array.from(name).length > 7 ? 40 : 50) * k, fontWeight: 900, lineHeight: 1.05, letterSpacing: "-0.04em", color: g ? "#c93429" : "#292725", wordBreak: "keep-all" }}>{name}</h3>
          {g && card.p.arrival ? (
            <p style={{ margin: 0, display: "flex", flexDirection: "column", gap: 2 * k }}>
              <span style={{ fontSize: 12 * k, fontWeight: 700, opacity: 0.7 }}>도착</span>
              <b style={{ fontSize: 18 * k, fontWeight: 900 }}>{card.p.arrival}</b>
            </p>
          ) : null}
          <p style={line}>{card.line}</p>
          <p style={{ margin: 0, fontSize: 12 * k, fontWeight: 900, letterSpacing: "0.3em", opacity: 0.55 }}>탕 탕 탕</p>
        </>
      );
    }
    case "SHARE_SUMMARY": {
      const side = (nice: boolean, label: string, q: string) => (
        <div style={{ padding: 8 * k, borderRadius: 10 * k, background: "#f8eeeb" }}>
          <dt style={{ display: "flex", gap: 4 * k, alignItems: "center", fontSize: 11 * k, fontWeight: 700, opacity: 0.75 }}>
            <SideMark side={nice ? "NICE" : "NAUGHTY"} size={14 * k} />
            {nice ? "착한 짓" : "나쁜 짓"}
          </dt>
          <dd style={{ margin: `${2 * k}px 0 0`, fontSize: 14 * k, fontWeight: 900 }}>
            {label}
            <q style={{ display: "block", marginTop: 3 * k, fontSize: 11 * k, fontWeight: 500, lineHeight: 1.35, opacity: 0.85 }}>{q}</q>
          </dd>
        </div>
      );
      return (
        <>
          {verdict(card.p)}
          <Big value={card.p.score} unit="점" />
          {type(card.p)}
          <p style={line}>방 안 칭호 · {card.headline}</p>
          <dl style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 6 * k, margin: 0 }}>
            {side(true, card.nice, card.niceQuote)}
            {side(false, card.naughty, card.naughtyQuote)}
          </dl>
          {card.p.arrival ? (
            <p style={{ margin: 0, display: "flex", flexDirection: "column", gap: 2 * k }}>
              <span style={{ fontSize: 12 * k, fontWeight: 700, opacity: 0.7 }}>선물 도착</span>
              <b style={{ fontSize: 18 * k, fontWeight: 900 }}>{card.p.arrival}</b>
            </p>
          ) : null}
        </>
      );
    }
    case "GROUP_TABLE": {
      const cell: React.CSSProperties = { padding: `${4 * k}px ${3 * k}px`, borderBottom: "1px solid #31231d1f", textAlign: "left", verticalAlign: "top" };
      return (
        <>
          <Big value={String(card.rows.length)} unit="명의 판결" />
          <table style={{ width: "100%", borderCollapse: "collapse", fontSize: 12 * k }}>
            <thead>
              <tr>
                {["누구", "판정", "점수"].map((h, i) => (
                  <th key={h} style={{ ...cell, fontSize: 11 * k, opacity: 0.65, textAlign: i === 2 ? "right" : "left" }}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {card.rows.map((r) => {
                const g = gift(r.p);
                return (
                  <tr key={r.who} style={{ background: r.self ? "#f8eded" : "transparent" }}>
                    <th style={{ ...cell, fontWeight: 800 }}>
                      {r.who}
                      <small style={{ display: "block", fontSize: 10 * k, fontWeight: 500, opacity: 0.7 }}>{r.p.type}</small>
                    </th>
                    <td style={{ ...cell, color: g ? "#c93429" : "#6b6863", fontWeight: g ? 800 : 400 }}>{verdictWord(r.p)}</td>
                    <td style={{ ...cell, textAlign: "right", fontWeight: 800 }}>{r.self ? r.p.score : `간이 ${Math.round(Number(r.p.score))}점`}</td>
                  </tr>
                );
              })}
            </tbody>
          </table>
          <p style={{ margin: 0, fontSize: 11 * k, lineHeight: 1.4, opacity: 0.7 }}>본인 줄은 실제 채점 점수예요. 다른 사람 줄은 서버가 센 통계로 낸 규칙 기반 간이 판정이에요.</p>
        </>
      );
    }
  }
};

/**
 * 심판 덱 카드 한 장(9:16). width는 화면 위 폭, k = width / 340(제품 카드 최대 폭).
 * 바탕: 착한 짓 #fffaf0, 나쁜 짓 #161514, 그 밖의 카드 #fff(중립 팔레트). bare면 테두리·둥근 모서리 없이 폰 화면을 꽉 채운다.
 */
export const JudgmentCard: React.FC<{ card: JCard; width: number; bare?: boolean; focus?: number; tag?: boolean }> = ({ card, width, bare, focus, tag = true }) => {
  const k = width / 340;
  const nice = card.kind === "NICE_TOP";
  const naughty = card.kind === "NAUGHTY_TOP";
  const bg = naughty ? "#161514" : nice ? "#fffaf0" : "#fff";
  const border = naughty ? "#161514" : nice ? "#eadfcb" : "#e4e0dc";
  const top = card.kind === "SHARE_SUMMARY" || card.kind === "GROUP_TABLE" ? "santacut.me ✳" : "산타 심판 2026";
  const example = tag ? <span style={{ marginLeft: "auto", fontSize: 10 * k, fontWeight: 800, color: naughty ? "#d7d3cf" : "#77716d", border: `1px solid ${naughty ? "#777" : "#d9d4cf"}`, borderRadius: 999, padding: `${1 * k}px ${7 * k}px` }}>예시</span> : null;
  return (
    <div style={{ width, height: (width * 16) / 9, boxSizing: "border-box", display: "flex", flexDirection: "column", padding: `${16 * k}px ${18 * k}px 0`, border: bare ? "none" : `1px solid ${border}`, borderRadius: bare ? 0 : `${16 * k}px ${13 * k}px ${17 * k}px ${12 * k}px`, background: bg, color: naughty ? "#f6f3ea" : "#292725", overflow: "hidden", flex: "0 0 auto", letterSpacing: "-0.025em" }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 10 * k }}>
        <span style={{ fontSize: 13 * k, fontWeight: 900, letterSpacing: -0.5 }}>산타컷</span>
        <span style={{ fontSize: 12 * k, fontWeight: 700, color: naughty ? "#f6f3ea" : "#77716d" }}>{top}</span>
      </div>
      <div style={{ margin: `${14 * k}px 0 0`, display: "flex", alignItems: "center" }}>
        {nice || naughty ? <SidePill naughty={naughty} text={cardName(card)} k={k} /> : <span style={{ color: RED, fontSize: 13 * k, fontWeight: 800 }}>{cardName(card)}</span>}
        {example}
      </div>
      <div style={{ display: "flex", flex: 1, flexDirection: "column", justifyContent: "center", gap: 11 * k, paddingBottom: 10 * k, minHeight: 0 }}>
        <CardBody card={card} k={k} focus={focus} />
      </div>
      <p style={{ margin: `0 ${-18 * k}px`, padding: 9 * k, borderTop: `1px solid ${naughty ? "#ffffff26" : nice ? "#eadfcb" : "#eee9e5"}`, background: naughty ? "#0b0b0a" : bg, color: naughty ? "#ffffffb3" : "#8c8580", textAlign: "center", fontSize: 10 * k, letterSpacing: "0.13em" }}>SANTA CUT · 착한 아이·나쁜 아이 심판 2026</p>
    </div>
  );
};

// ---------------------------------------------------------------- 폰 화면들
const AppBar: React.FC = () => (
  <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", height: 34 * kp, padding: `0 ${4 * kp}px` }}>
    <span style={{ fontSize: 15 * kp, fontWeight: 900, letterSpacing: -0.5, color: INK }}>
      산타<span style={{ color: C.red }}>컷</span>
    </span>
    <span style={{ fontSize: 10 * kp, fontWeight: 800, color: "#747a74", border: "1px solid #c9ccc7", borderRadius: 999, padding: `${2 * kp}px ${8 * kp}px` }}>예시</span>
  </div>
);

/** 분석 대기 화면: 덱을 끝까지 다 만들면 바로 결과로 넘어간다(screens.tsx analysisTitles.RECAP / analysisNotes.RECAP). */
export const WaitingPage: React.FC = () => {
  const frame = useCurrentFrame();
  const pose = motion[(frame * 1 + 120) % motion.length];
  return (
    <div style={{ width: SCREEN_W, height: SCREEN_H, boxSizing: "border-box", padding: `${18 * kp}px ${18 * kp}px 0`, background: "#f3f4f2", flex: "0 0 auto", color: INK }}>
      <AppBar />
      <svg viewBox="0 -280 570 610" fill="none" style={{ display: "block", width: "100%", height: 300 * kp, marginTop: 40 * kp }}>
        <g transform="translate(40 25) scale(.86)">
          <Dancer pose={pose} offsetX={-139} />
          <Dancer pose={pose} offsetX={139} rudolph />
        </g>
      </svg>
      <h2 style={{ margin: `${18 * kp}px 0 0`, textAlign: "center", fontSize: 22 * kp, fontWeight: 800, letterSpacing: "-0.04em" }}>산타가 리캡 카드를 만드는 중.</h2>
      <p style={{ margin: `${10 * kp}px ${10 * kp}px 0`, textAlign: "center", fontSize: 13 * kp, lineHeight: 1.55, color: "#62625b", wordBreak: "keep-all" }}>판정은 나왔어요. 카드 덱을 끝까지 다 만들면 바로 결과로 넘어가요.</p>
    </div>
  );
};

/** 결과 화면의 심판 덱 부분: 지금 카드 N / 12, 목차, 진행 막대(착한 짓 칸 빨강·나쁜 짓 칸 먹색), 무대 위 카드 한 장. */
export const DeckPage: React.FC<{ deck: JCard[]; at: number }> = ({ deck, at }) => {
  const card = deck[at];
  const cardW = 290 * kp;
  return (
    <div style={{ width: SCREEN_W, height: SCREEN_H, boxSizing: "border-box", padding: `${14 * kp}px ${18 * kp}px 0`, background: "#f3f4f2", flex: "0 0 auto", color: "#25221e", overflow: "hidden" }}>
      <AppBar />
      <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", height: 40 * kp, padding: `0 ${2 * kp}px` }}>
        <strong style={{ fontSize: 18 * kp, fontWeight: 750, letterSpacing: "-0.03em" }}>
          <span style={{ marginRight: 8 * kp, color: "#625a51", fontSize: 12 * kp, fontWeight: 600 }}>지금 카드</span>
          {String(at + 1).padStart(2, "0")}
          <i style={{ margin: `0 ${3 * kp}px`, color: "#b2a89c", fontSize: 14 * kp, fontStyle: "normal", fontWeight: 400 }}>/</i>
          {String(deck.length).padStart(2, "0")}
        </strong>
        <span style={{ padding: `${7 * kp}px ${14 * kp}px`, border: "1px solid #d9dcd7", borderRadius: 999, background: "#fff", fontSize: 13 * kp, fontWeight: 700 }}>목차 ⌄</span>
      </div>
      <div style={{ display: "flex", gap: 3 * kp, height: 14 * kp, alignItems: "center", marginBottom: 9 * kp }}>
        {deck.map((c, i) => {
          const side = c.kind === "NICE_TOP" ? "nice" : c.kind === "NAUGHTY_TOP" ? "naughty" : null;
          const done = i < at;
          const active = i === at;
          const bg = active ? (side === "naughty" ? "#242424" : "#c93429") : done ? (side === "nice" ? "#d9362b" : side === "naughty" ? "#242424" : "#8f8a83") : "#d7dad5";
          return <span key={i} style={{ flex: 1, height: (active ? 8 : 5) * kp, borderRadius: 3 * kp, background: bg }} />;
        })}
      </div>
      <div style={{ padding: `${8 * kp}px 0`, border: "1px solid #e1e3df", borderRadius: 20 * kp, background: "#e9ebe8", display: "flex", justifyContent: "center" }}>
        <div style={{ boxShadow: `0 ${10 * kp}px ${25 * kp}px #1f29231c`, borderRadius: 16 * kp }}>
          <JudgmentCard card={card} width={cardW} />
        </div>
      </div>
    </div>
  );
};

// ---------------------------------------------------------------- 결과 화면 판정 패널(GiftVerdict)
export const GiftVerdict: React.FC<{ p: Person; k?: number; pressAt?: number }> = ({ p, k = kp, pressAt }) => {
  const frame = useCurrentFrame();
  const g = gift(p);
  const fg = g ? INK : "#fff";
  const sub = g ? "#747a74" : "#c7c7c7";
  const rule = g ? "#e5e7e3" : "#505050";
  const press = pressAt === undefined ? 1 : interpolate(frame, [pressAt, pressAt + 3, pressAt + 7], [1, 0.94, 1], clamp);
  const rows: Array<[string, string, boolean?]> = [
    ["선물 판정", g ? "선물 받을 수 있어요" : "올해 선물은 없어요"],
    ["전체 등수", rankLabel(p)],
    ["선물 순서", orderLabel(p)],
  ];
  if (g && p.arrival) rows.push(["선물 도착 예정", p.arrival, true]);
  return (
    <section style={{ padding: `0 ${22 * k}px ${22 * k}px`, border: `1px solid ${g ? "#e1e3df" : "#292929"}`, borderRadius: 18 * k, background: g ? "#fff" : "#292929", color: fg, boxShadow: `0 ${8 * k}px ${24 * k}px #1f29230d` }}>
      <div style={{ display: "flex", alignItems: "baseline", justifyContent: "space-between", margin: `${20 * k}px 0 ${18 * k}px` }}>
        <span style={{ color: g ? RED : "#e9dfd8", fontSize: 11 * k, fontWeight: 700, letterSpacing: "0.035em" }}>2026 산타컷 판정</span>
        <span style={{ padding: `${7 * k}px ${11 * k}px`, borderRadius: 999, background: g ? "#f8eded" : "#fff", color: g ? RED : "#292929", fontSize: 23 * k, fontWeight: 800, letterSpacing: "-0.04em", lineHeight: 1.1 }}>
          {p.score}
          <small style={{ fontSize: 11 * k, marginLeft: 2 * k }}>점</small>
        </span>
      </div>
      <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", gap: 8 * k, marginBottom: 20 * k }}>
        <h2 style={{ margin: 0, color: fg, fontSize: 44 * k, fontWeight: 800, lineHeight: 1.18, letterSpacing: "-0.055em" }}>{verdictWord(p)}</h2>
        <div style={{ flex: `0 0 ${76 * k}px`, height: 64 * k, display: "flex", alignItems: "center", justifyContent: "center" }}>
          <Santa width={76 * k} freed={g ? 1 : 0} />
        </div>
      </div>
      <div style={{ display: "flex", alignItems: "center", gap: 6 * k, minHeight: 50 * k, margin: `${-12 * k}px 0 ${18 * k}px`, padding: `${12 * k}px ${16 * k}px`, boxSizing: "border-box", border: `1px solid ${g ? RED : "#fff"}`, borderRadius: 10 * k, background: g ? RED : "#fff", color: g ? "#fff" : "#292929", fontSize: 14 * k, fontWeight: 700, transform: `scale(${press})` }}>
        결론 카드 공유하기 <span>↗</span>
      </div>
      <div style={{ borderTop: `1px solid ${g ? "#daddd8" : "#5c5c5c"}` }}>
        {rows.map(([label, value, delivery], i) => (
          <div key={label} style={{ display: "flex", alignItems: "center", justifyContent: "space-between", gap: 10 * k, minHeight: 58 * k, padding: `${12 * k}px 0`, boxSizing: "border-box", borderTop: i ? `1px solid ${rule}` : "none" }}>
            <span style={{ color: sub, fontSize: 12 * k, fontWeight: 600, whiteSpace: "nowrap" }}>{label}</span>
            <strong style={{ maxWidth: 230 * k, textAlign: "right", color: delivery ? "#a62926" : g ? "#2d302d" : "#fff", fontSize: 17 * k, fontWeight: 700, letterSpacing: "-0.025em", lineHeight: 1.35, wordBreak: "keep-all" }}>{value}</strong>
          </div>
        ))}
      </div>
      <p style={{ margin: `${12 * k}px 0 0`, color: g ? "#777d77" : "#c7c7c7", fontSize: 12 * k, fontWeight: 500, lineHeight: 1.55 }}>{g ? "산타의 배송 명단에 올랐어요." : "다음 크리스마스에는 다시 도전해 봐요."}</p>
    </section>
  );
};

/** 결과 화면 첫 화면: 머리줄 + 판정 패널(공유 버튼은 판정 제목 바로 아래) */
export const ResultPage: React.FC<{ p: Person; pressAt?: number }> = ({ p, pressAt }) => (
  <div style={{ width: SCREEN_W, height: SCREEN_H, boxSizing: "border-box", padding: `${14 * kp}px ${18 * kp}px 0`, background: "#f3f4f2", flex: "0 0 auto" }}>
    <AppBar />
    <div style={{ height: 10 * kp }} />
    <GiftVerdict p={p} pressAt={pressAt} />
  </div>
);

// ---------------------------------------------------------------- 휴대폰 틀
/** pages를 차례로 보여 주는 휴대폰. swipes[i] 프레임에 손가락이 톡 누르고 i+1번째 화면으로 바로 바뀐다.
 * 제품 심판 덱은 카드 넘김·뒤집기 움직임 없이 즉시 바뀌므로(judgment-cards.tsx "no reveal motion") 미끄러지는 동작을 넣지 않는다. */
export const Phone: React.FC<{ pages: React.ReactNode[]; swipes?: number[]; delay?: number; tilt?: number }> = ({ pages, swipes = [], delay = 0, tilt = -2 }) => {
  const frame = useCurrentFrame();
  const enter = interpolate(frame, [delay, delay + 14], [500, 0], { ...clamp, easing: (t) => 1 - Math.pow(1 - t, 3) });
  const at = swipes.filter((s) => frame >= s).length;
  const swipe = swipes.find((s) => frame >= s - 5 && frame < s + 5);
  const tapScale = swipe === undefined ? 0 : interpolate(frame, [swipe - 5, swipe, swipe + 5], [1.3, 0.85, 1.15], clamp);
  return (
    <div style={{ width: SCREEN_W + 40, height: SCREEN_H + 66, boxSizing: "border-box", borderRadius: 64, background: "#1d1d1d", padding: "33px 20px", boxShadow: "0 30px 60px rgba(0,0,0,.18)", transform: `translateY(${enter}px) rotate(${tilt}deg)`, position: "relative" }}>
      <div style={{ position: "absolute", top: 12, left: "50%", width: 120, height: 12, marginLeft: -60, borderRadius: 6, background: "#000" }} />
      <div style={{ width: SCREEN_W, height: SCREEN_H, borderRadius: 40, overflow: "hidden", position: "relative", background: "#f3f4f2" }}>
        {pages[Math.min(at, pages.length - 1)]}
        {swipe !== undefined ? <div style={{ position: "absolute", top: 560, left: 380, width: 70, height: 70, borderRadius: "50%", background: "rgba(36,36,36,.25)", border: "3px solid rgba(255,255,255,.8)", transform: `scale(${tapScale})` }} /> : null}
      </div>
    </div>
  );
};

// ---------------------------------------------------------------- 결론 카드 공유 이미지(ConclusionPoster, 9:16 판정서)
export const ConclusionPoster: React.FC<{ p: Person; width?: number }> = ({ p, width = 540 }) => {
  const s = width / 360;
  const g = gift(p);
  const ink = "#f7efe2";
  const accent = g ? "#ecc98a" : "#e6a77d";
  const rule = "rgba(247, 239, 226, .2)";
  const facts: Array<[string, string]> = [
    ["전체 등수", rankLabel(p)],
    ["선물 순서", orderLabel(p)],
    ["선물 도착 예정", g ? p.arrival ?? "시간을 정하고 있어요" : "해당 없음"],
    [g ? "받을 선물" : "받을 것", g ? giftName(p) : "석탄 한 덩이"],
  ];
  return (
    <div
      style={{
        position: "relative", overflow: "hidden", boxSizing: "border-box", width, height: 640 * s, padding: `${30 * s}px ${28 * s}px ${26 * s}px`, display: "flex", flexDirection: "column", color: ink, letterSpacing: "-0.01em",
        background: g
          ? "radial-gradient(120% 70% at 100% 0%, rgba(255,196,140,.22) 0%, rgba(255,196,140,0) 55%), linear-gradient(168deg, #a11d1f 0%, #74121a 58%, #4c0b12 100%)"
          : "radial-gradient(120% 70% at 100% 0%, rgba(230,167,125,.16) 0%, rgba(230,167,125,0) 55%), linear-gradient(168deg, #33312e 0%, #1f1e1c 60%, #121110 100%)",
      }}
    >
      <header style={{ display: "flex", justifyContent: "space-between", alignItems: "baseline", paddingBottom: 12 * s, borderBottom: `1px solid ${rule}`, fontSize: 10 * s, fontWeight: 600 }}>
        <span style={{ letterSpacing: "0.2em", color: accent }}>SANTA CUT</span>
        <span style={{ fontWeight: 500, color: "rgba(247,239,226,.72)" }}>2026 산타 판정서</span>
      </header>
      <div style={{ alignSelf: "flex-start", marginTop: 40 * s, padding: `${4 * s}px ${10 * s}px ${5 * s}px`, border: `1px solid ${accent}`, borderRadius: 999, fontSize: 11 * s, fontWeight: 600, color: accent }}>{g ? "선물 명단 등재" : "석탄 배송 확정"}</div>
      <h2 style={{ margin: `${16 * s}px 0 0`, fontSize: 58 * s, lineHeight: 1.04, fontWeight: 800, letterSpacing: "-0.03em" }}>{verdictWord(p)}</h2>
      <p style={{ margin: `${16 * s}px 0 0`, fontSize: 17 * s, lineHeight: 1.35, fontWeight: 500, color: "rgba(247,239,226,.82)" }}>{p.type}</p>
      <div style={{ display: "flex", alignItems: "flex-end", justifyContent: "space-between", gap: 12 * s, marginTop: 40 * s }}>
        <div>
          <span style={{ display: "block", fontSize: 11 * s, fontWeight: 500, color: "rgba(247,239,226,.6)" }}>산타 점수</span>
          <p style={{ margin: `${2 * s}px 0 0`, fontSize: 72 * s, lineHeight: 1, fontWeight: 300, letterSpacing: "-0.05em", whiteSpace: "nowrap" }}>
            {p.score}
            <small style={{ marginLeft: 4 * s, fontSize: 18 * s, fontWeight: 500, letterSpacing: 0, color: accent }}>점</small>
          </p>
        </div>
        <div style={{ width: 76 * s, height: 76 * s, display: "flex", alignItems: "center", justifyContent: "center" }}>
          <Santa width={76 * s} freed={g ? 1 : 0} />
        </div>
      </div>
      <dl style={{ margin: `${34 * s}px 0 0`, padding: 0, borderTop: `1px solid ${rule}` }}>
        {facts.map(([dt, dd]) => (
          <div key={dt} style={{ display: "flex", justifyContent: "space-between", alignItems: "baseline", gap: 12 * s, padding: `${13 * s}px 0`, borderBottom: `1px solid ${rule}` }}>
            <dt style={{ flex: "none", fontSize: 12 * s, fontWeight: 400, color: "rgba(247,239,226,.62)" }}>{dt}</dt>
            <dd style={{ margin: 0, fontSize: 15 * s, fontWeight: 600, letterSpacing: "-0.02em", textAlign: "right", wordBreak: "keep-all" }}>{dd}</dd>
          </div>
        ))}
      </dl>
      <footer style={{ marginTop: "auto", display: "flex", justifyContent: "space-between", alignItems: "baseline", fontSize: 12 * s, fontWeight: 600 }}>
        <span>너도 산타 판정 받아 봐</span>
        <span style={{ fontWeight: 500, color: accent }}>santacut.me</span>
      </footer>
      <span style={{ position: "absolute", top: 58 * s, right: 26 * s, padding: `${2 * s}px ${8 * s}px`, border: "1px solid rgba(247,239,226,.5)", borderRadius: 999, fontSize: 10 * s, fontWeight: 700, color: "rgba(247,239,226,.8)" }}>예시</span>
    </div>
  );
};
