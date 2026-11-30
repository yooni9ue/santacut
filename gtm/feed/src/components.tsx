import React from "react";
import { AbsoluteFill, interpolate, spring, useCurrentFrame, useVideoConfig } from "remotion";
import { C, FONT_BODY, FONT_HEAD, H, SAFE, W, ensureFonts } from "./brand";

ensureFonts();

export type ReelProps = { guides?: boolean };

// 0→1 스프링. delay는 프레임 단위.
export const usePop = (delay = 0, damping = 12) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  return spring({ frame: frame - delay, fps, config: { damping, stiffness: 180, mass: 0.7 } });
};

export const fade = (frame: number, from: number, to: number) =>
  interpolate(frame, [from, to], [0, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp" });

export const Paper: React.FC<{ children: React.ReactNode; guides?: boolean; bg?: string }> = ({ children, guides, bg = C.paper }) => (
  <AbsoluteFill style={{ background: bg, fontFamily: FONT_BODY, color: C.ink, overflow: "hidden" }}>
    {children}
    {guides ? <SafeGuides /> : null}
  </AbsoluteFill>
);

// QA용 안전 영역 표시. 렌더 영상에는 나오지 않는다(guides=false).
export const SafeGuides: React.FC = () => (
  <AbsoluteFill style={{ pointerEvents: "none" }}>
    <div style={{ position: "absolute", left: 0, top: 0, width: W, height: SAFE.top, background: "rgba(0,120,255,.25)" }} />
    <div style={{ position: "absolute", left: 0, bottom: 0, width: W, height: SAFE.bottom, background: "rgba(0,120,255,.25)" }} />
    <div style={{ position: "absolute", right: 0, top: H - SAFE.bottom - 520, width: SAFE.rightRail, height: 520, background: "rgba(255,0,180,.2)" }} />
    <div style={{ position: "absolute", left: SAFE.side, right: SAFE.side, top: SAFE.top, bottom: SAFE.bottom, border: "3px dashed rgba(0,120,255,.7)" }} />
  </AbsoluteFill>
);

export const Logo: React.FC<{ size?: number; style?: React.CSSProperties }> = ({ size = 54, style }) => (
  <div style={{ position: "relative", display: "inline-block", fontFamily: FONT_BODY, fontWeight: 900, fontSize: size, letterSpacing: -size * 0.06, color: C.ink, ...style }}>
    산타<span style={{ color: C.red }}>컷</span>
    <span style={{ position: "absolute", top: -size * 0.2, right: -size * 0.42, fontSize: size * 0.55, color: C.red, transform: "rotate(12deg)" }}>✳</span>
  </div>
);

export const TopBrand: React.FC = () => (
  <div style={{ position: "absolute", top: SAFE.top + 20, left: SAFE.side, display: "flex", alignItems: "center", gap: 22 }}>
    <Logo size={46} />
    <span style={{ fontSize: 26, fontWeight: 700, color: C.muted, marginLeft: 18 }}>팩폭 산타 심사국</span>
  </div>
);

// 큰 손글씨 자막. 한 줄씩 받는다. red 배열의 줄은 빨강.
export const BigCaption: React.FC<{
  lines: string[];
  red?: number[];
  top: number;
  size?: number;
  delay?: number;
  align?: "center" | "left";
  stagger?: number;
}> = ({ lines, red = [], top, size = 132, delay = 0, align = "center", stagger = 4 }) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  return (
    <div style={{ position: "absolute", top, left: SAFE.side, right: SAFE.side, textAlign: align }}>
      {lines.map((line, i) => {
        const p = spring({ frame: frame - delay - i * stagger, fps, config: { damping: 13, stiffness: 200, mass: 0.6 } });
        return (
          <div
            key={i}
            style={{
              fontFamily: FONT_HEAD,
              fontWeight: 700,
              fontSize: size,
              lineHeight: 1.08,
              letterSpacing: -size * 0.03,
              color: red.includes(i) ? C.red : C.ink,
              transform: `translateY(${(1 - p) * 60}px) scale(${0.85 + p * 0.15})`,
              opacity: Math.min(1, p * 1.4),
              whiteSpace: "nowrap",
              wordBreak: "keep-all",
            }}
          >
            {line}
          </div>
        );
      })}
    </div>
  );
};

// 작은 설명 자막(Pretendard).
export const SubCaption: React.FC<{ text: string; top: number; delay?: number; size?: number; color?: string }> = ({ text, top, delay = 0, size = 46, color = C.ink }) => {
  const frame = useCurrentFrame();
  const o = fade(frame, delay, delay + 8);
  return (
    <div style={{ position: "absolute", top, left: SAFE.side, right: SAFE.side, textAlign: "center", fontWeight: 800, fontSize: size, letterSpacing: -1.5, color, opacity: o, transform: `translateY(${(1 - o) * 20}px)`, whiteSpace: "pre-line", lineHeight: 1.3 }}>
      {text}
    </div>
  );
};

export const ExampleTag: React.FC<{ style?: React.CSSProperties }> = ({ style }) => (
  <span style={{ display: "inline-block", border: `2px solid ${C.ink}`, borderRadius: 8, padding: "4px 14px", fontSize: 26, fontWeight: 800, letterSpacing: -0.5, background: C.paper, ...style }}>예시</span>
);

// 도장. 쾅 찍히는 스케일 애니메이션.
export const Stamp: React.FC<{ text: string; sub?: string; delay: number; size?: number; color?: string; rotate?: number; style?: React.CSSProperties }> = ({
  text,
  sub,
  delay,
  size = 300,
  color = C.red,
  rotate = -14,
  style,
}) => {
  const frame = useCurrentFrame();
  const t = frame - delay;
  if (t < 0) return null;
  const scale = interpolate(t, [0, 4, 7, 10], [2.6, 0.92, 1.05, 1], { extrapolateRight: "clamp" });
  const o = interpolate(t, [0, 3], [0, 1], { extrapolateRight: "clamp" });
  return (
    <div
      style={{
        width: size,
        height: size,
        borderRadius: "50%",
        border: `${size * 0.035}px solid ${color}`,
        outline: `${size * 0.012}px solid ${color}`,
        outlineOffset: -size * 0.07,
        color,
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        justifyContent: "center",
        transform: `rotate(${rotate}deg) scale(${scale})`,
        opacity: o * 0.92,
        textAlign: "center",
        background: "rgba(255,255,255,.55)",
        ...style,
      }}
    >
      <div style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: size * 0.24, lineHeight: 1.0, letterSpacing: -2, padding: "0 8%", wordBreak: "keep-all" }}>{text}</div>
      {sub ? <div style={{ fontSize: size * 0.075, fontWeight: 800, marginTop: size * 0.03, letterSpacing: 1 }}>{sub}</div> : null}
    </div>
  );
};

// 일반적인 말풍선(특정 메신저 UI를 흉내 내지 않는 회색/먹색 풍선).
export const Bubble: React.FC<{ text: string; mine?: boolean; name?: string; delay: number; maxWidth?: number; size?: number }> = ({ text, mine, name, delay, maxWidth = 640, size = 44 }) => {
  const p = usePop(delay, 14);
  if (p <= 0.001) return <div style={{ height: 0 }} />;
  return (
    <div style={{ display: "flex", flexDirection: "column", alignItems: mine ? "flex-end" : "flex-start", transform: `scale(${0.7 + 0.3 * p})`, opacity: p, transformOrigin: mine ? "right bottom" : "left bottom", marginBottom: 18 }}>
      {name ? <div style={{ fontSize: 26, fontWeight: 700, color: C.muted, margin: "0 12px 6px" }}>{name}</div> : null}
      <div
        style={{
          maxWidth,
          padding: "20px 30px",
          borderRadius: 34,
          borderBottomRightRadius: mine ? 8 : 34,
          borderBottomLeftRadius: mine ? 34 : 8,
          background: mine ? C.ink : C.surface,
          color: mine ? "#fff" : C.ink,
          border: mine ? "none" : `2px solid ${C.line}`,
          fontSize: size,
          fontWeight: 700,
          letterSpacing: -1,
          lineHeight: 1.3,
        }}
      >
        {text}
      </div>
    </div>
  );
};

export const Chip: React.FC<{ text: string; note?: string; delay: number; style?: React.CSSProperties }> = ({ text, note, delay, style }) => {
  const p = usePop(delay, 11);
  return (
    <div style={{ display: "inline-flex", alignItems: "center", gap: 16, transform: `scale(${p})`, opacity: Math.min(1, p * 1.5), ...style }}>
      <span style={{ border: `4px solid ${C.red}`, color: C.red, borderRadius: 999, padding: "10px 30px", fontSize: 48, fontWeight: 900, letterSpacing: -1.5, background: "#fff" }}>{text}</span>
      {note ? <span style={{ fontSize: 36, fontWeight: 800, color: C.ink }}>{note}</span> : null}
    </div>
  );
};

// 결과 카드(예시). 제품 VERDICT 카드의 정보 구조만 따른다.
export const VerdictCard: React.FC<{
  kind: "good" | "bad";
  score: string;
  stamp: string;
  rank?: string;
  delivery?: string;
  delay: number;
  stampDelay: number;
  width?: number;
  nickname?: string;
}> = ({ kind, score, stamp, rank, delivery, delay, stampDelay, width = 760, nickname }) => {
  const p = usePop(delay, 14);
  const good = kind === "good";
  const s = width / 760;
  return (
    <div
      style={{
        width,
        background: "#fff",
        border: `${4 * s}px solid ${C.ink}`,
        borderRadius: 28 * s,
        boxShadow: `${10 * s}px ${12 * s}px 0 ${good ? C.red : C.coal}`,
        padding: `${36 * s}px ${44 * s}px ${34 * s}px`,
        transform: `translateY(${(1 - p) * 300}px) rotate(${(1 - p) * -8}deg)`,
        opacity: Math.min(1, p * 1.6),
        position: "relative",
      }}
    >
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", fontSize: 26 * s, fontWeight: 800, letterSpacing: 2 * s, color: C.muted }}>
        <span>VERDICT{nickname ? ` · ${nickname}` : ""}</span>
        <ExampleTag style={{ fontSize: 24 * s, padding: `${3 * s}px ${12 * s}px` }} />
      </div>
      <div style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 104 * s, letterSpacing: -3 * s, marginTop: 18 * s, color: good ? C.red : C.coal, lineHeight: 1 }}>
        {good ? "착한 아이" : "나쁜 아이"}
      </div>
      <div style={{ display: "flex", alignItems: "baseline", gap: 14 * s, marginTop: 10 * s }}>
        <span style={{ fontSize: 150 * s, fontWeight: 900, letterSpacing: -8 * s, lineHeight: 1.05 }}>{score}</span>
        <span style={{ fontSize: 38 * s, fontWeight: 800, color: C.muted }}>점</span>
      </div>
      {rank ? (
        <div style={{ fontSize: 40 * s, fontWeight: 800, marginTop: 6 * s, letterSpacing: -1 }}>{rank}</div>
      ) : null}
      {delivery ? (
        <div style={{ borderTop: `${3 * s}px dashed ${C.line}`, marginTop: 24 * s, paddingTop: 20 * s }}>
          <div style={{ fontSize: 26 * s, fontWeight: 700, color: C.muted }}>{good ? "선물 도착 예정" : "석탄 도착 예정"}</div>
          <div style={{ fontSize: 46 * s, fontWeight: 900, letterSpacing: -1.5 * s, marginTop: 4 * s }}>{delivery}</div>
        </div>
      ) : null}
      <Stamp text={stamp} delay={stampDelay} size={250 * s} color={good ? C.red : C.coal} style={{ position: "absolute", right: 26 * s, top: 92 * s }} />
    </div>
  );
};

export const Gift: React.FC<{ size?: number }> = ({ size = 200 }) => (
  <svg width={size} height={size} viewBox="0 0 120 120" fill="none">
    <rect x="16" y="48" width="88" height="62" rx="6" fill={C.red} stroke={C.ink} strokeWidth="4" />
    <rect x="10" y="34" width="100" height="20" rx="5" fill="#e75b4f" stroke={C.ink} strokeWidth="4" />
    <path d="M60 34v76" stroke="#fff" strokeWidth="10" />
    <path d="M60 34c-10-20-34-22-34-8 0 9 20 9 34 8Zm0 0c10-20 34-22 34-8 0 9-20 9-34 8Z" fill="#fff" stroke={C.ink} strokeWidth="4" />
  </svg>
);

export const Coal: React.FC<{ size?: number }> = ({ size = 200 }) => (
  <svg width={size} height={size} viewBox="0 0 120 120" fill="none">
    <path d="M18 78c-6-20 8-36 24-38 6-16 30-20 40-6 16-2 28 12 24 30 8 10 2 30-16 30H34c-12 0-18-6-16-16Z" fill={C.coal} stroke={C.ink} strokeWidth="4" />
    <path d="M44 62l10-6m18 2 12 4m-40 22 14-4" stroke="#6a6a6a" strokeWidth="4" strokeLinecap="round" />
  </svg>
);

// 프론트엔드 StuckSanta 일러스트(frontend/src/components/stuck-santa.tsx)를 영상용으로 옮긴 것.
export const Santa: React.FC<{ width?: number; freed?: number; style?: React.CSSProperties }> = ({ width = 520, freed = 0, style }) => {
  const frame = useCurrentFrame();
  const wobble = Math.sin(frame / 4) * (1 - freed) * 3;
  const lift = -freed * 40;
  return (
    <svg width={width} height={(width * 310) / 380} viewBox="0 0 380 310" fill="none" style={style}>
      <ellipse cx="187" cy="283" rx="125" ry="10" fill="#242424" opacity=".07" />
      <ellipse cx="180" cy="181" rx="133" ry="96" fill="#f5f5f3" />
      <g transform={`translate(0 ${lift}) rotate(${wobble} 175 200)`} stroke="#303030" strokeWidth="2.8" strokeLinecap="round" strokeLinejoin="round">
        <path d="M139 144c-18 0-31 14-39 35l-6 19 25 9 14-26m76-37c19 0 33 14 41 35l7 19-25 9-15-26" fill="#d94636" />
        <path d="M143 137c-21 10-27 31-27 64v26h118v-26c0-34-7-54-29-64Z" fill="#df4937" />
        <path d="M173 154v47" stroke="#fff" strokeWidth="11" />
        <path d="M117 202h116v16H117Z" fill="#303030" />
        <rect x="163" y="200" width="24" height="21" rx="3" fill="#dddcd8" />
        <rect x="170" y="206" width="10" height="9" rx="1" fill="#303030" stroke="none" />
        <path d="M133 108c-7 11-5 34 5 46 9 11 23 19 36 22 17-5 31-14 39-29 6-13 7-30-1-41Z" fill="#fff" />
        <ellipse cx="137" cy="106" rx="7" ry="10" fill="#efc1a4" />
        <ellipse cx="211" cy="106" rx="7" ry="10" fill="#efc1a4" />
        <path d="M140 86c12-14 56-13 68 0v28c0 17-15 28-34 28-18 0-34-11-34-28Z" fill="#f3cdb3" />
        <path d="m146 95 11-3m36 3 9 2" strokeWidth="3" />
        <path d="M153 104v5m43-4v5" strokeWidth="3.5" />
        <ellipse cx="148" cy="116" rx="6" ry="4" fill="#e7a28c" stroke="none" />
        <ellipse cx="200" cy="116" rx="6" ry="4" fill="#e7a28c" stroke="none" />
        <path d="M174 126c-8-9-20-5-24 5 8 6 18 4 24-5Zm0 0c8-9 20-5 24 5-8 6-18 4-24-5Z" fill="#fff" strokeWidth="2" />
        <ellipse cx="174" cy="119" rx="10" ry="8" fill="#d95a48" strokeWidth="2" />
        <path d="M169 143q5 3 10 0" strokeWidth="2" />
        <path d="M138 80c4-24 18-46 40-46 21 0 34 15 41 30l-17 7-12-14 12 24Z" fill="#df4937" />
        <circle cx="220" cy="67" r="10" fill="#fff" />
        <path d="M139 78c18-5 50-5 69 0 4 1 6 5 5 9-1 4-5 6-9 5-21-4-42-4-61 0-5 1-9-2-10-6-1-4 2-7 6-8Z" fill="#fff" />
        <path d="m103 185 19 6m107 0 19-6" stroke="#fff" strokeWidth="10" />
        <path d="M105 190c-8-4-15 0-16 7-1 7 4 12 12 12h14c6 0 10-5 8-10-1-4-5-7-9-7l-2-5c-2-4-7-2-7 3Z" fill="#fff" />
        <path d="M244 190c8-4 15 0 16 7 1 7-4 12-12 12h-14c-6 0-10-5-8-10 1-4 5-7 9-7l2-5c2-4 7-2 7 3Z" fill="#fff" />
      </g>
      <path d="M105 218h144v58H105Z" fill="#deded9" stroke="#303030" strokeWidth="2.8" />
      <path d="M106 241h142m-142 22h142m-97-45v23m58-23v23m-86 0v22m58-22v22m-28 0v13m57-13v13" stroke="#81817a" strokeWidth="1.8" />
      <rect x="93" y="209" width="168" height="17" rx="3" fill="#f2f2ef" stroke="#303030" strokeWidth="2.8" />
      <path d="M96 209c12-6 18 2 29-1s17 2 29-1 17 2 29 0 18 3 30-1 18 2 29 0 13 2 16 3" stroke="#fff" strokeWidth="6" strokeLinecap="round" />
    </svg>
  );
};

// 마지막 장면: 행동 유도 + 안심 문구 + 재미용 고지.
export const EndCard: React.FC<{ delay: number; headline: string[]; cta?: string; size?: number }> = ({ delay, headline, size = 124, cta = "댓글에 '산타' 남기면\n링크 DM으로 보내 줌" }) => {
  const frame = useCurrentFrame();
  const o = fade(frame, delay, delay + 8);
  if (frame < delay) return null;
  return (
    <AbsoluteFill style={{ background: C.paper, opacity: o }}>
      <div style={{ position: "absolute", top: SAFE.top + 60, width: W, textAlign: "center" }}>
        <Logo size={92} />
      </div>
      <BigCaption lines={headline} red={[headline.length - 1]} top={SAFE.top + 220} size={size} delay={delay + 2} />
      <div style={{ position: "absolute", top: 930, left: SAFE.side, right: SAFE.side, display: "flex", justifyContent: "center" }}>
        <div style={{ background: C.red, color: "#fff", borderRadius: 28, padding: "30px 44px", fontSize: 52, fontWeight: 900, letterSpacing: -1.5, textAlign: "center", lineHeight: 1.3, whiteSpace: "pre-line", transform: `scale(${0.9 + 0.1 * fade(frame, delay + 8, delay + 16)})` }}>
          {cta}
        </div>
      </div>
      <div style={{ position: "absolute", top: 1240, left: SAFE.side, right: SAFE.side, textAlign: "center", fontSize: 34, fontWeight: 700, color: "#555", lineHeight: 1.55, opacity: fade(frame, delay + 12, delay + 20) }}>
        상대 이름은 가려서 보내요
        <br />
        채점이 끝나면 대화 내용은 지워요
        <br />
        재미로 보는 심사예요 · 12/25 0시 마감
      </div>
    </AbsoluteFill>
  );
};
