import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, Bubble, Chip, clamp, Coal, EndCard, ExampleTag, fade, Highlight, HookBg, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, SubCaption, T, timeline, VerdictCard } from "../components";

// R2. 판정 리빌(플레이북 #2): "석탄 당첨됨. 사유: 고마워 0번"
// 등장인물: 도토리 82.10(썰매 탑승 완료), 나 41.30(석탄 당첨). 한 순위 계산(참가자 약 400명) 안의 숫자다.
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
      <VerdictCard kind="good" nickname="도토리" score="82.10" grade="썰매 탑승 완료" stamp="선물 실었다" rank="전국 12등 · 상위 3%" delivery="12월 25일 새벽 1:07" delay={2} stampDelay={18} />
    </div>
    <Highlight text="분명 불법적인 일을 하고 있을 것" top={1210} delay={30} size={60} />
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
        <VerdictCard kind="bad" nickname="나" score="41.30" grade="석탄 당첨" stamp="반품 불가" rank="전국 352등 · 상위 88%" delay={-30} stampDelay={34} />
      </div>
      <Highlight text="어차피 오늘 울려고 했음" top={1210} delay={56} size={66} rotate={2} />
      <div style={{ position: "absolute", top: 1170, left: SAFE.side - 10, opacity: fade(frame, 56, 62) }}>
        <Coal size={120} />
      </div>
    </Shake>
  );
};

const Evidence: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <AbsoluteFill>
      <BigCaption lines={["산타가 뽑은 증거"]} top={290} size={112} />
      <div style={{ position: "absolute", top: 450, left: SAFE.side, right: SAFE.side + 30, background: "#fff", border: `4px solid ${C.ink}`, borderRadius: 28, padding: "28px 38px 32px", boxShadow: `10px 12px 0 ${C.coal}` }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", fontSize: 28, fontWeight: 800 }}>
          <span style={{ color: C.red }}>점수 깎인 말 1</span>
          <ExampleTag />
        </div>
        <div style={{ marginTop: 22, marginRight: 40 }}>
          <Bubble text="그건 ○○이 알아서 해" mine delay={4} size={48} />
        </div>
        <div style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 60, color: C.red, opacity: fade(frame, 22, 28), marginTop: -4, marginLeft: 20, letterSpacing: -1 }}>↑ 이 부분 진짜 감동</div>
        <div style={{ marginTop: 22, display: "flex", flexDirection: "column", gap: 18 }}>
          <Chip text="'고마워' 0번" note="말풍선 1,204개 중 0번" delay={40} />
          <Chip text="물음표 살포율 34%" note="남들의 2.4배" delay={62} />
        </div>
        <div style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 64, marginTop: 18, opacity: fade(frame, 80, 86) }}>감사품절상</div>
        <div style={{ fontSize: 34, fontWeight: 700, color: "#3c3c37", marginTop: 4, opacity: fade(frame, 84, 90), lineHeight: 1.4 }}>고맙단 말을 1년 내내 아낌. 산타도 인사 못 받음.</div>
      </div>
      <SubCaption text="카드엔 내 말만, 이름은 ○○로 가려짐" top={1325} delay={96} size={38} color="#555" weight={700} />
    </AbsoluteFill>
  );
};

const tiers = [
  { name: "굴뚝 프리패스", range: "90+" },
  { name: "썰매 탑승 완료", range: "75~89" },
  { name: "굴뚝에 걸쳐서 통과", range: "65~74" },
  { name: "굴뚝 앞 유턴", range: "55~64" },
  { name: "명단에 없음", range: "50~54" },
  { name: "석탄 당첨", range: "≤49" },
];
export const TABLE_STEP = 12;
const Cutline: React.FC = () => {
  const frame = useCurrentFrame();
  const idx = Math.min(5, Math.max(0, Math.floor((frame - 8) / TABLE_STEP)));
  const landed = frame >= 8 + 5 * TABLE_STEP;
  return (
    <Shake at={[8 + 5 * TABLE_STEP]} power={20}>
      <BigCaption lines={["산타컷 6단계, 나는?"]} top={290} size={104} />
      <div style={{ position: "absolute", top: 450, left: SAFE.side + 20, right: SAFE.side + 60 }}>
        {tiers.map((t, i) => {
          const active = frame >= 8 && idx === i;
          const coal = i === 5;
          return (
            <div key={t.name} style={{ position: "relative", marginTop: i === 3 ? 44 : 0 }}>
              {i === 3 ? <div style={{ position: "absolute", left: 0, right: 0, top: -30, borderTop: `5px dashed ${C.red}`, textAlign: "right", fontSize: 26, fontWeight: 900, color: C.red, paddingTop: 2 }}>선물 컷 65</div> : null}
              <div
                style={{
                  height: 104,
                  marginBottom: 14,
                  borderRadius: 22,
                  border: `4px solid ${active ? (coal ? C.coal : C.red) : C.line}`,
                  background: active ? (coal ? C.coal : C.red) : "#fff",
                  color: active ? "#fff" : C.ink,
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "space-between",
                  padding: "0 34px",
                  fontSize: 46,
                  fontWeight: 900,
                  letterSpacing: -1.5,
                  transform: active ? "scale(1.04)" : "none",
                }}
              >
                <span>{t.name}</span>
                <span style={{ fontSize: 36, fontWeight: 800, opacity: 0.85 }}>{coal && landed ? "● 나 41.30점" : t.range}</span>
              </div>
            </div>
          );
        })}
      </div>
      {landed ? <Highlight text="석탄 특송 출발" top={1225} delay={8 + 5 * TABLE_STEP + 4} size={64} /> : null}
      {landed ? <SubCaption text="전국 352등 · 상위 88%" top={1330} delay={8 + 5 * TABLE_STEP + 14} size={40} /> : null}
    </Shake>
  );
};

export const CoalVsGift: React.FC<ReelProps> = ({ guides, teaser }) => {
  const t = linearTiming({ durationInFrames: T });
  const land = 8 + 5 * TABLE_STEP;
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
          <EndCard headline={["통과냐 석탄이냐", "너는 어느 칸?"]} teaser={teaser} />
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
      <Sfx at={starts[3] + 40} name="pop" volume={0.6} />
      <Sfx at={starts[3] + 62} name="pop" volume={0.6} />
      {Array.from({ length: 6 }).map((_, i) => (
        <Sfx key={`k${i}`} at={starts[4] + 8 + i * TABLE_STEP} name="tick" volume={0.6} />
      ))}
      <Sfx at={starts[4] + land} name="thud" />
      <Sfx at={starts[4] + land + 2} name="fail" volume={0.5} />
      <Sfx at={starts[5] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
