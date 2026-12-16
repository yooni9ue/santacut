import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, clamp, EndCard, ExampleTag, fade, Highlight, HookBg, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, Stamp, SubCaption, T, timeline, usePop } from "../components";
import { ConclusionPoster, VerdictCard } from "../ProductScreen";
import { num, PEOPLE } from "../data";

// R9. 배송 조회 패러디(12/24 저녁): 산타 특송 조회 → 결과 화면 판정 패널(선물 순서·도착 예정) → 결론 카드 공유.
// 실제 택배사 화면을 흉내 내지 않는 일반 목록형이다. 제품에 배송 조회 화면은 없다(패러디라고 화면에 적는다).
// 받는 사람은 R1과 같은 72.40점 착한 아이(참가자 1,284명 중 311등, 선물 311번째, 12월 25일 새벽 2:24, src/data.ts PEOPLE.me).
// 도착 시각은 서버 delivery_label 형식(분 단위)이고 시뮬레이션이다. 시즌은 12/25 0시에 닫힌다.
const ME = PEOPLE.me;
const D = [60, 170, 140, 120, 110];
const { starts, total } = timeline(D);
export const DELIVERY_FRAMES = total;

const Truck: React.FC<{ size?: number }> = ({ size = 360 }) => (
  <svg width={size} height={size * 0.55} viewBox="0 0 200 110" fill="none">
    <path d="M10 70c20 16 150 16 176 0" stroke={C.ink} strokeWidth="6" strokeLinecap="round" />
    <path d="M186 70c8-4 10-14 4-18" stroke={C.ink} strokeWidth="6" strokeLinecap="round" />
    <path d="M24 64V30c0-6 4-10 10-10h110l16 22v22Z" fill={C.red} stroke={C.ink} strokeWidth="5" strokeLinejoin="round" />
    <rect x="44" y="4" width="40" height="30" rx="4" fill="#fff" stroke={C.ink} strokeWidth="5" />
    <path d="M64 4v30M44 19h40" stroke={C.red} strokeWidth="5" />
    <rect x="92" y="10" width="34" height="24" rx="4" fill={C.gold} stroke={C.ink} strokeWidth="5" />
  </svg>
);

const Hook: React.FC = () => {
  const frame = useCurrentFrame();
  const x = interpolate(frame, [0, 18], [-700, 0], { ...clamp, easing: (t) => 1 - Math.pow(1 - t, 3) });
  return (
    <HookBg color={C.surface}>
      <Shake at={[18]} power={18}>
        <PunchIn>
          <div style={{ position: "absolute", top: 240, left: 0, right: 0, height: 74, background: C.red, color: "#fff", display: "flex", alignItems: "center", justifyContent: "center", fontSize: 40, fontWeight: 900, letterSpacing: 2 }}>산타 특송 · 배송 조회</div>
          <Slam lines={[["선물", "배송"], ["조회", "해", "봄"]]} red={[0]} top={380} size={160} delay={-14} gap={5} />
          <div style={{ position: "absolute", top: 820, left: SAFE.side + 20, right: SAFE.side + 20, background: "#fff", border: `5px solid ${C.ink}`, borderRadius: 26, padding: "22px 32px", opacity: fade(frame, 0, 3) }}>
            <div style={{ fontSize: 32, fontWeight: 800, color: C.muted }}>운송장 번호</div>
            <div style={{ fontSize: 64, fontWeight: 900, letterSpacing: 2 }}>SANTA-1225-0224</div>
          </div>
          <div style={{ position: "absolute", top: 1070, width: W, display: "flex", justifyContent: "center", transform: `translateX(${x}px)` }}>
            <Truck />
          </div>
        </PunchIn>
      </Shake>
    </HookBg>
  );
};

const steps = [
  { time: "12.24 19:12", title: "접수", desc: "올해_단톡방.txt 받음", at: 8 },
  { time: "12.24 19:13", title: "심사 완료", desc: `${ME.score}점 · 착한 아이`, at: 28 },
  { time: "12.24 19:13", title: "선물 명단 등재", desc: `선물 순서 ${num(ME.rank)}번째`, at: 48 },
  { time: "12.25 00:00", title: "배송 출발", desc: "마감 0시, 썰매 이륙", at: 72 },
  { time: "12.25 02:24", title: "선물 도착 예정", desc: "루돌프 휴게소 경유 중", at: 100 },
];
const Row: React.FC<{ s: (typeof steps)[number]; i: number; last: boolean }> = ({ s, i, last }) => {
  const frame = useCurrentFrame();
  const p = usePop(s.at, 13);
  const live = last && frame >= s.at;
  const blink = live ? 0.55 + 0.45 * Math.abs(Math.sin((frame - s.at) / 5)) : 1;
  return (
    <div style={{ position: "relative", display: "flex", gap: 26, minHeight: 165, transform: `translateX(${(1 - p) * 300}px)`, opacity: Math.min(1, p * 2) }}>
      <div style={{ flex: "0 0 auto", width: 54, display: "flex", flexDirection: "column", alignItems: "center" }}>
        <div style={{ width: 46, height: 46, borderRadius: "50%", background: live ? C.red : C.ink, border: `5px solid ${C.ink}`, opacity: blink, marginTop: 6 }} />
        {i < steps.length - 1 ? <div style={{ flex: 1, width: 6, background: C.line }} /> : null}
      </div>
      <div style={{ paddingBottom: 18 }}>
        <div style={{ fontSize: 36, fontWeight: 800, color: C.muted }}>{s.time}</div>
        <div style={{ fontSize: 62, fontWeight: 900, letterSpacing: -2, color: live ? C.red : C.ink, lineHeight: 1.12 }}>{s.title}</div>
        <div style={{ fontSize: 42, fontWeight: 700, color: "#3c3c37", whiteSpace: "nowrap" }}>{s.desc}</div>
      </div>
    </div>
  );
};

const Tracking: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <AbsoluteFill>
      <div style={{ position: "absolute", top: 250, left: SAFE.side, right: SAFE.side, display: "flex", justifyContent: "space-between", alignItems: "center" }}>
        <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 84, letterSpacing: -2 }}>받는 분: 나</span>
        <ExampleTag />
      </div>
      <div style={{ position: "absolute", top: 380, left: SAFE.side + 10, right: SAFE.side + 120 }}>
        {steps.map((s, i) => (
          <Row key={s.title} s={s} i={i} last={i === steps.length - 1} />
        ))}
      </div>
      <div style={{ position: "absolute", top: 740, right: SAFE.side + 20, opacity: fade(frame, 48, 52) }}>
        <Stamp text="선물 명단 등재" delay={50} size={210} rotate={-12} />
      </div>
      <SubCaption text="배송 조회는 패러디 · 도착 시각은 시뮬레이션" top={1330} delay={20} size={34} color="#555" weight={700} />
    </AbsoluteFill>
  );
};

const Arrival: React.FC = () => (
  <Shake at={[30]} power={16}>
    <BigCaption lines={["진짜 화면엔 이렇게"]} top={250} size={100} />
    <div style={{ position: "absolute", top: 400, width: W, display: "flex", justifyContent: "center" }}>
      <VerdictCard p={ME} delay={2} width={600} label="내 결과 화면" />
    </div>
    <SubCaption text="나쁜 아이면 선물 순서는 '해당 없음'" top={1330} delay={60} size={36} color="#555" weight={700} />
  </Shake>
);

const Share: React.FC = () => {
  const p = usePop(4, 13);
  return (
    <Shake at={[16]} power={12}>
      <BigCaption lines={["판정서로 공유"]} top={250} size={100} />
      <div style={{ position: "absolute", top: 390, width: W, display: "flex", justifyContent: "center" }}>
        <div style={{ transform: `translateY(${(1 - p) * 900}px) rotate(-3deg)`, boxShadow: "0 30px 60px rgba(0,0,0,.25)" }}>
          <ConclusionPoster p={ME} width={470} />
        </div>
      </div>
      <Highlight text="썰매 짐칸 예약 완료" top={1250} delay={40} size={66} />
    </Shake>
  );
};

export const SantaDelivery: React.FC<ReelProps> = ({ guides, teaser }) => {
  const t = linearTiming({ durationInFrames: T });
  return (
    <Paper guides={guides} teaser={teaser}>
      <TransitionSeries>
        <TransitionSeries.Sequence durationInFrames={D[0]}>
          <Hook />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[1]}>
          <Tracking />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-top" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[2]}>
          <Arrival />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-bottom" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[3]}>
          <Share />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[4]}>
          <EndCard headline={teaser ? ["산타 출발 0시", "도착은 새벽"] : ["산타 출발 0시", "밤 11시 전에 올려"]} size={110} teaser={teaser} />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      <Sfx at={0} name="whoosh" volume={0.6} />
      <Sfx at={2} name="pop" volume={0.4} />
      <Sfx at={18} name="thud" volume={0.9} />
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      {steps.map((s) => (
        <Sfx key={s.title} at={starts[1] + s.at} name="blip" volume={0.6} />
      ))}
      <Sfx at={starts[1] + 50} name="thud" volume={0.8} />
      <Sfx at={starts[1] + 100} name="ding" volume={0.5} />
      <Sfx at={starts[2] + 30} name="thud" volume={0.95} />
      <Sfx at={starts[2] + 32} name="ding" volume={0.45} />
      <Sfx at={starts[3] + 16} name="thud" volume={0.8} />
      <Sfx at={starts[3] + 40} name="pop" volume={0.45} />
      <Sfx at={starts[4] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
