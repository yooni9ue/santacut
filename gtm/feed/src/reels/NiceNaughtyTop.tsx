import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, clamp, EndCard, ExampleTag, fade, Highlight, HookBg, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, SubCaption, T, timeline, usePop } from "../components";
import { JCard, JudgmentPage, Phone } from "../ProductScreen";
import { PEOPLE, rankLabel } from "../data";

// R5. 산타 장부 공개: 내 착한 짓 1·2위 vs 나쁜 짓 1·2위(심판 덱 NICE_TOP·NAUGHTY_TOP 카드).
// 화자는 R1과 같은 72.40점 착한 아이(총대 메는 애, 참가자 1,284명 중 311등, src/data.ts PEOPLE.me).
// 카드 숫자(chip)는 서버가 센 횟수라는 설정이고, 인용문은 본인 말만, 날짜는 "M월 D일 HH:mm"(제품 sentAtLabel 형식)이다.
const ME = PEOPLE.me;
const D = [60, 130, 130, 110, 110];
const { starts, total } = timeline(D);
export const NICE_NAUGHTY_FRAMES = total;
const SWIPE = 62;

export const NICE: JCard[] = [
  { kind: "NICE_TOP", ordinal: 1, label: "약속발사상", chip: "약속 제안 19번", quote: "토요일 7시 강남역 ㄱ? 내가 예약할게", sentAt: "3월 16일 13:56", line: "거절은 받아 본 적 없다. 받아 줄 사람이 없었을 뿐." },
  { kind: "NICE_TOP", ordinal: 2, label: "생일 알람상", chip: "생일 축하 1등 12번", quote: "생일 축하해!! 케이크는 내가 쏜다", sentAt: "5월 2일 00:01", line: "자정 땡 하면 축하부터, 알람보다 정확했다." },
];
export const NAUGHTY: JCard[] = [
  { kind: "NAUGHTY_TOP", ordinal: 1, label: "읽씹장인상", chip: "하루 넘긴 답장 23번", quote: "아 미안 지금 봤어 내일 답할게", sentAt: "8월 2일 02:24", line: "'지금 봤어'가 23번. 산타도 지금 봤다." },
  { kind: "NAUGHTY_TOP", ordinal: 2, label: "벌금 선언상", chip: "약속 지각 7번", quote: "늦으면 벌금 만 원", sentAt: "7월 14일 21:04", line: "벌금 얘기 꺼낸 사람이 다음 날 20분 늦었다." },
];

// 훅 아래쪽 소품: 착한 짓·나쁜 짓 두 칸 장부
const Ledger: React.FC = () => {
  const frame = useCurrentFrame();
  const marks = (n: number, color: string) => (
    <div style={{ display: "flex", gap: 14, flexWrap: "wrap", marginTop: 14 }}>
      {Array.from({ length: n }).map((_, i) => (
        <span key={i} style={{ width: 16, height: 70, borderRadius: 8, background: color, opacity: frame >= i * 2 ? 1 : 0 }} />
      ))}
    </div>
  );
  return (
    <div style={{ width: 760, background: "#fff", border: `6px solid ${C.ink}`, borderRadius: 24, boxShadow: `12px 14px 0 ${C.ink}`, transform: "rotate(-3deg)", display: "flex" }}>
      <div style={{ flex: 1, padding: "24px 30px", borderRight: `4px dashed ${C.line}` }}>
        <div style={{ fontSize: 40, fontWeight: 900, color: C.red }}>착한 짓</div>
        {marks(9, C.red)}
      </div>
      <div style={{ flex: 1, padding: "24px 30px" }}>
        <div style={{ fontSize: 40, fontWeight: 900, color: C.coal }}>나쁜 짓</div>
        {marks(14, C.coal)}
      </div>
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
          <Slam lines={[["산타", "장부"], ["착한", "짓"], ["vs", "나쁜", "짓"]]} red={[2]} top={320} size={140} delay={-14} gap={5} />
          <div style={{ position: "absolute", top: 930, width: W, display: "flex", justifyContent: "center", transform: `translateY(${(1 - memo) * 700}px)`, opacity: fade(frame, 0, 2) }}>
            <Ledger />
          </div>
        </PunchIn>
      </Shake>
    </HookBg>
  );
};

const Side: React.FC<{ title: string; cards: JCard[]; red?: boolean }> = ({ title, cards, red }) => (
  <Shake at={[SWIPE + 10]} power={10}>
    <div style={{ position: "absolute", top: 265, left: SAFE.side, right: SAFE.side, display: "flex", alignItems: "center", justifyContent: "center", gap: 18 }}>
      <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 96, letterSpacing: -3, color: red ? C.red : C.ink }}>{title}</span>
      <ExampleTag text="예시 화면" />
    </div>
    <div style={{ position: "absolute", top: 395, width: W, display: "flex", justifyContent: "center", transform: "scale(0.96)", transformOrigin: "center top" }}>
      <Phone delay={0} tilt={red ? -2 : 2} swipes={[SWIPE]} pages={cards.map((c, i) => <JudgmentPage key={i} card={c} />)} />
    </div>
  </Shake>
);

const Verdict: React.FC = () => {
  const frame = useCurrentFrame();
  const s = interpolate(frame, [20, 26, 30], [1.6, 0.94, 1], clamp);
  return (
    <Shake at={[26]} power={18}>
      <BigCaption lines={["그래서 결론은"]} top={300} size={110} />
      <div style={{ position: "absolute", top: 520, width: W, textAlign: "center", transform: `scale(${frame >= 20 ? s : 0})` }}>
        <div style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 190, color: C.red, letterSpacing: -6, lineHeight: 1 }}>착한 아이</div>
        <div style={{ fontSize: 120, fontWeight: 900, letterSpacing: -5, marginTop: 20 }}>
          {ME.score}
          <span style={{ fontSize: 50, color: C.muted, marginLeft: 10 }}>점</span>
        </div>
      </div>
      <Highlight text="읽씹 23번 해도 컷은 넘음" top={1010} delay={44} size={70} />
      <SubCaption text={`${ME.type} · ${rankLabel(ME)}`} top={1150} delay={56} size={42} />
    </Shake>
  );
};

export const NiceNaughtyTop: React.FC<ReelProps> = ({ guides, teaser }) => {
  const t = linearTiming({ durationInFrames: T });
  return (
    <Paper guides={guides} teaser={teaser}>
      <TransitionSeries>
        <TransitionSeries.Sequence durationInFrames={D[0]}>
          <Hook />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[1]}>
          <AbsoluteFill>
            <Side title="착한 짓 1·2위" cards={NICE} red />
          </AbsoluteFill>
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[2]}>
          <AbsoluteFill>
            <Side title="나쁜 짓 1·2위" cards={NAUGHTY} />
          </AbsoluteFill>
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-bottom" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[3]}>
          <Verdict />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[4]}>
          <EndCard headline={["내 착한 짓 나쁜 짓", "산타가 다 적음"]} size={108} teaser={teaser} />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      <Sfx at={0} name="thud" volume={0.6} />
      {[2, 6, 10].map((f) => (
        <Sfx key={f} at={f} name="pop" volume={0.4} />
      ))}
      <Sfx at={12} name="thud" volume={0.9} />
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      <Sfx at={starts[1] + SWIPE} name="flip" volume={0.8} />
      <Sfx at={starts[1] + SWIPE + 10} name="ding" volume={0.4} />
      <Sfx at={starts[2] + SWIPE} name="flip" volume={0.8} />
      <Sfx at={starts[2] + SWIPE + 10} name="fail" volume={0.4} />
      <Sfx at={starts[3] + 26} name="thud" volume={0.95} />
      <Sfx at={starts[3] + 28} name="ding" volume={0.5} />
      <Sfx at={starts[4] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
