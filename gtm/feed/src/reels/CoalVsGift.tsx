import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, clamp, Coal, EndCard, fade, Highlight, HookBg, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, SubCaption, T, timeline } from "../components";
import { Judge, JudgeCard, VerdictCard } from "../JudgmentUI";

// R2. 판정 리빌(플레이북 #2): "석탄 당첨됨. 사유: 고마워 0번"
// 등장인물: 도토리 82.10(착한 아이), 나 41.30(나쁜 아이). 한 순위 계산(참가자 400명) 안의 숫자다.
// 카드는 지금 제품의 심판 덱 생김새(덱 위 선물 판정, 나쁜 짓 1위, 점수 계산서)이고 데이터는 예시다.
const D = [60, 80, 120, 140, 140, 110];
const { starts, total } = timeline(D);
export const COAL_FRAMES = total;

const Hook: React.FC = () => {
  const frame = useCurrentFrame();
  // 석탄은 옆에서 굴러 들어온다(위에서 떨어지면 훅 자막을 가린다).
  const x = interpolate(frame, [4, 16], [900, 0], { ...clamp, easing: (t) => t * t });
  const spin = interpolate(frame, [4, 16], [220, 0], clamp);
  return (
    <HookBg color={C.ink}>
      <Shake at={[16]} power={24}>
        <PunchIn>
          <Slam lines={[["석탄", "당첨됨"]]} red={[0]} top={320} size={170} delay={-10} gap={6} ink="#fff" />
          <BigCaption lines={["사유: 고마워 0번"]} top={540} size={112} delay={-6} ink="#fff" />
          <div style={{ position: "absolute", top: 820, width: W, display: "flex", justifyContent: "center", transform: `translateX(${x}px) rotate(${frame < 16 ? spin : Math.sin(frame) * 2}deg)` }}>
            <Coal size={500} stroke="#fff" />
          </div>
        </PunchIn>
      </Shake>
    </HookBg>
  );
};

const GiftScene: React.FC = () => (
  <Shake at={[18]} power={12}>
    <BigCaption lines={["도토리 82.10점"]} top={290} size={112} />
    <div style={{ position: "absolute", top: 460, width: W, display: "flex", justifyContent: "center" }}>
      <VerdictCard kind="good" nickname="도토리" score="82.10" rank="참가자 400명 중 12등" order="12번째로 받아요" delivery="12월 25일 새벽 1:07" delay={2} stampDelay={18} width={680} />
    </div>
    <Highlight text="분명 불법적인 일을 하고 있을 것" top={1265} delay={30} size={60} />
  </Shake>
);

const CoalScene: React.FC = () => {
  const frame = useCurrentFrame();
  const fall = interpolate(frame, [0, 22], [-1200, 0], { ...clamp, easing: (t) => t * t });
  const wob = frame < 22 ? Math.sin(frame / 2) * 10 : 0;
  return (
    <Shake at={[22, 34]} power={20}>
      <BigCaption lines={["떨어지는 중…"]} red={[0]} top={290} size={120} />
      <div style={{ position: "absolute", top: 460, width: W, display: "flex", justifyContent: "center", transform: `translateY(${fall}px) rotate(${wob}deg)` }}>
        <VerdictCard kind="bad" nickname="나" score="41.30" rank="참가자 400명 중 352등" delay={-30} stampDelay={34} width={680} />
      </div>
      <Highlight text="어차피 오늘 울려고 했음" top={1210} delay={56} size={66} rotate={2} />
      <div style={{ position: "absolute", top: 1170, left: SAFE.side - 10, opacity: fade(frame, 56, 62) }}>
        <Coal size={120} />
      </div>
    </Shake>
  );
};

const naughty: Judge = { kind: "NAUGHTY_TOP", ordinal: 1, label: "감사품절상", chip: "'고마워' 0번", quote: "그건 ○○이 알아서 해", sentAt: "3월 14일 23:41", line: "고맙단 말을 1년 내내 아낌. 산타도 인사 못 받음." };
const Evidence: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <AbsoluteFill>
      <BigCaption lines={["산타가 뽑은 증거"]} top={280} size={104} />
      <div style={{ position: "absolute", top: 420, left: SAFE.side + 10 }}>
        <JudgeCard card={naughty} width={520} base={4} />
      </div>
      <div style={{ position: "absolute", top: 800, left: SAFE.side + 560, width: 260, fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 58, lineHeight: 1.1, color: C.red, opacity: fade(frame, 36, 42), transform: "rotate(-4deg)" }}>← 이 부분<br />진짜 감동</div>
      <SubCaption text="이름은 ○○로 가려짐" top={1365} delay={60} size={38} color="#555" weight={700} />
    </AbsoluteFill>
  );
};

// 점수 계산서(SCORE_BREAKDOWN): 표시한 항목 점수로 다시 계산하면 총점과 같다. 11.40 + 11.25 + 10.50 + 8.15 = 41.30.
const breakdown: Judge = {
  kind: "SCORE_BREAKDOWN",
  total: "41.30",
  cutDistance: "-23.70",
  items: [
    { name: "공감", score: "38.00", weight: 30, contribution: "11.40" },
    { name: "응원", score: "45.00", weight: 25, contribution: "11.25" },
    { name: "존중", score: "42.00", weight: 25, contribution: "10.50" },
    { name: "협력", score: "40.75", weight: 20, contribution: "8.15" },
  ],
  formula: "(공감 38.00×30 + 응원 45.00×25 + 존중 42.00×25 + 협력 40.75×20) ÷ 100 = 41.30",
};
export const TABLE_STEP = 12;
const LAND = 8 + 5 * TABLE_STEP;
const Cutline: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <Shake at={[LAND]} power={20}>
      <BigCaption lines={["점수 계산서까지 옴"]} top={280} size={100} />
      <div style={{ position: "absolute", top: 410, width: W, display: "flex", justifyContent: "center" }}>
        <JudgeCard card={breakdown} width={520} base={4} />
      </div>
      {frame >= LAND ? <Highlight text="석탄 배송 확정" top={1350} delay={LAND} size={64} /> : null}
    </Shake>
  );
};

export const CoalVsGift: React.FC<ReelProps> = ({ guides, teaser }) => {
  const t = linearTiming({ durationInFrames: T });
  const land = LAND;
  return (
    <Paper guides={guides} teaser={teaser}>
      <TransitionSeries>
        <TransitionSeries.Sequence durationInFrames={D[0]}>
          <Hook />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[1]}>
          <GiftScene />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-top" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[2]}>
          <CoalScene />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[3]}>
          <Evidence />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-bottom" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[4]}>
          <Cutline />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[5]}>
          <EndCard headline={["선물이냐 석탄이냐", "너는 어느 쪽?"]} teaser={teaser} />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      <Sfx at={0} name="pop" volume={0.5} />
      <Sfx at={4} name="whoosh" volume={0.6} />
      <Sfx at={16} name="thud" />
      <Sfx at={10} name="pop" volume={0.4} />
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      <Sfx at={starts[1] + 18} name="thud" volume={0.8} />
      <Sfx at={starts[1] + 20} name="ding" volume={0.45} />
      <Sfx at={starts[2] + 22} name="thud" volume={0.9} />
      <Sfx at={starts[2] + 34} name="thud" volume={0.9} />
      <Sfx at={starts[2] + 38} name="fail" volume={0.55} />
      <Sfx at={starts[3] + 4} name="pop" volume={0.45} />
      <Sfx at={starts[3] + 16} name="pop" volume={0.6} />
      <Sfx at={starts[3] + 28} name="pop" volume={0.6} />
      {Array.from({ length: 6 }).map((_, i) => (
        <Sfx key={`k${i}`} at={starts[4] + 8 + i * TABLE_STEP} name="tick" volume={0.6} />
      ))}
      <Sfx at={starts[4] + land} name="thud" />
      <Sfx at={starts[4] + land + 2} name="fail" volume={0.5} />
      <Sfx at={starts[5] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
