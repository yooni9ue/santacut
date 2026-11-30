import React from "react";
import { AbsoluteFill, interpolate, Sequence, useCurrentFrame } from "remotion";
import { C, SAFE, W } from "../brand";
import { BigCaption, EndCard, fade, Gift, Paper, ReelProps, Santa, SubCaption, TopBrand, usePop } from "../components";

// R4. 마감 카운트다운(플레이북 #15). daysLeft로 D-7, D-4, D-1 변형을 렌더한다.
export const COUNTDOWN_FRAMES = 450; // 15초
export type CountdownProps = ReelProps & { daysLeft: number };

const Clock: React.FC = () => {
  const frame = useCurrentFrame();
  const hand = interpolate(frame, [0, 45], [-120, 0], { extrapolateRight: "clamp" });
  return (
    <svg width="380" height="380" viewBox="0 0 200 200">
      <circle cx="100" cy="100" r="88" fill="#fff" stroke={C.ink} strokeWidth="8" />
      {Array.from({ length: 12 }).map((_, i) => (
        <line key={i} x1="100" y1="22" x2="100" y2={i % 3 === 0 ? 38 : 32} stroke={C.ink} strokeWidth={i % 3 === 0 ? 6 : 3} transform={`rotate(${i * 30} 100 100)`} />
      ))}
      <line x1="100" y1="100" x2="100" y2="50" stroke={C.ink} strokeWidth="8" strokeLinecap="round" transform={`rotate(${hand / 12} 100 100)`} />
      <line x1="100" y1="100" x2="100" y2="34" stroke={C.red} strokeWidth="5" strokeLinecap="round" transform={`rotate(${hand} 100 100)`} />
      <circle cx="100" cy="100" r="8" fill={C.red} />
    </svg>
  );
};

const Hook: React.FC = () => (
  <AbsoluteFill>
    <TopBrand />
    <BigCaption lines={["12/25 0시", "산타컷 닫힘"]} red={[1]} top={360} size={164} delay={-16} stagger={4} />
    <div style={{ position: "absolute", top: 880, width: W, display: "flex", justifyContent: "center" }}>
      <Clock />
    </div>
  </AbsoluteFill>
);

const Roll: React.FC<{ daysLeft: number }> = ({ daysLeft }) => {
  const frame = useCurrentFrame();
  const start = daysLeft + 18;
  const n = Math.round(interpolate(frame, [4, 60], [start, daysLeft], { extrapolateLeft: "clamp", extrapolateRight: "clamp", easing: (t) => 1 - Math.pow(1 - t, 3) }));
  const landed = frame >= 60;
  const bump = landed ? interpolate(frame, [60, 66, 72], [1.18, 0.96, 1], { extrapolateRight: "clamp" }) : 1;
  return (
    <AbsoluteFill>
      <TopBrand />
      <SubCaption text="심사 줄 닫히기까지" top={360} size={64} />
      <div style={{ position: "absolute", top: 520, width: W, textAlign: "center" }}>
        <div style={{ display: "inline-block", fontSize: 380, fontWeight: 900, letterSpacing: -20, color: landed ? C.red : C.ink, transform: `scale(${bump})`, lineHeight: 1 }}>
          D-{n}
        </div>
      </div>
      <SubCaption text={"12월 24일 밤 11시 전에\n올리는 게 안전함"} top={1050} delay={66} size={54} />
      <SubCaption text="0시 넘어서 끝난 심사는 반영 안 됨" top={1250} delay={80} size={38} color={C.muted} />
    </AbsoluteFill>
  );
};

const Delivery: React.FC = () => {
  const frame = useCurrentFrame();
  const p = usePop(6, 13);
  return (
    <AbsoluteFill>
      <TopBrand />
      <BigCaption lines={["통과하면", "새벽에 도착 예정"]} red={[1]} top={330} size={120} />
      <div style={{ position: "absolute", top: 660, left: SAFE.side + 40, right: SAFE.side + 40, background: "#fff", border: `5px solid ${C.ink}`, borderRadius: 30, padding: "36px 44px", boxShadow: `10px 12px 0 ${C.red}`, transform: `translateY(${(1 - p) * 200}px)`, opacity: Math.min(1, p * 1.5) }}>
        <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between" }}>
          <div>
            <div style={{ fontSize: 32, fontWeight: 800, color: C.muted }}>선물 도착 예정 · 예시</div>
            <div style={{ fontSize: 72, fontWeight: 900, letterSpacing: -3, marginTop: 6, lineHeight: 1.1 }}>
              12월 25일
              <br />
              새벽 2:24
            </div>
          </div>
          <Gift size={170} />
        </div>
      </div>
      <div style={{ position: "absolute", top: 1030, width: W, display: "flex", justifyContent: "center" }}>
        <Santa width={420} freed={fade(frame, 20, 50)} />
      </div>
      <SubCaption text="산타 야근 확정 (시뮬레이션임)" top={1420} delay={30} size={40} color={C.muted} />
    </AbsoluteFill>
  );
};

const Resolve: React.FC = () => (
  <AbsoluteFill>
    <TopBrand />
    <BigCaption lines={["오늘은 꼭", "심사받겠어"]} top={480} size={150} />
    <BigCaption lines={["내일도 그 말", "하겠어"]} red={[0, 1]} top={900} size={150} delay={22} />
  </AbsoluteFill>
);

export const Countdown: React.FC<CountdownProps> = ({ guides, daysLeft }) => (
  <Paper guides={guides}>
    <Sequence durationInFrames={45}>
      <Hook />
    </Sequence>
    <Sequence from={45} durationInFrames={125}>
      <Roll daysLeft={daysLeft} />
    </Sequence>
    <Sequence from={170} durationInFrames={110}>
      <Delivery />
    </Sequence>
    <Sequence from={280} durationInFrames={70}>
      <Resolve />
    </Sequence>
    <Sequence from={350}>
      <EndCard delay={0} headline={[`마감 D-${daysLeft}`, "아직 심사 안 받음?"]} size={98} />
    </Sequence>
  </Paper>
);

