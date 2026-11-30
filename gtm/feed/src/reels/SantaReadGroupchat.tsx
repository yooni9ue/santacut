import React from "react";
import { AbsoluteFill, interpolate, Sequence, useCurrentFrame } from "remotion";
import { C, SAFE, W } from "../brand";
import { BigCaption, Bubble, EndCard, fade, Paper, ReelProps, Santa, SubCaption, TopBrand, usePop, VerdictCard } from "../components";

// R1. 런칭 릴스(플레이북 #1): "산타가 우리 단톡방 다 읽음"
export const SANTA_READ_FRAMES = 480; // 16초

const chat: Array<{ name?: string; text: string; mine?: boolean }> = [
  { name: "감자", text: "연말 모임 언제 함??" },
  { name: "도토리", text: "ㅋㅋㅋㅋㅋㅋㅋㅋㅋ" },
  { text: "ㅇㅇ", mine: true },
  { name: "민트", text: "다들 답장 좀 해 줘…" },
  { text: "ㅋ", mine: true },
  { name: "감자", text: "고마워 한 번만 해 봐" },
];

const Hook: React.FC = () => {
  const frame = useCurrentFrame();
  const santaP = usePop(6, 14);
  return (
    <AbsoluteFill>
      <TopBrand />
      <BigCaption lines={["산타가", "우리 단톡방", "다 읽음"]} red={[2]} top={360} size={160} delay={-16} stagger={3} />
      <div style={{ position: "absolute", top: 980 + (1 - santaP) * 300, width: W, display: "flex", justifyContent: "center", opacity: frame < 6 ? 0 : 1 }}>
        <Santa width={560} />
      </div>
    </AbsoluteFill>
  );
};

const Chat: React.FC = () => {
  const frame = useCurrentFrame();
  // 마지막에 말풍선이 파일 아이콘으로 빨려 들어간다.
  const suck = interpolate(frame, [96, 116], [0, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp" });
  const fileP = usePop(92, 12);
  return (
    <AbsoluteFill>
      <TopBrand />
      <SubCaption text={"정신 차려 보니\n산타가 단톡방에 와졌어"} top={330} size={58} />
      <div
        style={{
          position: "absolute",
          top: 560,
          left: SAFE.side + 10,
          right: SAFE.side + 40,
          transform: `scale(${1 - suck * 0.85}) translateY(${suck * 500}px)`,
          opacity: 1 - suck,
          transformOrigin: "center bottom",
        }}
      >
        {chat.map((m, i) => (
          <Bubble key={i} text={m.text} mine={m.mine} name={m.name} delay={4 + i * 13} />
        ))}
      </div>
      {frame >= 92 ? (
        <div style={{ position: "absolute", top: 1180, width: W, display: "flex", justifyContent: "center", transform: `scale(${fileP})` }}>
          <div style={{ background: "#fff", border: `5px solid ${C.ink}`, borderRadius: 24, padding: "26px 40px", fontSize: 46, fontWeight: 900, boxShadow: `8px 10px 0 ${C.red}`, letterSpacing: -1, display: "flex", alignItems: "center", gap: 20 }}>
            <svg width="44" height="54" viewBox="0 0 44 54" fill="none"><path d="M3 3h26l12 12v36H3Z" fill="#fff" stroke={C.ink} strokeWidth="5" strokeLinejoin="round" /><path d="M11 26h22M11 35h22M11 44h14" stroke={C.red} strokeWidth="4" strokeLinecap="round" /></svg>
            올해_단톡방.txt
          </div>
        </div>
      ) : null}
    </AbsoluteFill>
  );
};

const Judging: React.FC = () => {
  const frame = useCurrentFrame();
  const score = interpolate(frame, [10, 70], [0, 72.4], { extrapolateLeft: "clamp", extrapolateRight: "clamp" });
  const cutReached = score >= 65;
  return (
    <AbsoluteFill>
      <TopBrand />
      <BigCaption lines={["65점 컷으로", "심사 중…"]} red={[0]} top={330} size={130} delay={0} />
      <div style={{ position: "absolute", top: 700, width: W, display: "flex", justifyContent: "center" }}>
        <Santa width={500} freed={fade(frame, 60, 80)} />
      </div>
      <div style={{ position: "absolute", top: 1170, width: W, textAlign: "center" }}>
        <span style={{ fontSize: 150, fontWeight: 900, letterSpacing: -6, color: cutReached ? C.red : C.ink }}>{score.toFixed(2)}</span>
        <span style={{ fontSize: 50, fontWeight: 800, color: C.muted, marginLeft: 12 }}>점</span>
      </div>
      <div style={{ position: "absolute", top: 1380, left: 190, right: 190, height: 22, borderRadius: 11, background: C.surface, border: `3px solid ${C.ink}` }}>
        <div style={{ width: `${score}%`, height: "100%", background: cutReached ? C.red : C.ink, borderRadius: 11 }} />
        <div style={{ position: "absolute", left: "65%", top: -20, width: 4, height: 62, background: C.red }} />
        <div style={{ position: "absolute", left: "65%", top: 44, transform: "translateX(-50%)", fontSize: 28, fontWeight: 900, color: C.red }}>컷 65</div>
      </div>
    </AbsoluteFill>
  );
};

const Verdict: React.FC = () => (
  <AbsoluteFill>
    <TopBrand />
    <BigCaption lines={["올해 판정 나옴"]} top={330} size={124} />
    <div style={{ position: "absolute", top: 560, width: W, display: "flex", justifyContent: "center" }}>
      <VerdictCard kind="good" score="72.40" stamp="겨우 실었다" delivery="12월 25일 새벽 2:24" delay={4} stampDelay={26} />
    </div>
    <SubCaption text="굴뚝에 걸쳐서 통과" top={1330} delay={40} size={60} color={C.red} />
  </AbsoluteFill>
);

export const SantaReadGroupchat: React.FC<ReelProps> = ({ guides }) => (
  <Paper guides={guides}>
    <Sequence durationInFrames={45}>
      <Hook />
    </Sequence>
    <Sequence from={45} durationInFrames={125}>
      <Chat />
    </Sequence>
    <Sequence from={170} durationInFrames={95}>
      <Judging />
    </Sequence>
    <Sequence from={265} durationInFrames={115}>
      <Verdict />
    </Sequence>
    <Sequence from={380}>
      <EndCard delay={0} headline={["너 올해", "산타컷 통과 가능?"]} />
    </Sequence>
  </Paper>
);

