import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, Bubble, Chip, clamp, EndCard, ExampleTag, fade, Highlight, HookBg, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, SubCaption, T, timeline, usePop } from "../components";
import { VerdictCard } from "../JudgmentUI";

// R7. POV: 산타가 내 '고마워'를 셌음. 카운터는 끝까지 0번.
// 화자는 귤 47.80점(나쁜 아이, 참가자 400명 중 330등, R3와 같은 숫자). R2(나, 말풍선 1,204개)와 다른 사람·다른 숫자다.
// 고마움 칩은 서버 형식('고마워' 0번, 비교 문구 "말풍선 N개 중 0번"). 서버는 고마, 고맙, 감사, 땡큐, ㄱㅅ를 센다. '고구마'는 세지 않는다.
const D = [60, 175, 130, 105, 110];
const { starts, total } = timeline(D);
export const THANKS_FRAMES = total;
const NAVY = "#1d2a44";
const TOTAL = 2318;

// 슬롯머신처럼 굴러가다 0에 서는 숫자
const Reel: React.FC<{ stopAt: number }> = ({ stopAt }) => {
  const frame = useCurrentFrame();
  // 0~1프레임(커버·첫 화면)에는 숫자 대신 ?를 둔다. 0이 아닌 숫자가 결과처럼 읽히지 않게.
  const v = frame < 2 ? "?" : frame < stopAt ? (frame * 7 + 3) % 10 : 0;
  const s = frame < stopAt ? 1 : interpolate(frame - stopAt, [0, 4, 8], [1.35, 0.95, 1], clamp);
  return <span style={{ display: "inline-block", transform: `scale(${s})` }}>{v}</span>;
};

const Hook: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <HookBg color={NAVY}>
      <Shake at={[16]} power={20}>
        <PunchIn>
          <div style={{ position: "absolute", top: 270, width: W, textAlign: "center" }}>
            <span style={{ display: "inline-block", background: C.gold, color: C.ink, borderRadius: 14, padding: "6px 24px", fontSize: 46, fontWeight: 900, letterSpacing: -1 }}>POV</span>
          </div>
          <Slam lines={[["산타가", "내"], ["'고마워'를"], ["세는", "중"]]} red={[1]} top={370} size={140} delay={-14} gap={5} ink="#fff" accent={C.gold} />
          <div style={{ position: "absolute", top: 880, width: W, textAlign: "center", color: "#fff" }}>
            <div style={{ fontSize: 44, fontWeight: 800, color: "#b9c3d8", opacity: fade(frame, 0, 2) }}>'고마워' 보낸 횟수</div>
            <div style={{ fontSize: 330, fontWeight: 900, letterSpacing: -12, lineHeight: 1, color: frame < 16 ? "#fff" : C.gold }}>
              <Reel stopAt={16} />
              <span style={{ fontSize: 110, letterSpacing: -2, marginLeft: 10 }}>번</span>
            </div>
          </div>
        </PunchIn>
      </Shake>
    </HookBg>
  );
};

// 한 달에 하나씩 지나가는 내 말풍선. 연말(달 칸이 11→12월로 넘어갈 때)에 '고…'가 나와서 숫자가 1로 흔들렸다가 '고구마'로 끝난다.
const months = [
  "ㅇㅋ",
  "ㄱㄱ",
  "받았음",
  "그거 내가 함",
  "ㅇㅇ 나중에",
  "치킨 시킴",
  "입금함",
  "ㅇㅋ 확인",
  "ㄴㄴ 내가 할게",
  "알아서 해",
];
const MONTH_STEP = 9;
const NEAR = 10 + 10 * MONTH_STEP; // 연말: 고…
const FULL = NEAR + 22; // 고구마 완성
const Scan: React.FC = () => {
  const frame = useCurrentFrame();
  const m = Math.min(12, Math.max(1, Math.floor((frame - 10) / MONTH_STEP) + 1));
  const done = frame >= FULL + 14;
  const scanned = Math.round(interpolate(frame, [10, FULL + 10], [0, TOTAL], clamp));
  const maybe = frame >= NEAR + 4 && frame < FULL;
  const shown = months.slice(Math.max(0, Math.min(months.length, m) - 3), Math.min(months.length, m));
  const nearP = usePop(NEAR, 12);
  const typed = frame < NEAR + 12 ? "고…" : frame < FULL ? "고구…" : "고구마 시킬 사람";
  return (
    <AbsoluteFill>
      <div style={{ position: "absolute", top: 270, left: SAFE.side, right: SAFE.side, display: "flex", justifyContent: "space-between", alignItems: "center" }}>
        <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 86, letterSpacing: -2 }}>1월부터 한 줄씩</span>
        <ExampleTag />
      </div>
      <div style={{ position: "absolute", top: 400, left: SAFE.side, right: SAFE.side, display: "flex", gap: 20 }}>
        <div style={{ flex: 1, background: C.surface, border: `4px solid ${C.ink}`, borderRadius: 24, padding: "18px 26px" }}>
          <div style={{ fontSize: 30, fontWeight: 800, color: C.muted }}>지금 보는 달</div>
          <div style={{ fontSize: 96, fontWeight: 900, letterSpacing: -3, lineHeight: 1.1 }}>{m}월</div>
          <div style={{ fontSize: 30, fontWeight: 800, color: C.muted }}>말풍선 {scanned.toLocaleString("en-US")}개</div>
        </div>
        <div style={{ flex: 1, background: maybe ? C.gold : C.ink, color: maybe ? C.ink : "#fff", border: `4px solid ${C.ink}`, borderRadius: 24, padding: "18px 26px", transform: maybe ? `rotate(${Math.sin(frame * 2) * 3}deg)` : "none" }}>
          <div style={{ fontSize: 30, fontWeight: 800, opacity: 0.8 }}>'고마워'</div>
          <div style={{ fontSize: 96, fontWeight: 900, letterSpacing: -3, lineHeight: 1.1, color: maybe ? C.ink : C.gold }}>{maybe ? "1?" : "0"}번</div>
          <div style={{ fontSize: 30, fontWeight: 800, opacity: 0.8 }}>{maybe ? "잠깐만" : "아직 0"}</div>
        </div>
      </div>
      <div style={{ position: "absolute", top: 720, left: SAFE.side + 20, right: SAFE.side + 140, height: 380, display: "flex", flexDirection: "column", justifyContent: "flex-end" }}>
        {frame < NEAR ? shown.map((txt) => <Bubble key={txt} text={txt} mine delay={-20} size={48} />) : null}
        {frame >= NEAR ? (
          <div style={{ transform: `scale(${0.7 + 0.3 * nearP})`, transformOrigin: "right bottom" }}>
            <Bubble text={typed} mine delay={-20} size={58} />
          </div>
        ) : null}
      </div>
      {frame >= FULL ? <Highlight text="고구마였음" top={1150} delay={FULL} size={76} rotate={-3} /> : null}
      {done ? <SubCaption text="결국 12월까지 0번" top={1290} delay={FULL + 14} size={46} color={C.red} /> : null}
    </AbsoluteFill>
  );
};

const Result: React.FC = () => (
  <Shake at={[30]} power={18}>
    <div style={{ position: "absolute", top: 270, left: SAFE.side, right: SAFE.side }}>
      <Chip text="'고마워' 0번" note="말풍선 2,318개 중 0번" delay={0} />
    </div>
    <div style={{ position: "absolute", top: 470, width: W, display: "flex", justifyContent: "center" }}>
      <VerdictCard kind="bad" nickname="귤" score="47.80" rank="참가자 400명 중 330등" delay={4} stampDelay={30} width={680} />
    </div>
    <Highlight text="고맙단 말 0번 → 석탄 확정" top={1230} delay={52} size={64} rotate={2} />
  </Shake>
);

const Punch: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <Shake at={[30]} power={16}>
      <BigCaption lines={["지금 단톡방에", "'고마워' 치면"]} top={360} size={116} />
      {frame >= 26 ? <Slam lines={[["1번은", "됨"]]} red={[0]} top={700} size={190} delay={26} gap={5} /> : null}
      <SubCaption text={"심사는 올해 1월 1일부터 올린 날까지\n12/25 0시 마감"} top={1040} delay={44} size={42} color="#555" weight={800} />
    </Shake>
  );
};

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
          <Punch />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[4]}>
          <EndCard headline={["내 말버릇", "산타가 다 셈"]} teaser={teaser} />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      {Array.from({ length: 8 }).map((_, i) => (
        <Sfx key={`b${i}`} at={i * 2} name="blip" volume={0.4} />
      ))}
      <Sfx at={16} name="thud" volume={0.9} />
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      {Array.from({ length: 10 }).map((_, i) => (
        <Sfx key={`m${i}`} at={starts[1] + 10 + i * MONTH_STEP} name="tick" volume={0.55} />
      ))}
      <Sfx at={starts[1] + NEAR} name="pop" volume={0.6} />
      <Sfx at={starts[1] + FULL - 38} name="roll" volume={0.45} />
      <Sfx at={starts[1] + FULL} name="fail" volume={0.6} />
      <Sfx at={starts[2]} name="pop" volume={0.5} />
      <Sfx at={starts[2] + 30} name="thud" volume={0.95} />
      <Sfx at={starts[2] + 34} name="fail" volume={0.45} />
      <Sfx at={starts[3] + 30} name="thud" volume={0.9} />
      <Sfx at={starts[3] + 32} name="ding" volume={0.45} />
      <Sfx at={starts[4] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
