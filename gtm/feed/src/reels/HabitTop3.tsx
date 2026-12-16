import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, Bubble, Chip, clamp, EndCard, ExampleTag, fade, Highlight, HookBg, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, SubCaption, T, timeline, usePop } from "../components";
import { VerdictCard } from "../JudgmentUI";

// R5. 카운트다운 리스티클: "산타가 센 내 단톡 습관 TOP3"
// 화자는 R1의 72.40점(착한 아이, 칼답 요정, 참가자 400명 중 97등)과 같은 사람이다. R1의 착한 짓 1위 칩도 "'ㅇㅇ' 61번".
// 칩 글자는 scripts/chips.mjs(서버 MetricSpec.chipFormat과 같은 규칙)가 낸 값 그대로다. 바꾸면 `node scripts/chips.mjs`로 검사한다.
// 심판 덱은 방 밖과 견주지 않아서(상위 N%·남들의 N배 없음) 칩 아래 비교 문구를 두지 않는다.
const D = [60, 105, 105, 115, 135, 110];
const { starts, total } = timeline(D);
export const HABIT_TOP3_FRAMES = total;
const HIT = 22; // 각 순위 장면에서 칩이 쾅 박히는 프레임

// 훅 아래쪽 소품: 바를 정(正) 자로 세는 메모지
const Tally: React.FC = () => {
  const frame = useCurrentFrame();
  const strokes = Math.min(15, Math.max(1, Math.floor(frame / 3) + 1));
  const marks: React.ReactNode[] = [];
  for (let i = 0; i < strokes; i++) {
    const g = Math.floor(i / 5);
    const k = i % 5;
    const ox = 60 + g * 170;
    // 正: 윗가로, 가운데 세로, 가운데 가로, 왼 세로, 아랫가로
    const seg = [
      [ox, 40, ox + 120, 40],
      [ox + 60, 40, ox + 60, 170],
      [ox + 60, 100, ox + 110, 100],
      [ox + 15, 95, ox + 15, 170],
      [ox, 170, ox + 120, 170],
    ][k];
    marks.push(<line key={i} x1={seg[0]} y1={seg[1]} x2={seg[2]} y2={seg[3]} stroke={C.red} strokeWidth={14} strokeLinecap="round" />);
  }
  return (
    <div style={{ position: "relative", width: 620, height: 330, background: "#fff", border: `6px solid ${C.ink}`, borderRadius: 24, boxShadow: `12px 14px 0 ${C.ink}`, transform: "rotate(-4deg)" }}>
      <div style={{ position: "absolute", top: 22, left: 34, fontSize: 34, fontWeight: 900, letterSpacing: -1 }}>산타 메모 · 올해 단톡방</div>
      <svg width="620" height="230" viewBox="0 0 620 230" style={{ position: "absolute", top: 80, left: 0 }}>
        {marks}
      </svg>
    </div>
  );
};

const Hook: React.FC = () => {
  const frame = useCurrentFrame();
  const memo = usePop(2, 11);
  return (
    <HookBg color={C.gold}>
      <Shake at={[12]} power={20}>
        <PunchIn>
          <Slam lines={[["산타가", "센"], ["내", "단톡", "습관"], ["TOP3"]]} red={[2]} top={320} size={140} delay={-14} gap={5} />
          <div style={{ position: "absolute", top: 900, width: W, display: "flex", justifyContent: "center", transform: `translateY(${(1 - memo) * 700}px)`, opacity: fade(frame, 0, 2) }}>
            <Tally />
          </div>
        </PunchIn>
      </Shake>
    </HookBg>
  );
};

// 순위 장면 틀: 큰 순위 숫자 + 예시 표시 + 칩 + 소품 + 한 줄 펀치
const RankFrame: React.FC<{ n: number; chip: string; punch: string; children: React.ReactNode }> = ({ n, chip, punch, children }) => {
  const frame = useCurrentFrame();
  const num = interpolate(frame, [0, 8, 12], [2.2, 0.9, 1], clamp);
  return (
    <Shake at={[HIT]} power={16}>
      <div style={{ position: "absolute", top: 260, left: SAFE.side, display: "flex", alignItems: "baseline", gap: 18 }}>
        <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 200, lineHeight: 1, color: C.red, letterSpacing: -6, transform: `scale(${num})`, transformOrigin: "left bottom", display: "inline-block" }}>{n}위</span>
        <span style={{ fontSize: 40, fontWeight: 900, color: C.muted }}>/ 산타가 센 습관</span>
      </div>
      <ExampleTag style={{ position: "absolute", top: 300, right: SAFE.side }} />
      <div style={{ position: "absolute", top: 500, left: SAFE.side, right: SAFE.side }}>
        <Chip text={chip} delay={HIT - 4} />
      </div>
      {children}
      <Highlight text={punch} top={1250} delay={HIT + 26} size={66} />
    </Shake>
  );
};

const Third: React.FC = () => (
  <RankFrame n={3} chip="새벽 출몰률 18%" punch="새벽 2시 야식 총책임자">
    <div style={{ position: "absolute", top: 760, left: SAFE.side + 20, right: SAFE.side + 80 }}>
      <Bubble text="지금 치킨 시킬 사람" mine delay={HIT + 6} size={50} />
      <Bubble text="아무도 안 자는 거 다 앎" mine delay={HIT + 14} size={50} />
    </div>
    <SubCaption text="새벽 2:13" top={1100} delay={HIT + 10} size={36} color={C.muted} weight={700} />
  </RankFrame>
);

const Second: React.FC = () => {
  const frame = useCurrentFrame();
  const count = Math.round(interpolate(frame, [HIT - 2, HIT + 30], [0, 61], clamp));
  return (
    <RankFrame n={2} chip="'ㅇㅇ' 61번" punch="성의는 ㅇ 두 개 분량">
      <div style={{ position: "absolute", top: 740, left: SAFE.side + 20, right: SAFE.side + 380 }}>
        {[0, 1, 2, 3].map((i) => (
          <Bubble key={i} text="ㅇㅇ" mine delay={HIT + i * 6} size={50} />
        ))}
      </div>
      <div style={{ position: "absolute", top: 820, right: SAFE.side + 40, textAlign: "right", opacity: fade(frame, HIT, HIT + 4) }}>
        <div style={{ fontSize: 190, fontWeight: 900, letterSpacing: -8, lineHeight: 1, color: C.ink }}>{count}</div>
        <div style={{ fontSize: 40, fontWeight: 900, color: C.muted }}>번째 ㅇㅇ</div>
      </div>
    </RankFrame>
  );
};

// 1위: ㅋ가 화면을 채운다
const rainK = Array.from({ length: 50 }).map((_, i) => ({ x: 80 + (i % 7) * 104 + (((i * 37) % 41) - 20) + (Math.floor(i / 7) % 2) * 50, y: 640 + Math.floor(i / 7) * 52 + (((i * 53) % 31) - 15), r: ((i * 37) % 50) - 25, s: 110 + ((i * 29) % 110), at: HIT + 2 + ((i * 7) % 30) }));
const First: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <RankFrame n={1} chip="ㅋ 밀도 한 번에 2.1개" punch="말풍선 하나에 ㅋ 두 개꼴">
      {rainK.map((k, i) => {
        const t = frame - k.at;
        if (t < 0) return null;
        const s = interpolate(t, [0, 4, 7], [1.8, 0.9, 1], clamp);
        return (
          <span key={i} style={{ position: "absolute", left: k.x, top: k.y, fontFamily: FONT_HEAD, fontWeight: 700, fontSize: k.s, color: i % 4 === 0 ? C.red : C.ink, transform: `rotate(${k.r}deg) scale(${s})`, opacity: 0.9 }}>
            ㅋ
          </span>
        );
      })}
    </RankFrame>
  );
};

const Result: React.FC = () => (
  <Shake at={[34]} power={18}>
    <BigCaption lines={["그래서 판정은"]} top={280} size={104} />
    <div style={{ position: "absolute", top: 430, width: W, display: "flex", justifyContent: "center" }}>
      <VerdictCard kind="good" score="72.40" rank="참가자 400명 중 97등" order="97번째로 받아요" delivery="12월 25일 새벽 2:24" width={680} delay={6} stampDelay={34} />
    </div>
    <Highlight text="ㅋ가 하드캐리한 걸로 함" top={1130} delay={56} size={66} rotate={2} />
  </Shake>
);

export const HabitTop3: React.FC<ReelProps> = ({ guides, teaser }) => {
  const t = linearTiming({ durationInFrames: T });
  return (
    <Paper guides={guides} teaser={teaser}>
      <TransitionSeries>
        <TransitionSeries.Sequence durationInFrames={D[0]}>
          <Hook />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[1]}>
          <Third />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[2]}>
          <Second />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[3]}>
          <First />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-top" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[4]}>
          <Result />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[5]}>
          <EndCard headline={["내 1위는 뭘까", "ㅋ? ㅇㅇ? 새벽?"]} size={112} teaser={teaser} />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      <Sfx at={0} name="thud" volume={0.6} />
      {[0, 5, 10, 15, 20, 25].map((f) => (
        <Sfx key={`p${f}`} at={f} name="pop" volume={0.35} />
      ))}
      <Sfx at={12} name="thud" volume={0.9} />
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      {[1, 2, 3].map((k) => (
        <React.Fragment key={`r${k}`}>
          <Sfx at={starts[k] + HIT - 38} name="roll" volume={0.5} />
          <Sfx at={starts[k] + HIT} name="thud" volume={0.9} />
        </React.Fragment>
      ))}
      <Sfx at={starts[1] + HIT + 6} name="pop" volume={0.45} />
      <Sfx at={starts[1] + HIT + 14} name="pop" volume={0.45} />
      {[0, 1, 2, 3].map((i) => (
        <Sfx key={`o${i}`} at={starts[2] + HIT + i * 6} name="pop" volume={0.4} />
      ))}
      {Array.from({ length: 8 }).map((_, i) => (
        <Sfx key={`b${i}`} at={starts[2] + HIT + i * 4} name="blip" volume={0.35} />
      ))}
      {Array.from({ length: 10 }).map((_, i) => (
        <Sfx key={`k${i}`} at={starts[3] + HIT + 2 + i * 3} name="pop" volume={0.3} />
      ))}
      <Sfx at={starts[4] + 34} name="thud" volume={0.95} />
      <Sfx at={starts[4] + 36} name="ding" volume={0.45} />
      <Sfx at={starts[5] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
