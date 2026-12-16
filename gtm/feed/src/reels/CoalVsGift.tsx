import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, SAFE, W } from "../brand";
import { BigCaption, clamp, Coal, EndCard, fade, Highlight, HookBg, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, SubCaption, T, timeline, usePop } from "../components";
import { ConclusionPoster, JudgmentPage, Phone, VerdictCard } from "../ProductScreen";
import { PEOPLE } from "../data";

// R2. 판정 리빌(플레이북 #2): "나쁜 아이 판정 받음. 사유: 질문 17개 읽씹"
// 등장인물(src/data.ts): 도토리 82.10 착한 아이, 나 41.30 나쁜 아이. 참가자 1,284명인 순위 계산 하나 안의 숫자다.
// 장면: 결론 카드 공유 이미지(ConclusionPoster) 선물판 vs 석탄판 → 나쁜 짓 카드(NAUGHTY_TOP) → 내 결과 화면 판정 패널(GiftVerdict).
const DOTORI = PEOPLE.dotori;
const ME = PEOPLE.coalMe;
const D = [60, 90, 120, 140, 130, 110];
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
          <Slam lines={[["나쁜", "아이"], ["판정", "받음"]]} red={[0]} top={300} size={160} delay={-10} gap={6} ink="#fff" />
          <BigCaption lines={["사유: 질문 17개 읽씹"]} top={680} size={96} delay={-6} ink="#fff" />
          <div style={{ position: "absolute", top: 880, width: W, display: "flex", justifyContent: "center", transform: `translateX(${x}px) rotate(${frame < 16 ? spin : Math.sin(frame) * 2}deg)` }}>
            <Coal size={460} stroke="#fff" />
          </div>
        </PunchIn>
      </Shake>
    </HookBg>
  );
};

const PosterIn: React.FC<{ coal?: boolean; delay: number }> = ({ coal, delay }) => {
  const p = usePop(delay, 14);
  return (
    <div style={{ position: "absolute", top: 410, width: W, display: "flex", justifyContent: "center" }}>
      <div style={{ transform: `translateY(${(1 - p) * (coal ? -1200 : 300)}px) rotate(${coal ? 3 : -3}deg)`, opacity: Math.min(1, p * 1.6), boxShadow: "0 30px 60px rgba(0,0,0,.25)" }}>
        <ConclusionPoster p={coal ? ME : DOTORI} width={480} />
      </div>
    </div>
  );
};

const GiftScene: React.FC = () => (
  <Shake at={[16]} power={12}>
    <BigCaption lines={[`도토리 ${DOTORI.score}점`]} top={270} size={104} />
    <PosterIn delay={2} />
    <Highlight text="분명 불법적인 일을 하고 있을 것" top={1290} delay={30} size={56} />
  </Shake>
);

const CoalScene: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <Shake at={[16, 30]} power={20}>
      <BigCaption lines={["내 거 떨어지는 중…"]} red={[0]} top={270} size={104} />
      <PosterIn coal delay={0} />
      <Highlight text="어차피 오늘 울려고 했음" top={1290} delay={52} size={62} rotate={2} />
      <div style={{ position: "absolute", top: 1250, left: SAFE.side - 30, opacity: fade(frame, 52, 58) }}>
        <Coal size={110} />
      </div>
    </Shake>
  );
};

const Evidence: React.FC = () => (
  <AbsoluteFill>
    <BigCaption lines={["산타가 뽑은 증거"]} top={260} size={104} />
    <div style={{ position: "absolute", top: 400, width: W, display: "flex", justifyContent: "center", transform: "scale(0.9)", transformOrigin: "center top" }}>
      <Phone
        delay={0}
        tilt={2}
        pages={[
          <JudgmentPage
            key="n"
            card={{ kind: "NAUGHTY_TOP", ordinal: 1, label: "질문 증발상", chip: "읽고 답 안 한 질문 17번", quote: "그건 ○○이 알아서 해", sentAt: "6월 9일 23:41", line: "질문은 읽었다. 답장은 산타도 못 받았다." }}
          />,
        ]}
      />
    </div>
    <SubCaption text="카드엔 내 말만, 이름은 ○○로 가려짐" top={1310} delay={40} size={36} color="#555" weight={700} />
  </AbsoluteFill>
);

const MyScreen: React.FC = () => (
  <Shake at={[30]} power={18}>
    <BigCaption lines={["내 결과 화면"]} top={260} size={104} />
    <div style={{ position: "absolute", top: 400, width: W, display: "flex", justifyContent: "center" }}>
      <VerdictCard p={ME} delay={2} width={620} stampDelay={30} label="나 · 41.30점" />
    </div>
    <Highlight text="선물 순서: 해당 없음" top={1250} delay={50} size={64} />
  </Shake>
);

export const CoalVsGift: React.FC<ReelProps> = ({ guides, teaser }) => {
  const t = linearTiming({ durationInFrames: T });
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
          <MyScreen />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[5]}>
          <EndCard headline={["너는 착한 아이?", "나쁜 아이?"]} size={116} teaser={teaser} />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      <Sfx at={0} name="pop" volume={0.5} />
      <Sfx at={4} name="whoosh" volume={0.6} />
      <Sfx at={16} name="thud" />
      <Sfx at={10} name="pop" volume={0.4} />
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      <Sfx at={starts[1] + 16} name="thud" volume={0.8} />
      <Sfx at={starts[1] + 18} name="ding" volume={0.45} />
      <Sfx at={starts[2] + 16} name="thud" volume={0.9} />
      <Sfx at={starts[2] + 30} name="thud" volume={0.9} />
      <Sfx at={starts[2] + 34} name="fail" volume={0.55} />
      <Sfx at={starts[3] + 4} name="pop" volume={0.5} />
      <Sfx at={starts[4] + 4} name="pop" volume={0.5} />
      <Sfx at={starts[4] + 30} name="thud" />
      <Sfx at={starts[4] + 32} name="fail" volume={0.5} />
      <Sfx at={starts[5] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
