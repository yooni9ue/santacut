import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, Bubble, clamp, EndCard, ExampleTag, fade, Highlight, HookBg, Paper, PunchIn, ReelProps, Santa, Sfx, Shake, Slam, Stamp, SubCaption, T, timeline, usePop } from "../components";
import { JudgmentPage, Phone, ResultPage } from "../ProductScreen";
import { PEOPLE, rankLabel, typeLine } from "../data";
import { NAUGHTY, NICE } from "./NiceNaughtyTop";

// R1. 런칭 릴스(플레이북 #1): "산타가 우리 단톡방 다 읽음"
const D = [60, 130, 110, 130, 90, 110];
const { starts, total } = timeline(D);
export const SANTA_READ_FRAMES = total;

// 화자 "나"는 72.40점 착한 아이(총대 메는 애, 참가자 1,284명 중 311등). src/data.ts의 PEOPLE.me.
const ME = PEOPLE.me;
const chat: Array<{ name?: string; text: string; mine?: boolean }> = [
  { text: "연말 모임 날짜 정하자", mine: true },
  { name: "감자", text: "또 너야ㅋㅋ" },
  { text: "토요일 7시 ㄱ? 내가 예약할게", mine: true },
  { name: "민트", text: "총대 고마워" },
  { name: "도토리", text: "늦으면 벌금 있음?" },
  { text: "만 원", mine: true },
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

// 제품 심판 덱 순서: 결과 화면 → 착한 짓 1·2위 → 나쁜 짓 1·2위 → 산타의 판정(JUDGMENT). 톡 누르면 바로 다음 카드(넘김 움직임 없음).
// 증거 카드 넷은 R5와 같은 카드를 빠르게 훑고, 판정 카드에서 멈춘다.
const TAPS = [42, 50, 58, 66];
const SWIPE = 76;
const Screen: React.FC = () => {
  const frame = useCurrentFrame();
  const chip = interpolate(frame, [SWIPE + 4, SWIPE + 9, SWIPE + 13], [1.7, 0.94, 1], clamp);
  return (
  <Shake at={[SWIPE + 9]} power={12}>
    <div style={{ position: "absolute", top: 290, left: SAFE.side, right: SAFE.side, display: "flex", alignItems: "center", justifyContent: "center", gap: 18 }}>
      <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 96, letterSpacing: -3 }}>실제로 이렇게 나옴</span>
      <ExampleTag text="예시 화면" />
    </div>
    <div style={{ position: "absolute", top: 385, width: W, display: "flex", justifyContent: "center", transform: "scale(1.0)", transformOrigin: "center top" }}>
      <Phone delay={2} swipes={[...TAPS, SWIPE]} pages={[<ResultPage key="r" p={ME} />, ...[...NICE, ...NAUGHTY].map((c, i) => <JudgmentPage key={i} card={c} />), <JudgmentPage key="j" card={{ kind: "JUDGMENT", p: ME }} />]} />
    </div>
    {frame >= SWIPE + 4 ? (
      <div style={{ position: "absolute", top: 1290, width: W, display: "flex", justifyContent: "center" }}>
        <div style={{ transform: `scale(${chip}) rotate(-3deg)`, background: C.ink, color: "#fff", borderRadius: 22, padding: "18px 40px", fontSize: 48, fontWeight: 900, letterSpacing: -2, boxShadow: `8px 10px 0 ${C.red}`, whiteSpace: "nowrap" }}>{rankLabel(ME)}</div>
      </div>
    ) : null}
  </Shake>
  );
};

const StampBeat: React.FC = () => (
  <Shake at={[6]} power={22}>
    <div style={{ position: "absolute", top: 330, width: W, display: "flex", justifyContent: "center" }}>
      <Stamp text="선물 명단 등재" sub="SANTA CUT 2026" delay={0} size={540} rotate={-12} />
    </div>
    <Highlight text={`유형: ${ME.type}`} top={950} delay={14} size={84} />
    <SubCaption text={`산타: "${typeLine(ME)}"`} top={1090} delay={20} size={40} />
    <SubCaption text={`착한 아이 · ${ME.score}점 · ${rankLabel(ME)}`} top={1170} delay={26} size={40} color={C.red} />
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
      {TAPS.map((f) => (
        <Sfx key={`f${f}`} at={starts[3] + f} name="flip" volume={0.45} />
      ))}
      <Sfx at={starts[3] + SWIPE} name="flip" volume={0.8} />
      <Sfx at={starts[3] + SWIPE + 9} name="thud" volume={0.9} />
      <Sfx at={starts[4] + 6} name="thud" volume={0.95} />
      <Sfx at={starts[5] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
