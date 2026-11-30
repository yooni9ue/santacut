import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, Bubble, clamp, EndCard, ExampleTag, fade, Highlight, HookBg, Paper, PunchIn, ReelProps, Santa, Sfx, Shake, Slam, Stamp, SubCaption, T, timeline, usePop } from "../components";
import { ProductScreen } from "../ProductScreen";

// R1. 런칭 릴스(플레이북 #1): "산타가 우리 단톡방 다 읽음"
const D = [60, 130, 110, 110, 90, 110];
const { starts, total } = timeline(D);
export const SANTA_READ_FRAMES = total;

const chat: Array<{ name?: string; text: string; mine?: boolean }> = [
  { name: "감자", text: "연말 모임 언제 함??" },
  { text: "ㅇㅇ", mine: true },
  { name: "민트", text: "작년에도 이 얘기 함" },
  { text: "ㅇㅇ", mine: true },
  { name: "도토리", text: "답장은 ㅇㅇ인데 결국 다 옴ㅋㅋ" },
  { text: "ㅇㅇ", mine: true },
];

const Hook: React.FC = () => {
  const santaP = usePop(-4, 10);
  return (
    <HookBg color={C.red}>
    <Shake at={[6]}>
      <PunchIn>
        <Slam lines={[["산타가"], ["우리", "단톡방"], ["다", "읽음"]]} red={[2]} top={330} size={150} delay={-14} gap={5} ink="#fff" accent={C.ink} />
        <div style={{ position: "absolute", top: 860 + (1 - santaP) * 1100, width: W, display: "flex", justifyContent: "center" }}>
          <Santa width={600} />
        </div>
      </PunchIn>
    </Shake>
    </HookBg>
  );
};

const Chat: React.FC = () => {
  const frame = useCurrentFrame();
  const suck = interpolate(frame, [80, 98], [0, 1], { ...clamp, easing: (t) => t * t });
  const fileP = usePop(96, 9);
  return (
    <AbsoluteFill>
      <SubCaption text={"정신 차려 보니\n단톡방이 산타한테 보내졌어"} top={300} size={58} />
      <div style={{ position: "absolute", top: 470, left: SAFE.side + 10, right: SAFE.side + 40, transform: `scale(${1 - suck * 0.9}) translateY(${suck * 380}px) rotate(${suck * 20}deg)`, opacity: 1 - suck, transformOrigin: "center bottom" }}>
        {chat.map((m, i) => (
          <Bubble key={i} text={m.text} mine={m.mine} name={m.name} delay={4 + i * 12} />
        ))}
      </div>
      {frame >= 96 ? (
        <div style={{ position: "absolute", top: 820, width: W, display: "flex", justifyContent: "center", transform: `scale(${fileP}) rotate(${(1 - fileP) * 30}deg)` }}>
          <div style={{ background: "#fff", border: `6px solid ${C.ink}`, borderRadius: 28, padding: "34px 52px", fontSize: 60, fontWeight: 900, boxShadow: `10px 12px 0 ${C.red}`, letterSpacing: -1.5, display: "flex", alignItems: "center", gap: 24 }}>
            <svg width="56" height="68" viewBox="0 0 44 54" fill="none">
              <path d="M3 3h26l12 12v36H3Z" fill="#fff" stroke={C.ink} strokeWidth="5" strokeLinejoin="round" />
              <path d="M11 26h22M11 35h22M11 44h14" stroke={C.red} strokeWidth="4" strokeLinecap="round" />
            </svg>
            올해_단톡방.txt
          </div>
        </div>
      ) : null}
      {frame >= 104 ? <SubCaption text="산타 심사국으로 발송 완료" top={1060} delay={104} size={46} color={C.red} /> : null}
    </AbsoluteFill>
  );
};

const CROSS = 10 + Math.round((60 * 65) / 72.4);
const Judging: React.FC = () => {
  const frame = useCurrentFrame();
  const score = interpolate(frame, [10, 70], [0, 72.4], clamp);
  const ok = score >= 65;
  return (
    <Shake at={[CROSS]} power={14}>
      <BigCaption lines={["65점 못 넘으면", "석탄임"]} red={[1]} top={300} size={124} />
      <div style={{ position: "absolute", top: 610, width: W, display: "flex", justifyContent: "center" }}>
        <Santa width={460} freed={fade(frame, CROSS, CROSS + 14)} />
      </div>
      <div style={{ position: "absolute", top: 1010, width: W, textAlign: "center" }}>
        <span style={{ fontSize: 170, fontWeight: 900, letterSpacing: -7, color: ok ? C.red : C.ink }}>{score.toFixed(2)}</span>
        <span style={{ fontSize: 54, fontWeight: 800, color: C.muted, marginLeft: 12 }}>점</span>
      </div>
      <div style={{ position: "absolute", top: 1250, left: 170, right: 170, height: 30, borderRadius: 15, background: C.surface, border: `4px solid ${C.ink}` }}>
        <div style={{ width: `${score}%`, height: "100%", background: ok ? C.red : C.ink, borderRadius: 15 }} />
        <div style={{ position: "absolute", left: "65%", top: -24, width: 6, height: 74, background: C.red }} />
        <div style={{ position: "absolute", left: "65%", top: 54, transform: "translateX(-50%)", fontSize: 34, fontWeight: 900, color: C.red }}>컷 65</div>
      </div>
    </Shake>
  );
};

const SWIPE = 56;
const Screen: React.FC = () => {
  const frame = useCurrentFrame();
  const chip = interpolate(frame, [SWIPE + 4, SWIPE + 9, SWIPE + 13], [1.7, 0.94, 1], clamp);
  return (
  <Shake at={[SWIPE + 9]} power={12}>
    <div style={{ position: "absolute", top: 290, left: SAFE.side, right: SAFE.side, display: "flex", alignItems: "center", justifyContent: "center", gap: 18 }}>
      <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 96, letterSpacing: -3 }}>실제로 이렇게 나옴</span>
      <ExampleTag text="예시 화면" />
    </div>
    <div style={{ position: "absolute", top: 400, width: W, display: "flex", justifyContent: "center", transform: "scale(1.4)", transformOrigin: "center top" }}>
      <ProductScreen
        delay={2}
        swipeAt={SWIPE}
        v={{ verdict: "착한 아이", grade: "굴뚝에 걸쳐서 통과", line: "답장은 늘 ㅇㅇ. 그래도 모임엔 다 나감.", score: "72.40", cut: "+7.40", day: "12월 25일", rank: "전국 97등 · 상위 25%" }}
        c={{ score: "72.40", rank: "전국 97등 · 상위 25%", current: 2, detail: "바지 걸렸는데 통과" }}
      />
    </div>
    {frame >= SWIPE + 4 ? (
      <div style={{ position: "absolute", top: 1180, width: W, display: "flex", justifyContent: "center" }}>
        <div style={{ transform: `scale(${chip}) rotate(-3deg)`, background: C.ink, color: "#fff", borderRadius: 22, padding: "18px 40px", fontSize: 64, fontWeight: 900, letterSpacing: -2, boxShadow: `8px 10px 0 ${C.red}` }}>전국 97등 · 상위 25%</div>
      </div>
    ) : null}
  </Shake>
  );
};

const StampBeat: React.FC = () => (
  <Shake at={[6]} power={22}>
    <div style={{ position: "absolute", top: 330, width: W, display: "flex", justifyContent: "center" }}>
      <Stamp text="겨우 실었다" sub="SANTA CUT 2026" delay={0} size={540} rotate={-12} />
    </div>
    <Highlight text="바지 걸렸는데 통과" top={960} delay={14} size={92} />
    <SubCaption text={"굴뚝에 걸쳐서 통과 · 72.40점\n전국 97등 · 상위 25%"} top={1120} delay={22} size={46} />
  </Shake>
);

export const SantaReadGroupchat: React.FC<ReelProps> = ({ guides, teaser }) => {
  const t = linearTiming({ durationInFrames: T });
  return (
    <Paper guides={guides} teaser={teaser}>
      <TransitionSeries>
        <TransitionSeries.Sequence durationInFrames={D[0]}>
          <Hook />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-bottom" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[1]}>
          <Chat />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[2]}>
          <Judging />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[3]}>
          <Screen />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-bottom" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[4]}>
          <StampBeat />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-top" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[5]}>
          <EndCard headline={["너 올해", "산타컷 통과 가능?"]} teaser={teaser} />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      {/* 효과음 */}
      <Sfx at={0} name="thud" volume={0.6} />
      <Sfx at={1} name="pop" volume={0.5} />
      <Sfx at={6} name="thud" />
      <Sfx at={16} name="whoosh" volume={0.5} />
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      {chat.map((_, i) => (
        <Sfx key={`b${i}`} at={starts[1] + 4 + i * 12} name="pop" volume={0.35} />
      ))}
      <Sfx at={starts[1] + 96} name="thud" volume={0.7} />
      {Array.from({ length: 10 }).map((_, i) => (
        <Sfx key={`t${i}`} at={starts[2] + 10 + i * 6} name="tick" volume={0.5} />
      ))}
      <Sfx at={starts[2] + CROSS} name="ding" volume={0.6} />
      <Sfx at={starts[3] + SWIPE} name="flip" volume={0.8} />
      <Sfx at={starts[3] + SWIPE + 9} name="thud" volume={0.9} />
      <Sfx at={starts[4] + 6} name="thud" volume={0.95} />
      <Sfx at={starts[5] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
