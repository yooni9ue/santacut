import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { FONT_CARD } from "../brand";
import { Bubble, clamp, EndCard, ExampleTag, fade, HookBg, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, SubCaption, T, timeline, usePop } from "../components";
import { PillStamp, R } from "../JudgmentUI";

// R3. 단톡방 루프(플레이북 #5): "단톡방 6명 중 착한 아이 1명"
// 제품의 우리 방 판결표(GROUP_TABLE)는 올린 사람만 실제 점수이고 나머지는 규칙 기반 간이 판정이다.
// 그래서 방 사람들이 각자 올려 받은 판정 카드(심판 덱 첫 장)를 모아 놓은 콜라주로 보여 준다. 유형은 서버 판정 유형 7종 중에서 골랐다.
const D = [60, 250, 130, 110];
const { starts, total } = timeline(D);
export const SUMMON_FRAMES = total;

type M = { name: string; score: string; type: string; rank: string; good: boolean; x: number; y: number; r: number };
// 등장 순서대로. 도토리(유일한 착한 아이)가 마지막.
const members: M[] = [
  { name: "감자", score: "58.20", type: "눈팅 장인", rank: "참가자 400명 중 203등", good: false, x: 100, y: 430, r: -5 },
  { name: "민트", score: "52.70", type: "새벽 감성 올빼미", rank: "참가자 400명 중 268등", good: false, x: 510, y: 450, r: 4 },
  { name: "호두", score: "63.90", type: "무난한 모범생", rank: "참가자 400명 중 141등", good: false, x: 110, y: 760, r: 3 },
  { name: "귤", score: "47.80", type: "단톡방 확성기", rank: "참가자 400명 중 330등", good: false, x: 500, y: 780, r: -4 },
  { name: "나", score: "41.30", type: "물음표 살포기", rank: "참가자 400명 중 352등", good: false, x: 100, y: 1080, r: -3 },
  { name: "도토리", score: "82.10", type: "총대 메는 애", rank: "참가자 400명 중 12등", good: true, x: 510, y: 1070, r: 5 },
];
const STEP = 22;
const at = (i: number) => 6 + i * STEP;

const Hook: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <HookBg color="#fde8e6">
    <Shake at={[14]}>
      <PunchIn>
        <Slam lines={[["단톡방", "6명", "중"], ["착한", "아이", "1명"]]} red={[1]} top={360} size={140} delay={-16} gap={6} />
        <div style={{ position: "absolute", top: 860, width: W, display: "flex", justifyContent: "center", gap: 24 }}>
          {members.map((m, i) => {
            const o = fade(frame, -12 + i * 3, -6 + i * 3);
            return (
              <div key={m.name} style={{ width: 112, height: 112, borderRadius: "50%", border: `5px solid ${C.ink}`, background: C.surface, display: "flex", alignItems: "center", justifyContent: "center", fontSize: 40, fontWeight: 900, opacity: o, transform: `translateY(${(1 - o) * 60}px) rotate(${Math.sin(frame / 5 + i) * 6}deg)` }}>
                {m.name.slice(0, 1)}
              </div>
            );
          })}
        </div>
        <SubCaption text="참고로 나는 아님" top={1060} delay={18} size={56} color={C.red} />
      </PunchIn>
    </Shake>
    </HookBg>
  );
};

// 판정 카드(JUDGMENT)를 줄인 미니 카드. 나쁜 아이는 제품처럼 어두운 카드다. 딱지는 점수를 가리지 않게 카드 오른쪽 위 모서리에.
const MiniCard: React.FC<{ m: M; delay: number }> = ({ m, delay }) => {
  const p = usePop(delay, 13);
  const frame = useCurrentFrame();
  if (frame < delay) return null;
  const dark = !m.good;
  return (
    <div style={{ position: "absolute", left: m.x, top: m.y, width: 400, transform: `translateY(${(1 - p) * -260}px) rotate(${m.r + (1 - p) * 25}deg) scale(${0.8 + 0.2 * p})`, opacity: Math.min(1, p * 2) }}>
      <div style={{ fontFamily: FONT_CARD, background: dark ? R.coalCard : "#fff", color: dark ? "#fff" : R.ink, border: `${m.good ? 4 : 2}px solid ${m.good ? R.red : "#dedbd7"}`, borderRadius: 22, padding: "16px 22px 18px", boxShadow: "0 10px 25px #1f29231c" }}>
        <div style={{ fontSize: 26, fontWeight: 800 }}>
          <span style={{ color: dark ? "#f5dcd8" : R.red }}>산타의 판정</span> · {m.name}
        </div>
        <div style={{ display: "flex", alignItems: "baseline", justifyContent: "space-between", marginTop: 4 }}>
          <span style={{ fontWeight: 900, fontSize: 50, letterSpacing: -2.5, whiteSpace: "nowrap", color: m.good ? R.verdictRed : "#fff" }}>{m.good ? "착한 아이" : "나쁜 아이"}</span>
          <span style={{ fontSize: 46, fontWeight: 900, letterSpacing: -2 }}>{m.score}</span>
        </div>
        <div style={{ fontSize: 28, fontWeight: 800, marginTop: 2 }}>
          <span style={{ fontSize: 22, opacity: 0.7, marginRight: 8 }}>유형</span>
          {m.type}
        </div>
        <div style={{ marginTop: 6, fontSize: 22, fontWeight: 600, color: dark ? "#d9d5d0" : R.muted }}>{m.rank}</div>
      </div>
      {m.good || m.name === "나" ? (
        <div style={{ position: "absolute", right: -30, top: -40 }}>
          <PillStamp gift={m.good} delay={delay + (m.good ? 12 : 10)} size={30} rotate={m.good ? -8 : 8} />
        </div>
      ) : null}
    </div>
  );
};

const Collage: React.FC = () => {
  const frame = useCurrentFrame();
  const dim = interpolate(frame, [146, 154], [1, 0.18], clamp);
  return (
    <Shake at={[at(4) + 10, at(5) + 12]} power={14}>
      <div style={{ position: "absolute", top: 290, left: SAFE.side, right: SAFE.side, display: "flex", alignItems: "center", justifyContent: "center", gap: 18 }}>
        <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 80, letterSpacing: -2 }}>각자 받은 카드 모아 봄</span>
        <ExampleTag />
      </div>
      <AbsoluteFill style={{ opacity: dim }}>
        {members.map((m, i) => (
          <MiniCard key={m.name} m={m} delay={at(i)} />
        ))}
      </AbsoluteFill>
      {frame >= 150 ? (
        <>
          <div style={{ position: "absolute", top: 600, left: SAFE.side - 20, right: SAFE.side - 20, height: 420, borderRadius: 40, background: "rgba(255,255,255,.92)", border: `5px solid ${C.ink}`, opacity: fade(frame, 150, 156) }} />
          <SubCaption text="여기서 난?" top={640} delay={150} size={80} />
          <div style={{ position: "absolute", top: 760, left: SAFE.side, right: SAFE.side, textAlign: "center", fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 104, lineHeight: 1.1, color: C.red, transform: `scale(${interpolate(frame, [156, 162, 166], [1.6, 0.95, 1], clamp)})`, opacity: fade(frame, 156, 159) }}>
            결과 링크를
            <br />
            단톡에 올려 버려
          </div>
        </>
      ) : null}
    </Shake>
  );
};

const Share: React.FC = () => (
  <AbsoluteFill>
    <Slam lines={[["3분", "뒤", "단톡방"]]} top={290} size={110} delay={0} gap={4} />
    <div style={{ position: "absolute", top: 450, left: SAFE.side, right: SAFE.side + 30 }}>
      <Bubble mine size={36} maxWidth={760} delay={4} text={"산타가 내 단톡방 다 읽더니 대기만성형이래. 크게 될 상이라는데 그게 언제냐. 너도 읽혀 봐. santacut.me/s/…"} />
      <Bubble name="도토리" text="링크 여니까 네 카드 다 보임ㅋㅋ" delay={26} />
      <Bubble name="민트" text="나쁜 짓 1위 뭐냐ㅋㅋㅋ" delay={48} />
      <Bubble name="감자" text="잠깐 나도 내보내서 해 봄" delay={70} />
    </div>
  </AbsoluteFill>
);

export const SummonFriends: React.FC<ReelProps> = ({ guides, teaser }) => {
  const t = linearTiming({ durationInFrames: T });
  return (
    <Paper guides={guides} teaser={teaser}>
      <TransitionSeries>
        <TransitionSeries.Sequence durationInFrames={D[0]}>
          <Hook />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-bottom" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[1]}>
          <Collage />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[2]}>
          <Share />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[3]}>
          <EndCard headline={["우리 방 착한 아이", "누구임?"]} size={110} teaser={teaser} cta={"방 사람들 동의 받고\n각자 내보내서 심사받기"} note="링크는 댓글에 '산타' 남기면 DM으로 감" />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      <Sfx at={0} name="pop" volume={0.5} />
      {[2, 8].map((f) => (
        <Sfx key={f} at={f} name="pop" volume={0.45} />
      ))}
      <Sfx at={14} name="thud" volume={0.85} />
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      {members.map((m, i) => (
        <Sfx key={`c${i}`} at={starts[1] + at(i)} name="flip" volume={0.75} />
      ))}
      <Sfx at={starts[1] + at(4) + 10} name="thud" volume={0.9} />
      <Sfx at={starts[1] + at(4) + 12} name="fail" volume={0.45} />
      <Sfx at={starts[1] + at(5) + 12} name="thud" volume={0.9} />
      <Sfx at={starts[1] + at(5) + 14} name="ding" volume={0.6} />
      <Sfx at={starts[1] + 162} name="thud" volume={0.8} />
      {[4, 26, 48, 70].map((f) => (
        <Sfx key={`b${f}`} at={starts[2] + f} name="pop" volume={0.45} />
      ))}
      <Sfx at={starts[3] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
