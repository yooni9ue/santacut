import React from "react";
import { AbsoluteFill, interpolate, Sequence, useCurrentFrame } from "remotion";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, Bubble, EndCard, ExampleTag, fade, Paper, ReelProps, SubCaption, TopBrand } from "../components";

// R3. 단톡방 루프(플레이북 #5): "단톡방 6명 중 착한 아이 1명"
export const SUMMON_FRAMES = 540; // 18초

const members = [
  { name: "감자", score: "41.30", tier: "석탄 당첨", good: false },
  { name: "도토리", score: "58.20", tier: "굴뚝 앞 유턴", good: false },
  { name: "민트", score: "52.70", tier: "명단에 없음", good: false },
  { name: "호두", score: "63.90", tier: "굴뚝 앞 유턴", good: false },
  { name: "귤", score: "47.80", tier: "석탄 당첨", good: false },
  { name: "나", score: "78.60", tier: "썰매 탑승 완료", good: true },
];

const Hook: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <AbsoluteFill>
      <TopBrand />
      <BigCaption lines={["단톡방 6명 중", "착한 아이 1명"]} red={[1]} top={380} size={150} delay={-16} stagger={4} />
      <div style={{ position: "absolute", top: 860, width: W, display: "flex", justifyContent: "center", gap: 26 }}>
        {members.map((m, i) => {
          const o = fade(frame, 4 + i * 3, 10 + i * 3);
          return (
            <div key={m.name} style={{ width: 110, height: 110, borderRadius: "50%", border: `5px solid ${C.ink}`, background: i === 5 ? C.red : C.surface, color: i === 5 ? "#fff" : C.ink, display: "flex", alignItems: "center", justifyContent: "center", fontSize: 38, fontWeight: 900, opacity: o, transform: `translateY(${(1 - o) * 40}px)` }}>
              {m.name.slice(0, 1)}
            </div>
          );
        })}
      </div>
    </AbsoluteFill>
  );
};

const Tile: React.FC<{ m: (typeof members)[number]; at: number }> = ({ m, at }) => {
  const frame = useCurrentFrame();
  const flip = interpolate(frame, [at, at + 10], [0, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp" });
  const showBack = flip >= 0.5;
  const rot = showBack ? (1 - flip) * 180 : flip * 180;
  return (
    <div style={{ width: 400, height: 262, perspective: 1200, position: "relative" }}>
      <div
        style={{
          width: "100%",
          height: "100%",
          borderRadius: 26,
          border: `4px solid ${C.ink}`,
          background: showBack ? (m.good ? C.red : "#fff") : C.surface,
          color: showBack && m.good ? "#fff" : C.ink,
          transform: `rotateY(${rot}deg)`,
          display: "flex",
          flexDirection: "column",
          justifyContent: "center",
          padding: "0 30px",
          boxShadow: showBack ? `6px 8px 0 ${m.good ? C.ink : C.line}` : "none",
        }}
      >
        <div style={{ fontSize: 40, fontWeight: 900, letterSpacing: -1 }}>{m.name}</div>
        {showBack ? (
          <>
            <div style={{ fontSize: 84, fontWeight: 900, letterSpacing: -4, lineHeight: 1.05 }}>{m.score}</div>
            <div style={{ fontSize: 34, fontWeight: 800, letterSpacing: -1, opacity: 0.85 }}>{m.tier}</div>
          </>
        ) : (
          <div style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 64, color: C.muted }}>심사 중…</div>
        )}
      </div>
      {m.good && flip >= 1 ? (
        <div style={{ position: "absolute", top: -30, right: 18, background: "#fff", color: C.red, border: `4px solid ${C.red}`, borderRadius: 999, padding: "6px 22px", fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 44, transform: `rotate(6deg) scale(${interpolate(frame, [at + 10, at + 16, at + 20], [1.8, 0.95, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp" })})` }}>
          착한 아이
        </div>
      ) : null}
    </div>
  );
};

const Grid: React.FC = () => {
  const frame = useCurrentFrame();
  const doneAt = 6 + 5 * 26;
  return (
    <AbsoluteFill>
      <TopBrand />
      <div style={{ position: "absolute", top: 330, left: SAFE.side, right: SAFE.side, display: "flex", alignItems: "center", justifyContent: "center", gap: 20 }}>
        <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 96, letterSpacing: -3 }}>우리 방 결과</span>
        <ExampleTag />
      </div>
      <div style={{ position: "absolute", top: 500, left: SAFE.side, width: 824, display: "flex", flexWrap: "wrap", gap: 24 }}>
        {members.map((m, i) => (
          <Tile key={m.name} m={m} at={6 + i * 26} />
        ))}
      </div>
      {frame > doneAt + 22 ? <SubCaption text={"여기서 난?\n결과를 단톡에 올려 버려"} top={1360} delay={doneAt + 22} size={50} /> : null}
    </AbsoluteFill>
  );
};

const Share: React.FC = () => (
  <AbsoluteFill>
    <TopBrand />
    <SubCaption text="그 단톡방 근황" top={330} size={60} />
    <div style={{ position: "absolute", top: 480, left: SAFE.side + 10, right: SAFE.side + 50 }}>
      <Bubble text="[결론 카드] 썰매 탑승 완료 78.60" mine delay={4} />
      <Bubble text="우리 방에서 나보다 착한 애 나와" mine delay={14} />
      <Bubble name="감자" text="잠깐 나도 내보내서 해 봄" delay={30} />
      <Bubble name="귤" text="석탄이면 탈퇴함" delay={44} />
      <Bubble name="민트" text="ㄱㄱ 각자 올리고 여기 인증" delay={58} />
    </div>
  </AbsoluteFill>
);

export const SummonFriends: React.FC<ReelProps> = ({ guides }) => (
  <Paper guides={guides}>
    <Sequence durationInFrames={45}>
      <Hook />
    </Sequence>
    <Sequence from={45} durationInFrames={225}>
      <Grid />
    </Sequence>
    <Sequence from={270} durationInFrames={150}>
      <Share />
    </Sequence>
    <Sequence from={420}>
      <EndCard delay={0} headline={["우리 방 착한 아이", "누구임?"]} size={110} cta={"각자 대화 내보내서 심사받기\n댓글에 '산타' 남기면 링크 DM"} />
    </Sequence>
  </Paper>
);
