import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, clamp, Coal, EndCard, ExampleTag, fade, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, SubCaption, T, timeline, usePop } from "../components";
import { cardName, DeckPage, Phone, WaitingPage } from "../ProductScreen";
import { DECK } from "../deck";

// R12. 마감 카운트다운(D-3 / D-DAY). 지금 결과 화면 흐름을 그대로 보여 준다:
// 대기 화면("산타가 착한 짓·나쁜 짓을 정리하는 중.") → 덱이 다 써지면 바로 결과 → 착한 짓 1위부터 12장 덱(덱 끝에 기다리는 자리 없음).
// daysLeft = 마지막 심사일(12/24)까지 남은 날. 12/21 → 3, 12/24 → 0(D-DAY, 오늘 밤 0시 마감).
const D = [60, 120, 200, 110, 110];
const { starts, total } = timeline(D);
export const DEADLINE_FRAMES = total;
export type DeadlineProps = ReelProps & { daysLeft: number };
const dLabel = (n: number) => (n > 0 ? `D-${n}` : "D-DAY");

// 알람 시계(훅 아래쪽 소품). 바늘은 0시 직전.
const AlarmClock: React.FC = () => (
  <svg width="420" height="420" viewBox="0 0 200 200">
    <path d="M38 40 22 24M162 40l16-16" stroke={C.ink} strokeWidth="10" strokeLinecap="round" />
    <circle cx="44" cy="40" r="20" fill={C.red} stroke={C.ink} strokeWidth="6" />
    <circle cx="156" cy="40" r="20" fill={C.red} stroke={C.ink} strokeWidth="6" />
    <circle cx="100" cy="108" r="78" fill="#fff" stroke={C.ink} strokeWidth="9" />
    {Array.from({ length: 12 }).map((_, i) => (
      <line key={i} x1="100" y1="38" x2="100" y2={i % 3 === 0 ? 52 : 46} stroke={C.ink} strokeWidth={i % 3 === 0 ? 6 : 3} transform={`rotate(${i * 30} 100 108)`} />
    ))}
    <line x1="100" y1="108" x2="100" y2="62" stroke={C.ink} strokeWidth="8" strokeLinecap="round" transform="rotate(-6 100 108)" />
    <line x1="100" y1="108" x2="100" y2="50" stroke={C.red} strokeWidth="5" strokeLinecap="round" transform="rotate(-18 100 108)" />
    <circle cx="100" cy="108" r="8" fill={C.red} />
    <path d="M18 70 6 64M18 100H4M182 70l12-6M182 100h14" stroke={C.red} strokeWidth="6" strokeLinecap="round" />
  </svg>
);

const Hook: React.FC<{ daysLeft: number }> = ({ daysLeft }) => {
  const frame = useCurrentFrame();
  const ring = Math.sin(frame * 1.6) * 7;
  return (
    <Shake at={[14]} power={22}>
      <PunchIn>
        <div style={{ position: "absolute", top: 960, width: W, display: "flex", justifyContent: "center", transform: `rotate(${ring}deg)` }}>
          <AlarmClock />
        </div>
        {daysLeft > 0 ? (
          <Slam lines={[["마감", dLabel(daysLeft)], ["산타", "판결문"], ["아직", "안", "받음?"]]} red={[0]} top={330} size={140} delay={-16} gap={6} />
        ) : (
          <Slam lines={[["마감", "D-DAY"], ["오늘", "밤", "0시"], ["컷", "닫힘"]]} red={[0]} top={330} size={140} delay={-16} gap={6} />
        )}
      </PunchIn>
    </Shake>
  );
};

const steps = [
  { n: "1", text: "카톡방에서 대화 내보내기", at: 6 },
  { n: "2", text: "올리면 산타가 65점 컷 심사", at: 18 },
  { n: "3", text: "판정서 단톡방에 공유", at: 30 },
];
const Row: React.FC<{ n: string; text: string; at: number; top: number }> = ({ n, text, at, top }) => {
  const p = usePop(at, 12);
  return (
    <div style={{ position: "absolute", top, left: SAFE.side, right: SAFE.rightRail, display: "flex", alignItems: "center", gap: 24, transform: `translateX(${(1 - p) * 500}px)`, opacity: Math.min(1, p * 2) }}>
      <div style={{ flex: "0 0 auto", width: 88, height: 88, borderRadius: "50%", background: C.red, color: "#fff", fontSize: 52, fontWeight: 900, display: "flex", alignItems: "center", justifyContent: "center" }}>{n}</div>
      <div style={{ fontSize: 46, fontWeight: 900, letterSpacing: -1.5, whiteSpace: "nowrap" }}>{text}</div>
    </div>
  );
};

const HowTo: React.FC = () => (
  <AbsoluteFill>
    <BigCaption lines={["산타컷 받는 법"]} top={290} size={104} />
    {steps.map((st, i) => (
      <Row key={st.n} {...st} top={450 + i * 140} />
    ))}
    <SubCaption text={"12/25 0시 닫힘 · 12월 24일 밤 11시 전에\n올리는 게 안전함"} top={930} delay={44} size={44} />
    <SubCaption text="0시 넘어서 끝난 심사는 반영 안 됨" top={1080} delay={52} size={44} color="#555" />
    <SubCaption text="공감·응원·존중·협력 4가지로 채점 · 재미로 보는 시뮬레이션" top={1180} delay={60} size={34} color={C.muted} weight={700} />
  </AbsoluteFill>
);

// 대기 화면 → 덱(착한 짓 1위 → 2위 → 나쁜 짓 1위 → 2위 → 산타의 판정). 카드는 넘김 움직임 없이 바로 바뀐다.
const OPEN = 46;
const SWIPES = [OPEN, OPEN + 32, OPEN + 64, OPEN + 96, OPEN + 128];
const captionFor = (frame: number) => {
  const at = SWIPES.filter((s) => frame >= s).length - 1; // -1 대기, 0.. 덱 카드
  if (at < 0) return { text: "다 정리되면 바로 열림", red: false };
  const card = DECK[at];
  return { text: `${String(at + 1).padStart(2, "0")} ${cardName(card)}`, red: card.kind === "NICE_TOP" };
};
const DeckRun: React.FC = () => {
  const frame = useCurrentFrame();
  const cap = captionFor(frame);
  return (
    <Shake at={[OPEN + 4]} power={8}>
      <div style={{ position: "absolute", top: 250, left: SAFE.side, right: SAFE.side, display: "flex", alignItems: "center", justifyContent: "center", gap: 18 }}>
        <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 86, letterSpacing: -2.5, color: cap.red ? C.red : C.ink, whiteSpace: "nowrap" }}>{cap.text}</span>
        <ExampleTag text="예시 화면" />
      </div>
      <div style={{ position: "absolute", top: 372, width: W, display: "flex", justifyContent: "center", transform: "scale(0.98)", transformOrigin: "center top" }}>
        <Phone delay={0} tilt={-1.5} swipes={SWIPES} pages={[<WaitingPage key="w" />, ...DECK.slice(0, 5).map((_, i) => <DeckPage key={i} deck={DECK} at={i} />)]} />
      </div>
    </Shake>
  );
};

const Punch: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <Shake at={[34]} power={18}>
      <BigCaption lines={["마감 미루다 놓치면"]} top={420} size={112} />
      {frame >= 30 ? <Slam lines={[["그게", "올해"], ["나쁜", "짓", "1위"]]} red={[1]} top={640} size={150} delay={30} gap={4} /> : null}
      <div style={{ position: "absolute", top: 1090, width: W, display: "flex", justifyContent: "center", opacity: fade(frame, 50, 58), transform: `rotate(${interpolate(frame, [50, 70], [-10, 0], clamp)}deg)` }}>
        <Coal size={170} />
      </div>
    </Shake>
  );
};

export const Deadline: React.FC<DeadlineProps> = ({ guides, teaser, daysLeft }) => {
  const t = linearTiming({ durationInFrames: T });
  return (
    <Paper guides={guides} teaser={teaser}>
      <TransitionSeries>
        <TransitionSeries.Sequence durationInFrames={D[0]}>
          <Hook daysLeft={daysLeft} />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[1]}>
          <HowTo />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-bottom" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[2]}>
          <DeckRun />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[3]}>
          <Punch />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[4]}>
          <EndCard headline={daysLeft > 0 ? [`마감 ${dLabel(daysLeft)}`, "판결문 받고 연말 끝"] : ["오늘 밤 0시 마감", "밤 11시 전에 올려"]} size={110} teaser={teaser} />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      {[0, 2, 8, 14].map((f) => (
        <Sfx key={f} at={f} name={f === 14 ? "thud" : "pop"} volume={f === 14 ? 0.9 : 0.4} />
      ))}
      {[0, 10, 20, 30, 40, 50].map((f) => (
        <Sfx key={`r${f}`} at={f + 3} name="tick" volume={0.5} />
      ))}
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      {steps.map((st) => (
        <Sfx key={st.n} at={starts[1] + st.at} name="pop" volume={0.6} />
      ))}
      <Sfx at={starts[2] + 10} name="roll" volume={0.4} />
      <Sfx at={starts[2] + OPEN} name="ding" volume={0.6} />
      {SWIPES.slice(1).map((s, i) => (
        <Sfx key={`f${i}`} at={starts[2] + s} name="flip" volume={0.7} />
      ))}
      <Sfx at={starts[2] + SWIPES[4] + 6} name="thud" volume={0.7} />
      <Sfx at={starts[3] + 34} name="thud" volume={0.9} />
      <Sfx at={starts[3] + 36} name="fail" volume={0.45} />
      <Sfx at={starts[4] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
