import React from "react";
import { interpolate, useCurrentFrame } from "remotion";
import { C, FONT_HEAD } from "./brand";
import { clamp, Santa } from "./components";

// 실제 결과 화면(frontend/src/components/flow/result-extras.tsx의 RecapFace, flow.css의 .flow-recap-*)
// 생김새를 그대로 옮긴 휴대폰 화면. 데이터는 지어낸 예시다.
const k = 1.53; // 340px 카드 → 520px 화면

export type ScreenVerdict = { verdict: string; grade: string; line: string; score: string; cut: string; day: string; rank: string };
export type ScreenCutline = { score: string; rank: string; current: number; detail: string };

const bands = [
  ["굴뚝 프리패스", "90+"],
  ["썰매 탑승 완료", "75~89"],
  ["굴뚝에 걸쳐서 통과", "65~74"],
  ["굴뚝 앞 유턴", "55~64"],
  ["명단에 없음", "50~54"],
  ["석탄 당첨", "≤49"],
];

const Card: React.FC<{ kicker: string; rank: string; children: React.ReactNode; art?: boolean }> = ({ kicker, rank, children, art }) => (
  <div style={{ width: 520, height: 924, display: "flex", flexDirection: "column", padding: `${22 * k}px ${22 * k}px 0`, background: "#f8f8f5", color: C.ink, flex: "0 0 auto" }}>
    <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
      <span style={{ fontSize: 13 * k, fontWeight: 900, letterSpacing: -0.5 }}>산타컷</span>
      <span style={{ fontSize: 12 * k, fontWeight: 700, color: "#3c3c37" }}>{rank}</span>
    </div>
    <p style={{ margin: `${14 * k}px 0 0`, color: C.red, fontSize: 13 * k, fontWeight: 800 }}>{kicker}</p>
    <div style={{ display: "flex", flex: 1, flexDirection: "column", gap: 7 * k, paddingTop: 10 * k }}>{children}</div>
    {art ? (
      <div style={{ display: "flex", justifyContent: "center", height: 150 * k * 0.8 }}>
        <Santa width={230} freed={1} />
      </div>
    ) : null}
    <p style={{ margin: `0 ${-22 * k}px`, padding: 9 * k, borderTop: "1px solid #e1e1db", background: "#fff", color: "#8b8b80", textAlign: "center", fontSize: 8 * k, letterSpacing: "0.13em" }}>SANTA CUT · CHRISTMAS 2026</p>
  </div>
);

const chip: React.CSSProperties = { padding: `${4 * k}px ${9 * k}px`, border: "1px solid #d9d9d1", borderRadius: 999, background: "#fff", fontSize: 12 * k, fontWeight: 700 };

export const ProductScreen: React.FC<{ v: ScreenVerdict; c: ScreenCutline; swipeAt: number; delay?: number }> = ({ v, c, swipeAt, delay = 0 }) => {
  const frame = useCurrentFrame();
  const enter = interpolate(frame, [delay, delay + 14], [500, 0], { ...clamp, easing: (t) => 1 - Math.pow(1 - t, 3) });
  const x = interpolate(frame, [swipeAt, swipeAt + 10], [0, -520], { ...clamp, easing: (t) => t * t * (3 - 2 * t) });
  // 손가락 터치 표시
  const touch = frame >= swipeAt - 6 && frame <= swipeAt + 10;
  const tx = interpolate(frame, [swipeAt - 6, swipeAt + 10], [420, 120], clamp);
  return (
    <div style={{ width: 560, height: 990, borderRadius: 64, background: "#1d1d1d", padding: "33px 20px", boxShadow: "0 30px 60px rgba(0,0,0,.18)", transform: `translateY(${enter}px) rotate(-2deg)`, position: "relative" }}>
      <div style={{ position: "absolute", top: 12, left: "50%", width: 120, height: 12, marginLeft: -60, borderRadius: 6, background: "#000" }} />
      <div style={{ width: 520, height: 924, borderRadius: 40, overflow: "hidden", position: "relative", background: "#f8f8f5" }}>
        <div style={{ display: "flex", transform: `translateX(${x}px)` }}>
          <Card kicker="최종 판정" rank={v.rank} art>
            <span style={{ alignSelf: "flex-start", padding: `${3 * k}px ${8 * k}px`, border: "2px solid #3a3835", borderRadius: 5 * k, color: "#3a3835", fontSize: 11 * k, fontWeight: 800, letterSpacing: "0.08em" }}>GIFT</span>
            <h3 style={{ margin: 0, fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 60 * k, lineHeight: 1.05 }}>{v.verdict}</h3>
            <p style={{ margin: 0, fontSize: 17 * k, fontWeight: 800 }}>{v.grade}</p>
            <p style={{ margin: 0, fontSize: 15 * k, lineHeight: 1.6, color: "#3c3c37" }}>{v.line}</p>
            <div style={{ display: "flex", flexWrap: "wrap", gap: 6 * k }}>
              <span style={chip}>{v.score}점</span>
              <span style={chip}>컷 {v.cut}</span>
              <span style={chip}>선물 도착 {v.day}</span>
            </div>
          </Card>
          <Card kicker="산타컷 표" rank={c.rank}>
            <h3 style={{ margin: 0, fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 22 * k }}>{bands[c.current][0]}</h3>
            <div style={{ display: "flex", flexDirection: "column", gap: 4 * k }}>
              {bands.map(([label, range], i) => (
                <div key={label} style={{ position: "relative", marginTop: i === 3 ? 18 * k : 0, display: "flex", flexWrap: "wrap", alignItems: "center", gap: `${2 * k}px ${8 * k}px`, minHeight: 40 * k, padding: `${6 * k}px ${10 * k}px`, border: i === c.current ? `2px solid ${C.red}` : "1px solid #e3e3dc", borderRadius: 9 * k, background: i === c.current ? "#fff" : "#fafaf8", color: i === c.current ? C.ink : "#62625b", fontSize: 13 * k }}>
                  {i === 3 ? <small style={{ position: "absolute", left: 0, right: 0, top: -17 * k, borderTop: `2px dashed ${C.red}`, color: C.red, fontSize: 10 * k, fontWeight: 800, textAlign: "right" }}>선물 컷 65</small> : null}
                  <span style={{ flex: 1, fontWeight: 700 }}>{label}</span>
                  <b style={{ fontSize: 12 * k, fontWeight: 600 }}>{range}</b>
                  {i === c.current ? <em style={{ flexBasis: "100%", color: C.red, fontStyle: "normal", fontSize: 12 * k, fontWeight: 800 }}>● 나 {c.score}점</em> : null}
                </div>
              ))}
            </div>
            <p style={{ margin: 0, fontSize: 15 * k, lineHeight: 1.6, color: "#3c3c37" }}>{c.detail}</p>
          </Card>
        </div>
        {touch ? <div style={{ position: "absolute", top: 600, left: tx, width: 70, height: 70, borderRadius: "50%", background: "rgba(36,36,36,.25)", border: "3px solid rgba(255,255,255,.8)" }} /> : null}
      </div>
    </div>
  );
};
