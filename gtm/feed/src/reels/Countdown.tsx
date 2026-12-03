import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, clamp, Coal, EndCard, fade, Gift, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, SubCaption, T, timeline, usePop } from "../components";

// R4. 마감 카운트다운(플레이북 #15).
// daysLeft = 마지막 심사일(12/24)까지 남은 날. 12/17 → 7, 12/21 → 3, 12/24 → 0(D-DAY, 오늘 밤 0시 마감).
const D = [60, 130, 100, 140, 110];
const { starts, total } = timeline(D);
export const COUNTDOWN_FRAMES = total;
export type CountdownProps = ReelProps & { daysLeft: number };

const dLabel = (n: number) => (n > 0 ? `D-${n}` : "D-DAY");

// 알람 시계(훅 아래쪽을 채우는 소품). 바늘은 0시 직전.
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
        <div style={{ position: "absolute", top: 930, width: W, display: "flex", justifyContent: "center", transform: `rotate(${ring}deg)` }}>
          <AlarmClock />
        </div>
        {daysLeft > 0 ? (
          <Slam lines={[["마감", dLabel(daysLeft)], ["아직도"], ["심사", "안", "받음?"]]} red={[0]} top={330} size={140} delay={-16} gap={6} />
        ) : (
          <Slam lines={[["마감", "D-DAY"], ["오늘", "밤", "0시"], ["컷", "닫힘"]]} red={[0]} top={330} size={140} delay={-16} gap={6} />
        )}
      </PunchIn>
    </Shake>
  );
};

const steps = [
  { n: "1", text: "카톡방에서 대화 내보내기", at: 6 },
  { n: "2", text: "올리면 산타가 65점 컷 심사", at: 20 },
  { n: "3", text: "카드 받고 단톡방에 인증", at: 34 },
];
const Row: React.FC<{ n: string; text: string; at: number; top: number; joke?: boolean }> = ({ n, text, at, top, joke }) => {
  const frame = useCurrentFrame();
  const p = usePop(at, 12);
  const strike = joke ? interpolate(frame, [at + 16, at + 24], [0, 100], clamp) : 0;
  return (
    <div style={{ position: "absolute", top, left: SAFE.side, right: 150, display: "flex", alignItems: "center", gap: 24, transform: `translateX(${(1 - p) * 500}px)`, opacity: Math.min(1, p * 2) }}>
      <div style={{ flex: "0 0 auto", width: 88, height: 88, borderRadius: "50%", background: joke ? C.coal : C.red, color: "#fff", fontSize: 52, fontWeight: 900, display: "flex", alignItems: "center", justifyContent: "center" }}>{n}</div>
      <div style={{ position: "relative", fontSize: 46, fontWeight: 900, letterSpacing: -1.5, color: joke ? C.coal : C.ink, whiteSpace: "nowrap" }}>
        {text}
        {joke ? <div style={{ position: "absolute", left: -6, right: -6, top: "50%", height: 8, transform: `scaleX(${strike / 100})`, transformOrigin: "left", background: C.red, borderRadius: 4 }} /> : null}
      </div>
    </div>
  );
};

// 방법 3단계 + 농담 한 줄 + 마감 안내를 한 장면(약 4초)에.
const HowTo: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <AbsoluteFill>
      <BigCaption lines={["산타컷 받는 법"]} top={290} size={104} />
      {steps.map((st, i) => (
        <Row key={st.n} {...st} top={440 + i * 130} />
      ))}
      <Row n="4" text="미루다가 석탄 받기" at={48} top={830} joke />
      <div style={{ position: "absolute", top: 940, left: SAFE.side + 300, fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 56, color: C.red, opacity: fade(frame, 72, 76), transform: "rotate(-5deg)" }}>↑ 이건 빼고</div>
      <SubCaption text={"12/25 0시 닫힘 · 12월 24일 밤 11시 전에\n올리는 게 안전함"} top={1060} delay={36} size={44} />
      <SubCaption text="0시 넘어서 끝난 심사는 반영 안 됨" top={1210} delay={42} size={46} color="#555" weight={800} />
    </AbsoluteFill>
  );
};

const Ticket: React.FC<{ coal?: boolean; delay: number; top: number }> = ({ coal, delay, top }) => {
  const p = usePop(delay, 12);
  return (
    <div style={{ position: "absolute", top, left: SAFE.side + 20, right: SAFE.side + 50, background: coal ? C.coal : "#fff", color: coal ? "#fff" : C.ink, border: `5px solid ${C.ink}`, borderRadius: 30, padding: "26px 36px", boxShadow: `10px 12px 0 ${coal ? "#999" : C.red}`, transform: `translateX(${(1 - p) * (coal ? -700 : 700)}px) rotate(${coal ? 2 : -2}deg)`, display: "flex", alignItems: "center", justifyContent: "space-between" }}>
      <div>
        <div style={{ fontSize: 30, fontWeight: 800, opacity: 0.75 }}>{coal ? "석탄 당첨이면 · 예시" : "통과하면 · 예시"}</div>
        <div style={{ fontSize: coal ? 64 : 52, fontWeight: 900, letterSpacing: -2.5, marginTop: 4, lineHeight: 1.15, whiteSpace: "pre-line" }}>{coal ? "석탄은 택배로 감" : "12월 25일 새벽 2:24\n굴뚝 도착"}</div>
        <div style={{ display: "inline-block", marginTop: 10, background: coal ? "#fff" : C.ink, color: coal ? C.ink : "#fff", borderRadius: 10, padding: "4px 14px", fontSize: 32, fontWeight: 900 }}>{coal ? "전국 352등 · 상위 88%" : "전국 97등 · 상위 25%"}</div>
      </div>
      {coal ? <Coal size={130} stroke="#fff" /> : <Gift size={130} />}
    </div>
  );
};

const Delivery: React.FC = () => (
  <AbsoluteFill>
    <BigCaption lines={["도착 방식도 갈림"]} top={290} size={112} />
    <Ticket delay={4} top={460} />
    <Ticket coal delay={32} top={850} />
    <SubCaption text="도착 시각은 시뮬레이션임" top={1250} delay={46} size={40} color="#555" weight={700} />
  </AbsoluteFill>
);

const Punch: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <Shake at={[34]} power={18}>
      <BigCaption lines={["미루기엔", "너무 내향적인 나"]} top={400} size={120} />
      {frame >= 30 ? <Slam lines={[["근데", "석탄은"], ["받기", "싫음"]]} red={[0, 1]} top={800} size={140} delay={30} gap={4} /> : null}
      <div style={{ position: "absolute", top: 1170, width: W, display: "flex", justifyContent: "center", opacity: fade(frame, 50, 58) }}>
        <Coal size={150} />
      </div>
    </Shake>
  );
};

export const Countdown: React.FC<CountdownProps> = ({ guides, teaser, daysLeft }) => {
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
        <TransitionSeries.Transition presentation={slide({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[2]}>
          <Delivery />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-bottom" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[3]}>
          <Punch />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[4]}>
          <EndCard headline={daysLeft > 0 ? [`마감 ${dLabel(daysLeft)}`, "석탄 받기 전에 심사"] : ["오늘 밤 0시 마감", "밤 11시 전에 올려"]} size={110} teaser={teaser} />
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
      <Sfx at={starts[1] + 48} name="pop" volume={0.6} />
      <Sfx at={starts[1] + 64} name="fail" volume={0.5} />
      <Sfx at={starts[2] + 4} name="whoosh" volume={0.5} />
      <Sfx at={starts[2] + 32} name="fail" volume={0.5} />
      <Sfx at={starts[3] + 34} name="thud" volume={0.9} />
      <Sfx at={starts[4] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
