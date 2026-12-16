import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, clamp, EndCard, ExampleTag, fade, Highlight, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, SubCaption, T, timeline, usePop } from "../components";
import { ConclusionPoster } from "../ProductScreen";
import { PEOPLE } from "../data";

// R8. 컷 65점, 1점 차이. 땅콩 65.10 착한 아이(무난한 모범생, 618등, 선물 618번째, 12월 25일 새벽 3:47)
// vs 나 64.10 나쁜 아이(새벽 감성 올빼미, 652등, 선물 순서 해당 없음). 숫자는 src/data.ts(참가자 1,284명).
// 카드 장면은 두 사람의 결론 카드 공유 이미지(ConclusionPoster)를 나란히 놓는다.
const NUT = PEOPLE.ddangkong;
const ME = PEOPLE.oneShort;
const D = [60, 136, 150, 120, 110];
const { starts, total } = timeline(D);
export const ONE_POINT_FRAMES = total;
const FRIEND_STOP = 52;
const ME_STOP = 96;

const Hook: React.FC = () => {
  const frame = useCurrentFrame();
  const split = interpolate(frame, [0, 10], [0, 1], { ...clamp, easing: (t) => 1 - Math.pow(1 - t, 3) });
  return (
    <AbsoluteFill>
      <AbsoluteFill style={{ background: C.coal }} />
      <AbsoluteFill style={{ background: C.red, clipPath: `polygon(0 0, ${100 * split}% 0, ${55 * split}% 100%, 0 100%)` }} />
      <Shake at={[14]} power={22}>
        <PunchIn>
          <Slam lines={[["컷", "65점"], ["1점", "차이로"], ["갈림"]]} red={[2]} top={320} size={150} delay={-14} gap={5} ink="#fff" accent={C.gold} />
          {/* 점수는 숨긴다(리빌에서 공개). 누가 선물인지도 아직 안 보인다 */}
          <div style={{ position: "absolute", top: 930, left: SAFE.side, right: SAFE.rightRail + 10, display: "flex", justifyContent: "space-between", color: "#fff", opacity: fade(frame, 4, 10) }}>
            {["땅콩", "나"].map((name, i) => (
              <div key={name} style={{ textAlign: "center", width: 360 }}>
                <div style={{ margin: "0 auto", width: 200, height: 200, borderRadius: 40, border: "8px dashed #fff", display: "flex", alignItems: "center", justifyContent: "center", fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 170, lineHeight: 1, transform: `rotate(${i ? 6 : -6}deg)` }}>?</div>
                <div style={{ fontSize: 96, fontWeight: 900, letterSpacing: -4, lineHeight: 1.1, marginTop: 16 }}>??.??</div>
                <div style={{ fontSize: 40, fontWeight: 900 }}>{name}</div>
              </div>
            ))}
          </div>
        </PunchIn>
      </Shake>
    </AbsoluteFill>
  );
};

const Meter: React.FC<{ name: string; value: number; top: number; stopped: boolean; pass: boolean }> = ({ name, value, top, stopped, pass }) => {
  const pct = ((value - 40) / 40) * 100; // 40~80점 구간을 막대로
  const color = stopped ? (pass ? C.red : C.coal) : C.ink;
  return (
    <div style={{ position: "absolute", top, left: SAFE.side, right: SAFE.side + 20 }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "baseline" }}>
        <span style={{ fontSize: 50, fontWeight: 900, letterSpacing: -1.5 }}>{name}</span>
        <span style={{ fontSize: 150, fontWeight: 900, letterSpacing: -7, lineHeight: 1, color }}>{value.toFixed(2)}</span>
      </div>
      <div style={{ position: "relative", height: 44, marginTop: 14, borderRadius: 22, background: C.surface, border: `4px solid ${C.ink}` }}>
        <div style={{ width: `${Math.max(0, Math.min(100, pct))}%`, height: "100%", background: color, borderRadius: 22 }} />
        <div style={{ position: "absolute", left: "62.5%", top: -22, width: 7, height: 88, background: C.red }} />
      </div>
      {stopped ? (
        <div style={{ marginTop: 12, fontSize: 46, fontWeight: 900, color, letterSpacing: -1 }}>{pass ? "컷 통과 · 선물" : "컷 0.90점 모자람 · 석탄"}</div>
      ) : null}
    </div>
  );
};

const Reveal: React.FC = () => {
  const frame = useCurrentFrame();
  const friend = interpolate(frame, [10, FRIEND_STOP], [40, 65.1], { ...clamp, easing: (t) => 1 - Math.pow(1 - t, 2) });
  // 나는 64점대에서 한참 버티다 멈춘다
  const me = frame < 50 ? interpolate(frame, [10, 50], [40, 63.4], { ...clamp, easing: (t) => 1 - Math.pow(1 - t, 2) }) : interpolate(frame, [50, ME_STOP], [63.4, 64.1], clamp);
  return (
    <Shake at={[ME_STOP]} power={20}>
      <BigCaption lines={["두구두구…"]} top={270} size={110} />
      <div style={{ position: "absolute", top: 400, left: SAFE.side, right: SAFE.side + 20, textAlign: "right", fontSize: 36, fontWeight: 900, color: C.red }}>컷 65 ↓</div>
      <Meter name="땅콩" value={friend} top={460} stopped={frame >= FRIEND_STOP} pass />
      <Meter name="나" value={me} top={820} stopped={frame >= ME_STOP} pass={false} />
      {frame >= ME_STOP + 8 ? <Highlight text="1점 차이" top={1210} delay={ME_STOP + 8} size={90} rotate={-3} /> : null}
    </Shake>
  );
};

const PosterDrop: React.FC<{ coal?: boolean; delay: number; left: number }> = ({ coal, delay, left }) => {
  const p = usePop(delay, 13);
  return (
    <div style={{ position: "absolute", top: 380, left, transform: `translateY(${(1 - p) * (coal ? 1100 : -1100)}px) rotate(${coal ? 3 : -3}deg)`, boxShadow: "0 24px 50px rgba(0,0,0,.25)" }}>
      <ConclusionPoster p={coal ? ME : NUT} width={390} />
    </div>
  );
};
const Cards: React.FC = () => (
  <Shake at={[14, 64]} power={14}>
    <div style={{ position: "absolute", top: 250, left: SAFE.side, right: SAFE.side, display: "flex", alignItems: "center", justifyContent: "center", gap: 18 }}>
      <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 80, letterSpacing: -2 }}>둘이 받은 판정서</span>
      <ExampleTag />
    </div>
    <PosterDrop delay={0} left={70} />
    <PosterDrop coal delay={50} left={W - SAFE.rightRail - 390} />
    <SubCaption text="땅콩 65.10 · 나 64.10" top={1110} delay={70} size={46} />
  </Shake>
);

const items = [
  { text: "등수는 34등 차이", at: 30 },
  { text: "땅콩은 새벽 3:47 선물 도착", at: 44 },
  { text: "내 선물 순서는 해당 없음", at: 58 },
];
const Meme: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <AbsoluteFill>
      <BigCaption lines={["딱 1점", "차이인데"]} red={[1]} top={290} size={140} />
      {items.map((it, i) => {
        const p = usePop(it.at, 12);
        return (
          <div key={it.text} style={{ position: "absolute", top: 650 + i * 110, left: SAFE.side + 20, right: SAFE.side + 60, fontSize: 52, fontWeight: 900, letterSpacing: -1.5, transform: `translateX(${(1 - p) * 600}px)`, opacity: Math.min(1, p * 2), whiteSpace: "nowrap" }}>
            · {it.text}
          </div>
        );
      })}
      <Highlight text="0.90점이 석탄 한 덩이" top={1030} delay={76} size={76} />
      <div style={{ position: "absolute", top: 1200, width: W, textAlign: "center", fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 60, color: C.coal, opacity: fade(frame, 84, 90) }}>받을 것: 석탄 한 덩이</div>
    </AbsoluteFill>
  );
};

export const OnePoint: React.FC<ReelProps> = ({ guides, teaser }) => {
  const t = linearTiming({ durationInFrames: T });
  return (
    <Paper guides={guides} teaser={teaser}>
      <TransitionSeries>
        <TransitionSeries.Sequence durationInFrames={D[0]}>
          <Hook />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-bottom" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[1]}>
          <Reveal />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[2]}>
          <Cards />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[3]}>
          <Meme />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[4]}>
          <EndCard headline={["컷 65점", "넌 넘냐?"]} teaser={teaser} />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      <Sfx at={0} name="whoosh" volume={0.6} />
      <Sfx at={2} name="pop" volume={0.4} />
      <Sfx at={14} name="thud" volume={0.9} />
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      <Sfx at={starts[1] + FRIEND_STOP - 38} name="roll" volume={0.45} />
      <Sfx at={starts[1] + FRIEND_STOP} name="ding" volume={0.6} />
      {Array.from({ length: 6 }).map((_, i) => (
        <Sfx key={`t${i}`} at={starts[1] + FRIEND_STOP + 8 + i * 6} name="tick" volume={0.55} />
      ))}
      <Sfx at={starts[1] + ME_STOP} name="thud" volume={0.95} />
      <Sfx at={starts[1] + ME_STOP + 3} name="fail" volume={0.6} />
      <Sfx at={starts[2] + 14} name="thud" volume={0.85} />
      <Sfx at={starts[2] + 16} name="ding" volume={0.35} />
      <Sfx at={starts[2] + 64} name="thud" volume={0.95} />
      <Sfx at={starts[2] + 67} name="fail" volume={0.45} />
      {items.map((it) => (
        <Sfx key={it.text} at={starts[3] + it.at} name="pop" volume={0.5} />
      ))}
      <Sfx at={starts[3] + 76} name="thud" volume={0.7} />
      <Sfx at={starts[4] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
