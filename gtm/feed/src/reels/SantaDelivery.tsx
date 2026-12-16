import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, clamp, Coal, EndCard, ExampleTag, fade, Highlight, HookBg, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, SubCaption, T, timeline, usePop } from "../components";
import { Judge, JudgeCard, PillStamp } from "../JudgmentUI";

// R9. 배송 조회 패러디(12/24 저녁): 산타 특송 조회 → 굴뚝 도착 예정 → 최종 선고 카드(GIFT_SENTENCE).
// 실제 택배사 화면을 흉내 내지 않는 일반 목록형이다. 제품에 배송 조회 화면은 없다(패러디라고 화면에 적는다).
// 도토리 82.10점(착한 아이, 총대 메는 애, 참가자 400명 중 12등, 12월 25일 새벽 1:07 도착)은 R2·R3와 같은 숫자다.
// 선물 이름은 서버 규칙(GiftName): 75점 이상이면 '반짝이는' + 유형 선물(총대 메는 애 → 모임장 전용 메가폰).
// 도착 시각은 서버 delivery_label 형식이고 시뮬레이션이다. 시즌은 12/25 0시에 닫힌다.
const D = [60, 170, 140, 110];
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
            <div style={{ fontSize: 64, fontWeight: 900, letterSpacing: 2 }}>SANTA-1224-0107</div>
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
  { time: "12.24 19:13", title: "심사 완료", desc: "82.10점 · 착한 아이 · 12등", at: 28 },
  { time: "12.24 19:13", title: "상차 완료", desc: "선물: 반짝이는 메가폰", at: 48 },
  { time: "12.25 00:00", title: "배송 출발", desc: "마감 0시, 썰매 이륙", at: 72 },
  { time: "12.25 01:07", title: "굴뚝 도착 예정", desc: "루돌프 휴게소 경유 중", at: 100 },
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
        <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 84, letterSpacing: -2 }}>받는 분: 도토리</span>
        <ExampleTag />
      </div>
      <div style={{ position: "absolute", top: 380, left: SAFE.side + 10, right: SAFE.side + 120 }}>
        {steps.map((s, i) => (
          <Row key={s.title} s={s} i={i} last={i === steps.length - 1} />
        ))}
      </div>
      <div style={{ position: "absolute", top: 740, right: SAFE.side + 20, opacity: fade(frame, 48, 52) }}>
        <PillStamp gift delay={50} size={52} rotate={-8} />
      </div>
      <SubCaption text="배송 조회는 패러디 · 도착 시각은 시뮬레이션" top={1330} delay={20} size={34} color="#555" weight={700} />
    </AbsoluteFill>
  );
};

const sentence: Judge = { kind: "GIFT_SENTENCE", gift: true, giftName: "반짝이는 모임장 전용 메가폰", delivery: "12월 25일 새벽 1:07", line: "반짝이는 모임장 전용 메가폰 당첨, 내년에도 이만큼만 하자" };
const Arrival: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <Shake at={[30]} power={16}>
      <BigCaption lines={["배송 완료(예정)"]} top={260} size={100} />
      <div style={{ position: "absolute", top: 390, width: W, display: "flex", justifyContent: "center" }}>
        <JudgeCard card={sentence} width={470} base={2} />
      </div>
      <Highlight text="선물 이름까지 정해 줌" top={1250} delay={50} size={60} />
      <div style={{ position: "absolute", top: 1345, left: SAFE.side, right: SAFE.side, display: "flex", alignItems: "center", justifyContent: "center", gap: 16, fontSize: 40, fontWeight: 900, color: C.coal, opacity: fade(frame, 70, 78) }}>
        <Coal size={70} />
        나쁜 아이면? 석탄 배송 확정
      </div>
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
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[3]}>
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
      <Sfx at={starts[2] + 70} name="pop" volume={0.45} />
      <Sfx at={starts[3] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
