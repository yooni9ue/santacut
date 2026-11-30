import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, clamp, Coal, EndCard, fade, Gift, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, Stamp, SubCaption, T, timeline, usePop } from "../components";

// R4. 마감 카운트다운(플레이북 #15).
// daysLeft = 마지막 심사일(12/24)까지 남은 날. 12/17 → 7, 12/21 → 3, 12/24 → 0(D-DAY, 오늘 밤 0시 마감).
const D = [60, 120, 110, 110, 140, 110];
const { starts, total } = timeline(D);
export const COUNTDOWN_FRAMES = total;
export type CountdownProps = ReelProps & { daysLeft: number };

const dLabel = (n: number) => (n > 0 ? `D-${n}` : "D-DAY");

const Hook: React.FC<{ daysLeft: number }> = ({ daysLeft }) => (
  <Shake at={[14]} power={22}>
    <PunchIn>
      {daysLeft > 0 ? (
        <Slam lines={[["마감", dLabel(daysLeft)], ["아직도"], ["심사", "안", "받음?"]]} red={[0]} top={330} size={140} delay={-16} gap={6} />
      ) : (
        <Slam lines={[["마감", "D-DAY"], ["오늘", "밤", "0시"], ["컷", "닫힘"]]} red={[0]} top={330} size={140} delay={-16} gap={6} />
      )}
    </PunchIn>
  </Shake>
);

const steps = [
  { n: "1", text: "카톡방 메뉴에서\n대화 내보내기", at: 10 },
  { n: "2", text: "파일 올리면 산타가\n65점 컷으로 심사", at: 38 },
  { n: "3", text: "카드 받고\n단톡방에 인증", at: 66 },
];
const Step: React.FC<{ n: string; text: string; at: number; top: number; icon: React.ReactNode }> = ({ n, text, at, top, icon }) => {
  const p = usePop(at, 12);
  return (
    <div style={{ position: "absolute", top, left: SAFE.side, right: 150, display: "flex", alignItems: "center", gap: 30, transform: `translateX(${(1 - p) * 500}px)`, opacity: Math.min(1, p * 2) }}>
      <div style={{ flex: "0 0 auto", width: 110, height: 110, borderRadius: "50%", background: C.red, color: "#fff", fontSize: 64, fontWeight: 900, display: "flex", alignItems: "center", justifyContent: "center" }}>{n}</div>
      <div style={{ flex: 1, fontSize: 50, fontWeight: 900, letterSpacing: -1.5, lineHeight: 1.25, whiteSpace: "pre-line" }}>{text}</div>
      <div style={{ flex: "0 0 auto" }}>{icon}</div>
    </div>
  );
};

const Explainer: React.FC = () => (
  <AbsoluteFill>
    <BigCaption lines={["산타컷 받는 법"]} top={290} size={110} />
    <Step {...steps[0]} top={480} icon={
      <svg width="110" height="130" viewBox="0 0 44 54" fill="none">
        <path d="M3 3h26l12 12v36H3Z" fill="#fff" stroke={C.ink} strokeWidth="4" strokeLinejoin="round" />
        <path d="M11 26h22M11 35h22M11 44h14" stroke={C.red} strokeWidth="4" strokeLinecap="round" />
      </svg>
    } />
    <Step {...steps[1]} top={760} icon={<Stamp text="65점" delay={steps[1].at + 6} size={140} style={{}} />} />
    <Step {...steps[2]} top={1040} icon={<Gift size={130} />} />
  </AbsoluteFill>
);

const Clock: React.FC = () => {
  const frame = useCurrentFrame();
  const hand = interpolate(frame, [0, 50], [-150, 0], clamp);
  return (
    <svg width="300" height="300" viewBox="0 0 200 200">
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

const Deadline: React.FC = () => (
  <Shake at={[50]} power={12}>
    <BigCaption lines={["12/25 0시", "산타컷 닫힘"]} red={[1]} top={290} size={124} />
    <div style={{ position: "absolute", top: 600, width: W, display: "flex", justifyContent: "center" }}>
      <Clock />
    </div>
    <SubCaption text={"12월 24일 밤 11시 전에\n올리는 게 안전함"} top={950} delay={8} size={56} />
    <SubCaption text={"0시 넘어서 끝난 심사는\n반영이 안 돼요"} top={1140} delay={16} size={46} color="#555" weight={800} />
  </Shake>
);

const Ticket: React.FC<{ coal?: boolean; delay: number; top: number }> = ({ coal, delay, top }) => {
  const p = usePop(delay, 12);
  return (
    <div style={{ position: "absolute", top, left: SAFE.side + 20, right: SAFE.side + 50, background: coal ? C.coal : "#fff", color: coal ? "#fff" : C.ink, border: `5px solid ${C.ink}`, borderRadius: 30, padding: "30px 40px", boxShadow: `10px 12px 0 ${coal ? "#999" : C.red}`, transform: `translateX(${(1 - p) * (coal ? -700 : 700)}px) rotate(${coal ? 2 : -2}deg)`, display: "flex", alignItems: "center", justifyContent: "space-between" }}>
      <div>
        <div style={{ fontSize: 30, fontWeight: 800, opacity: 0.75 }}>{coal ? "석탄 당첨이면 · 예시" : "통과하면 · 예시"}</div>
        <div style={{ fontSize: coal ? 74 : 58, fontWeight: 900, letterSpacing: -2.5, marginTop: 6, lineHeight: 1.15, whiteSpace: "pre-line" }}>{coal ? "석탄은 택배로 감" : "12월 25일 새벽 2:24\n굴뚝 도착"}</div>
      </div>
      {coal ? <Coal size={140} /> : <Gift size={140} />}
    </div>
  );
};

const Delivery: React.FC = () => (
  <AbsoluteFill>
    <BigCaption lines={["도착 방식도 갈림"]} top={290} size={112} />
    <Ticket delay={6} top={470} />
    <Ticket coal delay={40} top={820} />
    <SubCaption text="도착 시각은 시뮬레이션이에요" top={1150} delay={56} size={40} color="#555" weight={700} />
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
          <Explainer />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-top" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[2]}>
          <Deadline />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[3]}>
          <Delivery />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-bottom" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[4]}>
          <Punch />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[5]}>
          <EndCard headline={daysLeft > 0 ? [`마감 ${dLabel(daysLeft)}`, "석탄 받기 전에 심사"] : ["오늘 밤 0시 마감", "밤 11시 전에 올려"]} size={110} teaser={teaser} />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      {[0, 2, 8, 14].map((f) => (
        <Sfx key={f} at={f} name={f === 14 ? "thud" : "pop"} volume={f === 14 ? 0.9 : 0.4} />
      ))}
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      {steps.map((s) => (
        <Sfx key={s.n} at={starts[1] + s.at} name="pop" volume={0.6} />
      ))}
      <Sfx at={starts[1] + steps[1].at + 6} name="thud" volume={0.6} />
      {Array.from({ length: 9 }).map((_, i) => (
        <Sfx key={`t${i}`} at={starts[2] + i * 6} name="tick" volume={0.55} />
      ))}
      <Sfx at={starts[2] + 50} name="ding" volume={0.6} />
      <Sfx at={starts[3] + 6} name="whoosh" volume={0.5} />
      <Sfx at={starts[3] + 40} name="fail" volume={0.5} />
      <Sfx at={starts[4] + 34} name="thud" volume={0.9} />
      <Sfx at={starts[5] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
