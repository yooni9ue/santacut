import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { Bubble, clamp, EndCard, ExampleTag, fade, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, Stamp, SubCaption, T, timeline, usePop } from "../components";

// R3. 단톡방 루프(플레이북 #5): "단톡방 6명 중 착한 아이 1명"
// 방 전체 결과 화면은 제품에 없다. 각자 받은 결과 카드를 모아 놓은 콜라주로 보여 준다.
const D = [60, 210, 100, 110];
const { starts, total } = timeline(D);
export const SUMMON_FRAMES = total;

type M = { name: string; score: string; grade: string; rank: string; good: boolean; x: number; y: number; r: number };
// 등장 순서대로. 도토리(유일한 착한 아이)가 마지막.
const members: M[] = [
  { name: "감자", score: "58.20", grade: "굴뚝 앞 유턴", rank: "전국 203등 · 상위 51%", good: false, x: 100, y: 430, r: -5 },
  { name: "민트", score: "52.70", grade: "명단에 없음", rank: "전국 268등 · 상위 67%", good: false, x: 510, y: 450, r: 4 },
  { name: "호두", score: "63.90", grade: "굴뚝 앞 유턴", rank: "전국 141등 · 상위 36%", good: false, x: 110, y: 760, r: 3 },
  { name: "귤", score: "47.80", grade: "석탄 당첨", rank: "전국 330등 · 상위 83%", good: false, x: 500, y: 780, r: -4 },
  { name: "나", score: "41.30", grade: "석탄 당첨", rank: "전국 352등 · 상위 88%", good: false, x: 100, y: 1080, r: -3 },
  { name: "도토리", score: "82.10", grade: "썰매 탑승 완료", rank: "전국 12등 · 상위 3%", good: true, x: 510, y: 1070, r: 5 },
];
const STEP = 22;
const at = (i: number) => 6 + i * STEP;

const Hook: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <Shake at={[14]}>
      <PunchIn>
        <Slam lines={[["단톡방", "6명", "중"], ["착한", "아이", "1명"]]} red={[1]} top={360} size={140} delay={-16} gap={6} />
        <div style={{ position: "absolute", top: 860, width: W, display: "flex", justifyContent: "center", gap: 24 }}>
          {members.map((m, i) => {
            const o = fade(frame, 6 + i * 3, 12 + i * 3);
            return (
              <div key={m.name} style={{ width: 112, height: 112, borderRadius: "50%", border: `5px solid ${C.ink}`, background: C.surface, display: "flex", alignItems: "center", justifyContent: "center", fontSize: 40, fontWeight: 900, opacity: o, transform: `translateY(${(1 - o) * 60}px) rotate(${Math.sin(frame / 5 + i) * 6}deg)` }}>
                {m.name.slice(0, 1)}
              </div>
            );
          })}
        </div>
        <SubCaption text="과연 누구일까" top={1060} delay={20} size={50} color={C.muted} />
      </PunchIn>
    </Shake>
  );
};

// 제품 결과 카드 생김새를 줄인 미니 카드.
const MiniCard: React.FC<{ m: M; delay: number }> = ({ m, delay }) => {
  const p = usePop(delay, 13);
  const frame = useCurrentFrame();
  if (frame < delay) return null;
  return (
    <div style={{ position: "absolute", left: m.x, top: m.y, width: 400, transform: `translateY(${(1 - p) * -260}px) rotate(${m.r + (1 - p) * 25}deg) scale(${0.8 + 0.2 * p})`, opacity: Math.min(1, p * 2) }}>
      <div style={{ background: m.good ? "#fff" : "#f8f8f5", border: `${m.good ? 5 : 3}px solid ${m.good ? C.red : C.ink}`, borderRadius: 22, padding: "18px 24px 20px", boxShadow: `6px 8px 0 ${m.good ? C.red : "#cfcfc8"}` }}>
        <div style={{ display: "flex", justifyContent: "space-between", fontSize: 24, fontWeight: 900 }}>
          <span>산타컷</span>
          <span style={{ fontSize: 22, fontWeight: 700, color: "#3c3c37" }}>{m.rank}</span>
        </div>
        <div style={{ display: "flex", alignItems: "center", gap: 12, marginTop: 8 }}>
          <span style={{ fontSize: 24, fontWeight: 800, color: C.red }}>최종 판정</span>
          <span style={{ fontSize: 24, fontWeight: 900 }}>· {m.name}</span>
          <span style={{ marginLeft: "auto", border: `2px solid #3a3835`, borderRadius: 6, padding: "0 8px", fontSize: 20, fontWeight: 900, letterSpacing: 1 }}>{m.good ? "GIFT" : "COAL"}</span>
        </div>
        <div style={{ display: "flex", alignItems: "baseline", justifyContent: "space-between", marginTop: 4 }}>
          <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 54, whiteSpace: "nowrap", color: m.good ? C.red : C.coal }}>{m.good ? "착한 아이" : "나쁜 아이"}</span>
          <span style={{ fontSize: 48, fontWeight: 900, letterSpacing: -2 }}>{m.score}</span>
        </div>
        <div style={{ fontSize: 30, fontWeight: 800 }}>{m.grade}</div>
      </div>
      {m.good ? <Stamp text="선물 실었다" delay={delay + 12} size={150} style={{ position: "absolute", right: -20, top: 130 }} /> : null}
      {m.name === "나" ? <Stamp text="반품 불가" delay={delay + 10} size={140} color={C.coal} rotate={10} style={{ position: "absolute", right: -16, top: 130 }} /> : null}
    </div>
  );
};

const Collage: React.FC = () => {
  const frame = useCurrentFrame();
  const dim = interpolate(frame, [168, 176], [1, 0.18], clamp);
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
      {frame >= 172 ? (
        <>
          <div style={{ position: "absolute", top: 600, left: SAFE.side - 20, right: SAFE.side - 20, height: 420, borderRadius: 40, background: "rgba(255,255,255,.92)", border: `5px solid ${C.ink}`, opacity: fade(frame, 172, 178) }} />
          <SubCaption text="여기서 난?" top={640} delay={172} size={80} />
          <div style={{ position: "absolute", top: 760, left: SAFE.side, right: SAFE.side, textAlign: "center", fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 104, lineHeight: 1.1, color: C.red, transform: `scale(${interpolate(frame, [178, 184, 188], [1.6, 0.95, 1], clamp)})`, opacity: fade(frame, 178, 181) }}>
            석탄 카드를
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
      <Bubble mine size={38} maxWidth={760} delay={4} text={"산타가 내 단톡방 읽고 석탄 보냄. 반품도 안 된대. 혼자 받긴 억울하다. 석탄 동기 구함. #⁠산타컷 #⁠석탄당첨"} />
      <Bubble name="도토리" text="82.10점 받은 사람 등장" delay={20} />
      <Bubble name="민트" text="오늘 밤 석탄 54000개 받을 거야" delay={34} />
      <Bubble name="감자" text="잠깐 나도 내보내서 해 봄" delay={48} />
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
      <Sfx at={starts[1] + 178} name="thud" volume={0.8} />
      {[4, 20, 34, 48].map((f) => (
        <Sfx key={`b${f}`} at={starts[2] + f} name="pop" volume={0.45} />
      ))}
      <Sfx at={starts[3] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
