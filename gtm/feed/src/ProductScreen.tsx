import React from "react";
import { interpolate, useCurrentFrame } from "remotion";
import { C } from "./brand";
import { clamp, Santa, Stamp, usePop } from "./components";
import { CUT, cutGap, gift, giftName, num, orderLabel, Person, rankLabel, typeLine, verdictWord } from "./data";

// 지금 제품 화면(main)의 생김새를 Remotion으로 옮긴 근사치. 데이터는 지어낸 예시다.
// - 결과 화면 맨 위 판정 패널: frontend/src/components/flow/result-extras.tsx GiftVerdict, result-polish.css .flow-gift-verdict*
// - 판정 카드(심판 덱): frontend/src/components/flow/judgment-cards.tsx JudgmentFace, result-polish.css .flow-judge-*
// - 결론 카드 공유 이미지: result-extras.tsx ConclusionPoster, result-polish.css .flow-conclusion-poster*

export const SCREEN_W = 520;
export const SCREEN_H = 924;
const RED = "#b7352e";
const INK = "#242424";

// ---------------------------------------------------------------- 결과 화면 판정 패널(GiftVerdict)
const kp = SCREEN_W / 360; // 360px 폰 화면 → 520px

export const GiftVerdict: React.FC<{ p: Person; k?: number; pressAt?: number; foot?: boolean }> = ({ p, k = kp, pressAt, foot = true }) => {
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
      {foot ? <p style={{ margin: `${12 * k}px 0 0`, color: g ? "#777d77" : "#c7c7c7", fontSize: 12 * k, fontWeight: 500, lineHeight: 1.55 }}>{g ? "산타의 배송 명단에 올랐어요." : "다음 크리스마스에는 다시 도전해 봐요."}</p> : null}
    </section>
  );
};

/** 결과 화면 첫 화면: 머리줄 + 판정 패널 */
export const ResultPage: React.FC<{ p: Person; pressAt?: number }> = ({ p, pressAt }) => (
  <div style={{ width: SCREEN_W, height: SCREEN_H, boxSizing: "border-box", padding: `${26 * kp}px ${14 * kp}px 0`, background: "#f6f6f4", flex: "0 0 auto" }}>
    <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 12 * kp, padding: `0 ${4 * kp}px` }}>
      <span style={{ fontSize: 15 * kp, fontWeight: 900, letterSpacing: -0.5, color: INK }}>
        산타<span style={{ color: C.red }}>컷</span>
      </span>
      <span style={{ fontSize: 10 * kp, fontWeight: 800, color: "#747a74", border: "1px solid #c9ccc7", borderRadius: 999, padding: `${2 * kp}px ${8 * kp}px` }}>예시</span>
    </div>
    <GiftVerdict p={p} pressAt={pressAt} />
  </div>
);

// ---------------------------------------------------------------- 판정 카드(JudgmentFace)
const kc = SCREEN_W / 340; // 340px 카드 → 520px

export type JCard =
  | { kind: "JUDGMENT"; p: Person }
  | { kind: "NICE_TOP" | "NAUGHTY_TOP"; ordinal: 1 | 2; label: string; chip: string; quote: string; sentAt: string; line: string }
  | { kind: "SCORE_BREAKDOWN"; p: Person; items: Array<{ name: string; score: number; weight: number }> }
  | { kind: "ROOM_TITLES"; titles: Array<{ title: string; rank: number; of: number; value: string }> }
  | { kind: "GIFT_SENTENCE"; p: Person }
  | { kind: "GROUP_TABLE"; rows: Array<{ who: string; p: Person; self?: boolean; quick?: string }> };

const KIND_NAME: Record<JCard["kind"], string> = {
  JUDGMENT: "산타의 판정", NICE_TOP: "착한 짓", NAUGHTY_TOP: "나쁜 짓", SCORE_BREAKDOWN: "점수 계산서", ROOM_TITLES: "방 안 칭호", GIFT_SENTENCE: "최종 선고", GROUP_TABLE: "우리 방 판결표",
};

const Big: React.FC<{ value: string; unit?: string; color?: string }> = ({ value, unit, color }) => {
  const len = Array.from(value).length;
  const size = len > 8 ? 40 : len > 5 ? 54 : 68;
  return (
    <p style={{ margin: 0, display: "flex", alignItems: "baseline", gap: 4 * kc, lineHeight: 1, color }}>
      <b style={{ fontSize: size * kc, fontWeight: 900, letterSpacing: "-0.04em", lineHeight: 1.1, whiteSpace: len > 8 ? "normal" : "nowrap", wordBreak: "keep-all" }}>{value}</b>
      {unit ? <span style={{ fontSize: 16 * kc, fontWeight: 800 }}>{unit}</span> : null}
    </p>
  );
};
const eyebrow = (dark?: boolean): React.CSSProperties => ({ margin: 0, fontSize: 13 * kc, fontWeight: 700, color: dark ? "#e9e4df" : "#6f6b67" });
const lineStyle: React.CSSProperties = { margin: 0, fontSize: 15 * kc, fontWeight: 700, lineHeight: 1.4, wordBreak: "keep-all" };
const small = (dark?: boolean): React.CSSProperties => ({ margin: 0, fontSize: 12 * kc, lineHeight: 1.4, color: dark ? "#d7d3cf" : "#6f6b67", wordBreak: "keep-all" });
const chipStyle = (dark?: boolean): React.CSSProperties => ({ alignSelf: "flex-start", padding: `${4 * kc}px ${10 * kc}px`, borderRadius: 999, background: dark ? "#ffffff1f" : "#f8eeeb", fontSize: 12 * kc, fontWeight: 800 });
const VerdictStamp: React.FC<{ g: boolean }> = ({ g }) => (
  <span style={{ padding: `${3 * kc}px ${8 * kc}px`, border: "2px solid currentColor", borderRadius: 6 * kc, fontSize: 12 * kc, fontWeight: 900, transform: "rotate(-6deg)", color: g ? "#2f7d4a" : "#ff8a65", whiteSpace: "nowrap" }}>{g ? "선물 명단 등재" : "석탄 배송 확정"}</span>
);

// 착한 짓·나쁜 짓 표식(제품 recap-cards.tsx SideMark: 리본 / 석탄 덩이)
const SideMark: React.FC<{ side: "NICE" | "NAUGHTY"; size: number }> = ({ side, size }) =>
  side === "NICE" ? (
    <svg width={size} height={size} viewBox="0 0 16 16" fill="none"><path d="M8 7C5 6.6 3 5.4 3 3.7 3 2.7 3.8 2 4.6 2 6.6 2 8 5 8 7Zm0 0c3-.4 5-1.6 5-3.3C13 2.7 12.2 2 11.4 2 9.4 2 8 5 8 7Zm0 0-3 7m3-7 3 7" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" /></svg>
  ) : (
    <svg width={size} height={size} viewBox="0 0 16 16" fill="none"><path d="M2 13c.6-2.6 2.4-4 4.4-4 1-1.8 3.8-2.1 5.2-.4 2 0 3.4 1.8 3 4.4Z" fill="currentColor" /><path d="M5 9c.3-1.8 1.7-2.8 3.3-2.6" stroke="currentColor" strokeWidth="1.4" strokeLinecap="round" /></svg>
  );

const Body: React.FC<{ card: JCard; dark: boolean }> = ({ card, dark }) => {
  switch (card.kind) {
    case "JUDGMENT": {
      const g = gift(card.p);
      return (
        <>
          <p style={eyebrow(dark)}>산타가 올해 대화를 다 읽고 내린 결론</p>
          <div style={{ display: "flex", alignItems: "center", gap: 8 * kc, flexWrap: "wrap" }}>
            <h3 style={{ margin: 0, fontSize: 52 * kc, fontWeight: 900, letterSpacing: "-0.05em", lineHeight: 1, color: g ? "#c93429" : "#ffd166" }}>{verdictWord(card.p)}</h3>
            <VerdictStamp g={g} />
          </div>
          <p style={{ margin: 0, display: "flex", alignItems: "baseline", gap: 8 * kc }}>
            <span style={{ fontSize: 12 * kc, fontWeight: 700, opacity: 0.7 }}>유형</span>
            <b style={{ fontSize: 20 * kc, fontWeight: 900 }}>{card.p.type}</b>
          </p>
          <Big value={card.p.score} unit="점" />
          <p style={{ ...chipStyle(dark), margin: 0 }}>선물 컷 {CUT} · {cutGap(card.p)}</p>
          <p style={lineStyle}>{typeLine(card.p)}</p>
          <p style={small(dark)}>{rankLabel(card.p)}</p>
        </>
      );
    }
    case "NICE_TOP":
    case "NAUGHTY_TOP": {
      // 나쁜 짓 카드는 검은 바탕(.flow-judge-card.is-naughty-top): 제목 흰색, 큰 숫자 #ff7a6e, 한 줄 #e9e6df, 말풍선은 흰 바탕·그림자 없음.
      const naughty = card.kind === "NAUGHTY_TOP";
      return (
        <>
          <h3 style={{ margin: 0, fontSize: 22 * kc, fontWeight: 900, lineHeight: 1.2, letterSpacing: "-0.03em", color: naughty ? "#fff" : undefined }}>{card.label}</h3>
          <Big value={card.chip} color={naughty ? "#ff7a6e" : undefined} />
          <figure style={{ margin: 0, padding: `${10 * kc}px ${12 * kc}px`, borderRadius: `${14 * kc}px ${14 * kc}px ${14 * kc}px ${4 * kc}px`, background: "#fff", color: naughty ? "#161514" : INK, boxShadow: naughty ? "none" : `0 ${1 * kc}px 0 #31231d22` }}>
            <blockquote style={{ margin: 0, fontSize: 15 * kc, fontWeight: 700, lineHeight: 1.4, wordBreak: "keep-all" }}>{card.quote}</blockquote>
            <figcaption style={{ display: "flex", gap: 8 * kc, marginTop: 6 * kc, fontSize: 11 * kc, color: "#62625b" }}>
              <span>본인</span>
              <span>{card.sentAt}</span>
            </figcaption>
          </figure>
          <p style={{ ...lineStyle, color: naughty ? "#e9e6df" : undefined }}>{card.line}</p>
        </>
      );
    }
    case "SCORE_BREAKDOWN": {
      const total = card.items.reduce((s, it) => s + (it.score * it.weight) / 100, 0);
      return (
        <>
          <Big value={total.toFixed(2)} unit="점" />
          <p style={lineStyle}>선물 컷 {CUT}점과 {cutGap(card.p)}점 차이</p>
          <ol style={{ display: "flex", flexDirection: "column", gap: 4 * kc, margin: 0, padding: 0, listStyle: "none", fontSize: 12 * kc }}>
            {card.items.map((it) => (
              <li key={it.name} style={{ display: "grid", gridTemplateColumns: "1fr auto auto", gap: 8 * kc, alignItems: "baseline", paddingBottom: 3 * kc, borderBottom: "1px dashed #31231d33" }}>
                <span>{it.name}</span>
                <em style={{ fontStyle: "normal", opacity: 0.7 }}>{it.score} × {it.weight}%</em>
                <b>{((it.score * it.weight) / 100).toFixed(2)}</b>
              </li>
            ))}
          </ol>
          <p style={small()}>{`(${card.items.map((it) => `${it.name} ${it.score}×${it.weight}`).join(" + ")}) ÷ 100 = ${total.toFixed(2)}`}</p>
        </>
      );
    }
    case "ROOM_TITLES": {
      const [head, ...rest] = card.titles;
      return (
        <>
          <p style={eyebrow()}>이 방에서만 비교했어요</p>
          <h3 style={{ margin: 0, fontSize: 40 * kc, fontWeight: 900, color: "#d9362b", letterSpacing: "-0.03em", lineHeight: 1.2 }}>{head.title}</h3>
          <Big value={`${head.rank}등`} unit={`/ ${head.of}명`} />
          <p style={lineStyle}>{head.value}</p>
          <ul style={{ display: "flex", flexWrap: "wrap", gap: 6 * kc, margin: 0, padding: 0, listStyle: "none" }}>
            {rest.map((t) => (
              <li key={t.title} style={{ padding: `${3 * kc}px ${8 * kc}px`, borderRadius: 999, background: "#f8eeeb", fontSize: 12 * kc, fontWeight: 700 }}>
                {t.title} {t.rank}/{t.of}
              </li>
            ))}
          </ul>
        </>
      );
    }
    case "GIFT_SENTENCE": {
      const g = gift(card.p);
      const name = giftName(card.p);
      return (
        <>
          <p style={eyebrow()}>산타 법정 · 선고</p>
          <p style={small()}>위 증거를 모두 살펴 본인에게 다음과 같이 선고한다</p>
          <h3 style={{ margin: 0, fontSize: (Array.from(name).length > 9 ? 38 : 50) * kc, fontWeight: 900, lineHeight: 1.08, letterSpacing: "-0.04em", color: g ? "#c93429" : "#31231d", wordBreak: "keep-all" }}>{name}</h3>
          {g && card.p.arrival ? (
            <p style={{ margin: 0, display: "flex", flexDirection: "column", gap: 2 * kc }}>
              <span style={{ fontSize: 12 * kc, fontWeight: 700, opacity: 0.7 }}>도착</span>
              <b style={{ fontSize: 18 * kc, fontWeight: 900 }}>{card.p.arrival}</b>
            </p>
          ) : null}
          <p style={lineStyle}>{g ? `${name} 당첨, 내년에도 이만큼만 하자` : "석탄 배송 확정, 굴뚝 청소하고 기다려"}</p>
          <p style={{ margin: 0, fontSize: 14 * kc, fontWeight: 900, letterSpacing: "0.3em", color: "#b7352e" }}>탕 탕 탕</p>
        </>
      );
    }
    case "GROUP_TABLE":
      return (
        <>
          <Big value={String(card.rows.length)} unit="명의 판결" />
          <table style={{ width: "100%", borderCollapse: "collapse", fontSize: 12 * kc }}>
            <thead>
              <tr>
                {["누구", "판정", "점수"].map((h, i) => (
                  <th key={h} style={{ padding: `${4 * kc}px ${3 * kc}px`, fontSize: 11 * kc, opacity: 0.65, textAlign: i === 2 ? "right" : "left", borderBottom: "1px solid #31231d1f" }}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {card.rows.map((r) => {
                const g = gift(r.p);
                return (
                  <tr key={r.who} style={{ background: r.self ? "#ffe5a7" : "transparent" }}>
                    <th style={{ padding: `${4 * kc}px ${3 * kc}px`, textAlign: "left", borderBottom: "1px solid #31231d1f", fontWeight: 800 }}>
                      {r.who}
                      <small style={{ display: "block", fontSize: 10 * kc, fontWeight: 500, opacity: 0.7 }}>{r.p.type}</small>
                    </th>
                    <td style={{ padding: `${4 * kc}px ${3 * kc}px`, borderBottom: "1px solid #31231d1f", color: g ? "#c93429" : "#6b6863", fontWeight: g ? 800 : 600, whiteSpace: "nowrap" }}>{verdictWord(r.p)}</td>
                    <td style={{ padding: `${4 * kc}px ${3 * kc}px`, borderBottom: "1px solid #31231d1f", textAlign: "right", fontWeight: 800, whiteSpace: "nowrap" }}>{r.self ? r.p.score : r.quick ?? `간이 ${Math.round(Number(r.p.score))}점`}</td>
                  </tr>
                );
              })}
            </tbody>
          </table>
          <p style={small()}>본인 줄은 실제 채점 점수예요. 다른 사람 줄은 서버가 센 통계로 낸 규칙 기반 간이 판정이에요.</p>
        </>
      );
  }
};

/** 판정 카드 한 장(폰 화면 크기) */
// 카드 바탕(result-polish.css): 기본 크림 #fffaf0, 석탄 판정 카드 #2a2927, 나쁜 짓 카드 검정 #161514.
export const JudgmentPage: React.FC<{ card: JCard }> = ({ card }) => {
  const coal = card.kind === "JUDGMENT" && !gift(card.p);
  const naughty = card.kind === "NAUGHTY_TOP";
  const dark = coal || naughty;
  const side = card.kind === "NICE_TOP" ? "NICE" : card.kind === "NAUGHTY_TOP" ? "NAUGHTY" : null;
  const name = side && "ordinal" in card ? `${KIND_NAME[card.kind]} ${card.ordinal}위` : KIND_NAME[card.kind];
  const bg = naughty ? "#161514" : coal ? "#2a2927" : "#fffaf0";
  const tag = <span style={{ marginLeft: "auto", fontSize: 10 * kc, fontWeight: 800, color: dark ? "#d7d3cf" : "#77716d", border: `1px solid ${dark ? "#777" : "#d9d4cf"}`, borderRadius: 999, padding: `${1 * kc}px ${7 * kc}px` }}>예시</span>;
  return (
    <div style={{ width: SCREEN_W, height: SCREEN_H, boxSizing: "border-box", display: "flex", flexDirection: "column", padding: `${30 * kc}px ${20 * kc}px 0`, background: bg, color: dark ? "#f6f3ea" : "#292725", flex: "0 0 auto" }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
        <span style={{ fontSize: 13 * kc, fontWeight: 900, letterSpacing: -0.5 }}>산타컷</span>
        <span style={{ fontSize: 12 * kc, fontWeight: 700, color: dark ? "#f6f3ea" : "#77716d" }}>{card.kind === "GROUP_TABLE" ? "santacut.me ✳" : "산타 심판 2026"}</span>
      </div>
      {side ? (
        // 착한 짓은 빨간 알약(.flow-recap-side.is-nice), 나쁜 짓은 흰 테두리 알약을 -4도 기울임(.is-naughty)
        <div style={{ margin: `${14 * kc}px 0 0`, display: "flex", alignItems: "center" }}>
          <p style={{ margin: 0, display: "inline-flex", alignItems: "center", gap: 6 * kc, padding: `${5 * kc}px ${11 * kc}px ${5 * kc}px ${9 * kc}px`, border: `${2 * kc}px solid ${naughty ? "#fff" : "#d9362b"}`, borderRadius: 999, background: naughty ? "transparent" : "#d9362b", color: "#fff", fontSize: 13 * kc, fontWeight: 900, lineHeight: 1.25, transform: naughty ? "rotate(-4deg)" : "none", transformOrigin: "left center" }}>
            <SideMark side={side} size={16 * kc} />
            {name}
          </p>
          {tag}
        </div>
      ) : (
        <p style={{ margin: `${14 * kc}px 0 0`, display: "flex", alignItems: "center", gap: 5 * kc, color: dark ? "#ffd166" : RED, fontSize: 13 * kc, fontWeight: 800 }}>
          {name}
          {tag}
        </p>
      )}
      <div style={{ display: "flex", flex: 1, flexDirection: "column", justifyContent: "center", gap: 12 * kc, paddingBottom: 10 * kc }}>
        <Body card={card} dark={dark} />
      </div>
      <p style={{ margin: `0 ${-20 * kc}px`, padding: 9 * kc, borderTop: `1px solid ${naughty ? "#ffffff26" : coal ? "#ffffff2e" : "#eee9e5"}`, background: naughty ? "#0b0b0a" : coal ? "#0000002e" : bg, color: dark ? "#ffffffb3" : "#8c8580", textAlign: "center", fontSize: 8 * kc, letterSpacing: "0.13em" }}>SANTA CUT · 착한 아이·나쁜 아이 심판 2026</p>
    </div>
  );
};

// ---------------------------------------------------------------- 휴대폰 틀
/** pages를 차례로 보여 주는 휴대폰. swipes[i] 프레임에 손가락이 오른쪽을 톡 누르고 i+1번째 화면으로 바로 바뀐다.
 * 제품 심판 덱은 카드 넘김·뒤집기 움직임 없이 즉시 바뀌므로(judgment-cards.tsx "no reveal motion") 미끄러지는 동작을 넣지 않는다. */
export const Phone: React.FC<{ pages: React.ReactNode[]; swipes?: number[]; delay?: number; tilt?: number }> = ({ pages, swipes = [], delay = 0, tilt = -2 }) => {
  const frame = useCurrentFrame();
  const enter = interpolate(frame, [delay, delay + 14], [500, 0], { ...clamp, easing: (t) => 1 - Math.pow(1 - t, 3) });
  const x = -SCREEN_W * swipes.filter((at) => frame >= at).length;
  const swipe = swipes.find((at) => frame >= at - 5 && frame < at + 5);
  const tapScale = swipe === undefined ? 0 : interpolate(frame, [swipe - 5, swipe, swipe + 5], [1.3, 0.85, 1.15], clamp);
  const tx = 400;
  return (
    <div style={{ width: SCREEN_W + 40, height: SCREEN_H + 66, boxSizing: "border-box", borderRadius: 64, background: "#1d1d1d", padding: "33px 20px", boxShadow: "0 30px 60px rgba(0,0,0,.18)", transform: `translateY(${enter}px) rotate(${tilt}deg)`, position: "relative" }}>
      <div style={{ position: "absolute", top: 12, left: "50%", width: 120, height: 12, marginLeft: -60, borderRadius: 6, background: "#000" }} />
      <div style={{ width: SCREEN_W, height: SCREEN_H, borderRadius: 40, overflow: "hidden", position: "relative", background: "#f6f6f4" }}>
        <div style={{ display: "flex", transform: `translateX(${x}px)` }}>{pages}</div>
        {swipe !== undefined ? <div style={{ position: "absolute", top: 600, left: tx, width: 70, height: 70, borderRadius: "50%", background: "rgba(36,36,36,.25)", border: "3px solid rgba(255,255,255,.8)", transform: `scale(${tapScale})` }} /> : null}
      </div>
    </div>
  );
};

// ---------------------------------------------------------------- 결론 카드 공유 이미지(ConclusionPoster, 9:16)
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


// ---------------------------------------------------------------- 릴스 장면용 판정 패널
/** 사람 이름표를 단 판정 패널(GiftVerdict). 떨어지듯 등장하고, stampDelay에 판정 도장이 찍힌다. */
export const VerdictCard: React.FC<{ p: Person; delay: number; width?: number; fromY?: number; stampDelay?: number; label?: string }> = ({ p, delay, width = 600, fromY = 300, stampDelay, label }) => {
  const pop = usePop(delay, 14);
  const g = gift(p);
  const k = width / 360;
  return (
    <div style={{ width, position: "relative", transform: `translateY(${(1 - pop) * fromY}px) rotate(${(1 - pop) * -8}deg)`, opacity: Math.min(1, pop * 1.6) }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 10, fontSize: 30, fontWeight: 900, color: C.ink }}>
        <span>{label ?? `${p.name}의 결과 화면`}</span>
        <span style={{ fontSize: 24, fontWeight: 800, border: `2px solid ${C.ink}`, borderRadius: 8, padding: "2px 12px", background: "#fff" }}>예시</span>
      </div>
      <GiftVerdict p={p} k={k} foot={false} />
      {stampDelay !== undefined ? (
        <Stamp text={g ? "선물 명단 등재" : "석탄 배송 확정"} delay={stampDelay} size={200 * (width / 600)} color={g ? C.red : C.coal} rotate={-12} style={{ position: "absolute", right: -30, top: 150 * (width / 600) }} />
      ) : null}
    </div>
  );
};
