import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, clamp, EndCard, ExampleTag, Highlight, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, SubCaption, T, timeline, usePop } from "../components";
import { cardName, JCard, JudgmentCard, SidePill } from "../ProductScreen";
import { DECK, NAUGHTY_1, NAUGHTY_2, NICE_1, NICE_2 } from "../deck";
import { PEOPLE, rankLabel } from "../data";

// R13. 착한 짓·나쁜 짓 증거 카드(히어로). 지금 심판 덱의 첫 네 장을 크게 보여 주고, 제목 바로 아래 "이유" 줄을 짚는다.
// 착한 짓 카드는 크림 + 빨간 칠 띠, 나쁜 짓 카드는 검정(#161514) + 흰 테두리 띠. 카드는 톡 누르면 바로 바뀐다(넘김 움직임 없음).
// 그다음 산타의 판정과 나머지 덱(방 안 칭호 → … → 우리 방 판결표)을 순서대로 빠르게 훑는다.
const ME = PEOPLE.me;
const D = [60, 140, 140, 120, 100, 110];
const { starts, total } = timeline(D);
export const EVIDENCE_FRAMES = total;
const CARD_W = 580;
const TAP = 70; // 1위 → 2위로 바뀌는 프레임

// 훅: 위는 크림(착한 짓), 아래는 검정(나쁜 짓)으로 나뉜 바탕
const Hook: React.FC = () => {
  const nice = usePop(10, 11);
  const naughty = usePop(18, 11);
  return (
    <AbsoluteFill style={{ background: "#fffaf0" }}>
      <div style={{ position: "absolute", left: -100, right: -100, top: 900, height: 1300, background: "#161514", transform: "rotate(-6deg)" }} />
      <Shake at={[12]} power={20}>
        <PunchIn>
          <Slam lines={[["산타", "판결"], ["증거", "공개"]]} red={[1]} top={330} size={160} delay={-14} gap={5} />
          <div style={{ position: "absolute", top: 760, width: W, display: "flex", justifyContent: "center", transform: `scale(${nice}) rotate(-3deg)` }}>
            <SidePill text="착한 짓 1위" k={3.4} />
          </div>
          <div style={{ position: "absolute", top: 1110, width: W, display: "flex", justifyContent: "center", transform: `scale(${naughty}) rotate(3deg)` }}>
            <SidePill naughty text="나쁜 짓 1위" k={3.4} />
          </div>
        </PunchIn>
      </Shake>
    </AbsoluteFill>
  );
};

// 큰 카드 한 쌍(1위 → 2위). focus는 이유 줄 짚기.
const Pair: React.FC<{ cards: [JCard, JCard]; title: string; why: string; red?: boolean }> = ({ cards, title, why, red }) => {
  const frame = useCurrentFrame();
  const second = frame >= TAP;
  const focus = interpolate(frame, [26, 32, 58, 64], [0, 1, 1, 0], clamp);
  const tap = frame >= TAP - 5 && frame < TAP + 5 ? interpolate(frame, [TAP - 5, TAP, TAP + 5], [1.3, 0.85, 1.15], clamp) : 0;
  const enter = interpolate(frame, [0, 14], [400, 0], { ...clamp, easing: (t) => 1 - Math.pow(1 - t, 3) });
  const showWhy = frame >= 26 && frame < TAP;
  return (
    <Shake at={[TAP + 2]} power={8}>
      <div style={{ position: "absolute", top: 240, left: SAFE.side, right: SAFE.side, display: "flex", alignItems: "center", justifyContent: "center", gap: 18 }}>
        <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 92, letterSpacing: -3, color: showWhy ? C.red : red ? C.red : C.ink, whiteSpace: "nowrap" }}>{showWhy ? why : title}</span>
        <ExampleTag text="예시 화면" />
      </div>
      <div style={{ position: "absolute", top: 365, width: W, display: "flex", justifyContent: "center", transform: `translateY(${enter}px) rotate(${red ? -1.2 : 1.2}deg)` }}>
        <div style={{ position: "relative", boxShadow: "0 24px 50px rgba(0,0,0,.22)", borderRadius: 24 }}>
          <JudgmentCard card={second ? cards[1] : cards[0]} width={CARD_W} focus={second ? 0 : focus} />
          {tap ? <div style={{ position: "absolute", top: 640, left: 420, width: 90, height: 90, borderRadius: "50%", background: "rgba(36,36,36,.25)", border: "4px solid rgba(255,255,255,.85)", transform: `scale(${tap})` }} /> : null}
        </div>
      </div>
    </Shake>
  );
};

// 산타의 판정 → 나머지 덱을 순서대로(카드마다 9프레임, 바로 바뀜)
const JUDGE_HOLD = 48;
const STEP = 9;
const Rest: React.FC = () => {
  const frame = useCurrentFrame();
  const i = frame < JUDGE_HOLD ? 4 : Math.min(DECK.length - 1, 5 + Math.floor((frame - JUDGE_HOLD) / STEP));
  const card = DECK[i];
  return (
    <AbsoluteFill>
      <div style={{ position: "absolute", top: 240, left: SAFE.side, right: SAFE.side, display: "flex", alignItems: "baseline", justifyContent: "center", gap: 20 }}>
        <span style={{ fontSize: 64, fontWeight: 900, color: C.muted, letterSpacing: -2 }}>{String(i + 1).padStart(2, "0")}/12</span>
        <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 92, letterSpacing: -3, color: i === 4 ? C.red : C.ink, whiteSpace: "nowrap" }}>{cardName(card)}</span>
      </div>
      <div style={{ position: "absolute", top: 365, width: W, display: "flex", justifyContent: "center", transform: "rotate(-1deg)" }}>
        <div style={{ boxShadow: "0 24px 50px rgba(0,0,0,.22)", borderRadius: 24 }}>
          <JudgmentCard card={card} width={CARD_W} />
        </div>
      </div>
    </AbsoluteFill>
  );
};

const Verdict: React.FC = () => {
  const frame = useCurrentFrame();
  const s = interpolate(frame, [16, 22, 26], [1.6, 0.94, 1], clamp);
  return (
    <Shake at={[22]} power={18}>
      <BigCaption lines={["읽씹 23번 했는데"]} top={300} size={110} />
      <div style={{ position: "absolute", top: 500, width: W, textAlign: "center", transform: `scale(${frame >= 16 ? s : 0})` }}>
        <div style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 190, color: C.red, letterSpacing: -6, lineHeight: 1 }}>착한 아이</div>
        <div style={{ fontSize: 120, fontWeight: 900, letterSpacing: -5, marginTop: 20 }}>
          {ME.score}
          <span style={{ fontSize: 50, color: C.muted, marginLeft: 10 }}>점</span>
        </div>
      </div>
      <Highlight text="증거가 있으니 반박 불가" top={990} delay={40} size={70} />
      <SubCaption text={`${ME.type} · ${rankLabel(ME)}`} top={1130} delay={50} size={42} />
      <SubCaption text={`선물 도착 예정 ${ME.arrival} · 시뮬레이션`} top={1210} delay={56} size={36} color={C.muted} weight={700} />
    </Shake>
  );
};

export const EvidenceCards: React.FC<ReelProps> = ({ guides, teaser }) => {
  const t = linearTiming({ durationInFrames: T });
  return (
    <Paper guides={guides} teaser={teaser}>
      <TransitionSeries>
        <TransitionSeries.Sequence durationInFrames={D[0]}>
          <Hook />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[1]}>
          <Pair cards={[NICE_1, NICE_2]} title="착한 짓 1·2위" why="이유까지 적어 줌" red />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[2]}>
          <Pair cards={[NAUGHTY_1, NAUGHTY_2]} title="나쁜 짓 1·2위" why="깎인 이유도 적음" />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[3]}>
          <Rest />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-bottom" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[4]}>
          <Verdict />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[5]}>
          <EndCard headline={["내 착한 짓 나쁜 짓", "이유까지 다 나옴"]} size={108} teaser={teaser} />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      <Sfx at={0} name="thud" volume={0.6} />
      {[2, 7].map((f) => (
        <Sfx key={f} at={f} name="pop" volume={0.4} />
      ))}
      <Sfx at={12} name="thud" volume={0.9} />
      <Sfx at={10} name="pop" volume={0.6} />
      <Sfx at={18} name="pop" volume={0.6} />
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      <Sfx at={starts[1] + 26} name="blip" volume={0.5} />
      <Sfx at={starts[1] + TAP} name="flip" volume={0.8} />
      <Sfx at={starts[1] + TAP + 8} name="ding" volume={0.4} />
      <Sfx at={starts[2] + 26} name="blip" volume={0.5} />
      <Sfx at={starts[2] + TAP} name="flip" volume={0.8} />
      <Sfx at={starts[2] + TAP + 8} name="fail" volume={0.4} />
      <Sfx at={starts[3] + 4} name="thud" volume={0.6} />
      {Array.from({ length: 7 }).map((_, i) => (
        <Sfx key={`r${i}`} at={starts[3] + JUDGE_HOLD + i * STEP} name="flip" volume={0.45} />
      ))}
      <Sfx at={starts[4] + 22} name="thud" volume={0.95} />
      <Sfx at={starts[4] + 24} name="ding" volume={0.5} />
      <Sfx at={starts[5] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
