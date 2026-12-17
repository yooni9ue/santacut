import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { Bubble, clamp, EndCard, ExampleTag, fade, Highlight, HookBg, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, SubCaption, T, timeline, usePop } from "../components";
import { JCard, JudgmentPage, Phone, VerdictCard } from "../ProductScreen";
import { PEOPLE, typeLine } from "../data";

// R7. POV: 산타가 내 새벽 메시지를 셌음. 카운터가 212에서 멈춘다(심판 덱 NAUGHTY_TOP 카드의 횟수).
// 화자는 귤 47.80점 나쁜 아이(새벽 감성 올빼미, 참가자 1,284명 중 1,127등, src/data.ts PEOPLE.gyul). R3에 나오는 귤과 같은 사람이다.
// 착한 짓 카드(NICE_TOP)도 함께 보여 준다: 새벽에 한 착한 짓 4번. 숫자는 서버가 센 값이라는 설정이다.
// 제품 심판 덱 순서(착한 짓 1·2위 → 나쁜 짓 1·2위 → 산타의 판정)대로 착한 짓 1위 → 2위 → 나쁜 짓 1위(212번)에서 멈춘다.
const GYUL = PEOPLE.gyul;
const D = [60, 170, 140, 130, 110];
const { starts, total } = timeline(D);
export const THANKS_FRAMES = total;
const NAVY = "#1d2a44";
const NIGHT = 212;
const NICE_COUNT = 4;

const CARDS: JCard[] = [
  { kind: "NICE_TOP", ordinal: 1, label: "새벽 상담소상", chip: `새벽 고민 상담 ${NICE_COUNT}번`, quote: "괜찮아 내가 들어줄게", sentAt: "4월 21일 02:40", line: "잠은 안 잤지만 친구 고민은 다 들어 줬다." },
  { kind: "NICE_TOP", ordinal: 2, label: "플레이리스트상", chip: "노래 추천 9번", quote: "이 노래 들어 봐", sentAt: "3월 4일 01:14", line: "추천은 성실했다. 시간이 새벽이었을 뿐." },
  { kind: "NAUGHTY_TOP", ordinal: 1, label: "새벽 야근상", chip: `새벽 메시지 ${NIGHT}번`, quote: "자? 아 다들 자는구나", sentAt: "11월 8일 03:12", line: "새벽 3시에 '자?'를 보내는 건 질문이 아니라 알람이다." },
];

const Hook: React.FC = () => {
  const frame = useCurrentFrame();
  // 0~1프레임(첫 화면)에는 ?를 둔다. 굴러가다 16프레임에 212에서 선다.
  const n = Math.round(interpolate(frame, [2, 16], [0, NIGHT], { ...clamp, easing: (t) => 1 - Math.pow(1 - t, 2) }));
  const s = interpolate(frame, [16, 20, 24], [1.35, 0.95, 1], clamp);
  return (
    <HookBg color={NAVY}>
      <Shake at={[16]} power={20}>
        <PunchIn>
          <div style={{ position: "absolute", top: 270, width: W, textAlign: "center" }}>
            <span style={{ display: "inline-block", background: C.gold, color: C.ink, borderRadius: 14, padding: "6px 24px", fontSize: 46, fontWeight: 900, letterSpacing: -1 }}>POV</span>
          </div>
          <Slam lines={[["산타가", "내"], ["새벽", "메시지를"], ["세는", "중"]]} red={[1]} top={370} size={140} delay={-14} gap={5} ink="#fff" accent={C.gold} />
          <div style={{ position: "absolute", top: 880, width: W, textAlign: "center", color: "#fff" }}>
            <div style={{ fontSize: 44, fontWeight: 800, color: "#b9c3d8", opacity: fade(frame, 0, 2) }}>새벽(0~5시)에 보낸 메시지</div>
            <div style={{ fontSize: 300, fontWeight: 900, letterSpacing: -12, lineHeight: 1, color: frame < 16 ? "#fff" : C.gold }}>
              <span style={{ display: "inline-block", transform: `scale(${s})` }}>{frame < 2 ? "?" : n}</span>
              <span style={{ fontSize: 110, letterSpacing: -2, marginLeft: 10 }}>번</span>
            </div>
          </div>
        </PunchIn>
      </Shake>
    </HookBg>
  );
};

// 한 달에 하나씩 지나가는 내 새벽 말풍선. 마지막에 착한 짓 하나가 나온다.
const months = [
  { text: "자?", time: "1월 · 새벽 2:51" },
  { text: "배고프다", time: "2월 · 새벽 3:30" },
  { text: "이 노래 들어 봐", time: "3월 · 새벽 1:14" },
  { text: "괜찮아 내가 들어줄게", time: "4월 · 새벽 2:40", nice: true },
  { text: "아 잠이 안 와", time: "6월 · 새벽 4:02" },
  { text: "내일 몇 시였지", time: "8월 · 새벽 3:05" },
  { text: "자? 아 다들 자는구나", time: "11월 · 새벽 3:12" },
];
const STEP = 18;
const Scan: React.FC = () => {
  const frame = useCurrentFrame();
  const i = Math.min(months.length - 1, Math.max(0, Math.floor((frame - 8) / STEP)));
  const m = months[i];
  const night = Math.round(interpolate(frame, [8, 8 + months.length * STEP], [0, NIGHT], clamp));
  const nice = Math.round(interpolate(frame, [8 + 3 * STEP, 8 + months.length * STEP], [1, NICE_COUNT], clamp)) * (i >= 3 ? 1 : 0);
  const niceFlash = i === 3;
  const p = usePop(8 + i * STEP, 12);
  const done = frame >= 8 + months.length * STEP;
  return (
    <AbsoluteFill>
      <div style={{ position: "absolute", top: 270, left: SAFE.side, right: SAFE.side, display: "flex", justifyContent: "space-between", alignItems: "center" }}>
        <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 86, letterSpacing: -2 }}>1월부터 한 줄씩</span>
        <ExampleTag />
      </div>
      <div style={{ position: "absolute", top: 400, left: SAFE.side, right: SAFE.side, display: "flex", gap: 20 }}>
        <div style={{ flex: 1, background: C.ink, color: "#fff", border: `4px solid ${C.ink}`, borderRadius: 24, padding: "18px 26px" }}>
          <div style={{ fontSize: 30, fontWeight: 800, opacity: 0.8 }}>나쁜 짓 · 새벽 메시지</div>
          <div style={{ fontSize: 96, fontWeight: 900, letterSpacing: -3, lineHeight: 1.1, color: C.gold }}>{night}번</div>
        </div>
        <div style={{ flex: 1, background: niceFlash ? C.gold : C.surface, border: `4px solid ${C.ink}`, borderRadius: 24, padding: "18px 26px", transform: niceFlash ? `rotate(${Math.sin(frame * 2) * 3}deg)` : "none" }}>
          <div style={{ fontSize: 30, fontWeight: 800, color: niceFlash ? C.ink : C.muted }}>착한 짓 · 새벽 상담</div>
          <div style={{ fontSize: 96, fontWeight: 900, letterSpacing: -3, lineHeight: 1.1, color: C.red }}>{nice}번</div>
        </div>
      </div>
      <div style={{ position: "absolute", top: 760, left: SAFE.side + 20, right: SAFE.side + 140, transform: `scale(${0.8 + 0.2 * p})`, transformOrigin: "right bottom", opacity: Math.min(1, p * 2) }}>
        <div style={{ textAlign: "right", fontSize: 32, fontWeight: 800, color: C.muted, marginBottom: 10 }}>{m.time}</div>
        <Bubble key={m.text} text={m.text} mine delay={-20} size={56} />
      </div>
      {done ? <Highlight text="착한 짓도 새벽에 함" top={1110} delay={8 + months.length * STEP} size={76} rotate={-3} /> : null}
      {done ? <SubCaption text={`그래도 새벽 메시지 ${NIGHT}번`} top={1250} delay={8 + months.length * STEP + 10} size={46} color={C.red} /> : null}
    </AbsoluteFill>
  );
};

const TAP = 40; // 착한 짓 1위 → 2위
const SWIPE = 72; // 착한 짓 2위 → 나쁜 짓 1위
const Result: React.FC = () => (
  <Shake at={[SWIPE + 10]} power={10}>
    <div style={{ position: "absolute", top: 250, left: SAFE.side, right: SAFE.side, display: "flex", alignItems: "center", justifyContent: "center", gap: 18 }}>
      <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 90, letterSpacing: -2 }}>카드로 나옴</span>
      <ExampleTag text="예시 화면" />
    </div>
    <div style={{ position: "absolute", top: 380, width: W, display: "flex", justifyContent: "center", transform: "scale(0.98)", transformOrigin: "center top" }}>
      <Phone delay={0} swipes={[TAP, SWIPE]} pages={CARDS.map((c, i) => <JudgmentPage key={i} card={c} />)} />
    </div>
  </Shake>
);

const Verdict: React.FC = () => (
  <Shake at={[30]} power={18}>
    <div style={{ position: "absolute", top: 260, width: W, display: "flex", justifyContent: "center" }}>
      <VerdictCard p={GYUL} delay={2} width={620} stampDelay={30} label={`귤 · ${GYUL.type}`} />
    </div>
    <SubCaption text={`산타: "${typeLine(GYUL)}"`} top={1150} delay={50} size={44} color={C.red} />
  </Shake>
);

export const ThanksCounter: React.FC<ReelProps> = ({ guides, teaser }) => {
  const t = linearTiming({ durationInFrames: T });
  return (
    <Paper guides={guides} teaser={teaser}>
      <TransitionSeries>
        <TransitionSeries.Sequence durationInFrames={D[0]}>
          <Hook />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-bottom" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[1]}>
          <Scan />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-top" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[2]}>
          <Result />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[3]}>
          <Verdict />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[4]}>
          <EndCard headline={["내 새벽 메시지", "산타가 다 셈"]} teaser={teaser} />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      {Array.from({ length: 8 }).map((_, i) => (
        <Sfx key={`b${i}`} at={i * 2} name="blip" volume={0.4} />
      ))}
      <Sfx at={16} name="thud" volume={0.9} />
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      {months.map((m, i) => (
        <Sfx key={`m${i}`} at={starts[1] + 8 + i * STEP} name={m.nice ? "ding" : "tick"} volume={0.55} />
      ))}
      <Sfx at={starts[1] + 8 + months.length * STEP} name="thud" volume={0.7} />
      <Sfx at={starts[2] + TAP} name="flip" volume={0.6} />
      <Sfx at={starts[2] + SWIPE} name="flip" volume={0.8} />
      <Sfx at={starts[3] + 30} name="thud" volume={0.95} />
      <Sfx at={starts[3] + 34} name="fail" volume={0.45} />
      <Sfx at={starts[4] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
