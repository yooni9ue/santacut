import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, Bubble, clamp, EndCard, ExampleTag, fade, Highlight, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, SubCaption, T, timeline, usePop } from "../components";
import { ConclusionPoster, Phone, ResultPage } from "../ProductScreen";
import { PEOPLE } from "../data";

// R14. 판정서 포스터 공유. 결과 화면 판정 패널의 「결론 카드 공유하기 ↗」 한 번이면 9:16 판정서(ConclusionPoster)가 나온다.
// 그 판정서를 단톡방에 올리고(말풍선은 특정 메신저를 흉내 내지 않는 회색·먹색), 친구도 자기 대화로 받아 온 석탄 판정서를 올린다.
// 이름 자리는 ○○로 가린다. 파일을 남에게 돌리라는 말은 쓰지 않는다(각자 자기 대화로 심사).
const ME = PEOPLE.me;
const FRIEND = PEOPLE.coalFriend;
const D = [60, 130, 160, 120, 110];
const { starts, total } = timeline(D);
export const POSTER_FRAMES = total;
const PRESS = 40;

const Hook: React.FC = () => {
  const frame = useCurrentFrame();
  const poster = usePop(4, 13);
  return (
    <AbsoluteFill style={{ background: "linear-gradient(168deg, #a11d1f 0%, #74121a 58%, #4c0b12 100%)" }}>
      <Shake at={[12]} power={20}>
        <PunchIn>
          <Slam lines={[["단톡방에"], ["판정서", "올림"]]} red={[1]} top={300} size={150} delay={-14} gap={6} ink="#fff7ea" accent="#ffd9a0" />
          <div style={{ position: "absolute", top: 700, width: W, display: "flex", justifyContent: "center", transform: `translateY(${(1 - poster) * 900}px) rotate(${interpolate(frame, [0, 40], [-9, -4], clamp)}deg)`, opacity: fade(frame, 0, 2) }}>
            <div style={{ boxShadow: "0 30px 60px rgba(0,0,0,.45)", outline: "6px solid #fff7ea" }}>
              <ConclusionPoster p={ME} width={370} />
            </div>
          </div>
        </PunchIn>
      </Shake>
    </AbsoluteFill>
  );
};

// 결과 화면 공유 버튼 → 판정서
const ShareIt: React.FC = () => {
  const frame = useCurrentFrame();
  const poster = usePop(PRESS + 6, 13);
  return (
    <Shake at={[PRESS + 12]} power={12}>
      <div style={{ position: "absolute", top: 250, left: SAFE.side, right: SAFE.side, display: "flex", alignItems: "center", justifyContent: "center", gap: 18 }}>
        <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 86, letterSpacing: -2.5, whiteSpace: "nowrap" }}>{frame < PRESS + 6 ? "공유 버튼 한 번" : "판정서 한 장 끝"}</span>
        <ExampleTag text="예시 화면" />
      </div>
      <div style={{ position: "absolute", top: 380, left: 50, transform: "scale(0.86)", transformOrigin: "left top" }}>
        <Phone delay={0} pages={[<ResultPage key="r" p={ME} pressAt={PRESS} />]} />
      </div>
      {frame >= PRESS + 6 ? (
        <div style={{ position: "absolute", top: 560, right: SAFE.rightRail, transform: `translateX(${(1 - poster) * 600}px) rotate(5deg)`, boxShadow: "0 24px 50px rgba(0,0,0,.3)" }}>
          <ConclusionPoster p={ME} width={390} />
        </div>
      ) : null}
      <SubCaption text="점수·등수·선물 순서·도착 시각까지 한 장" top={1300} delay={PRESS + 16} size={40} color={C.red} />
    </Shake>
  );
};

// 단톡방 반응(지어낸 대화, 이름은 ○○)
const PosterBubble: React.FC<{ p: typeof ME; delay: number; mine?: boolean }> = ({ p, delay, mine }) => {
  const s = usePop(delay, 13);
  return (
    <div style={{ display: "flex", justifyContent: mine ? "flex-end" : "flex-start", marginBottom: 16, transform: `scale(${0.6 + 0.4 * s})`, opacity: s, transformOrigin: mine ? "right top" : "left top" }}>
      <div style={{ padding: 10, borderRadius: 26, background: mine ? C.ink : C.surface, border: mine ? "none" : `2px solid ${C.line}` }}>
        <ConclusionPoster p={p} width={220} />
      </div>
    </div>
  );
};
const Chat: React.FC = () => {
  const frame = useCurrentFrame();
  // 새 말풍선이 아래에 생기면 위로 밀어 올린다(대화 화면처럼).
  const scroll = interpolate(frame, [62, 80, 100, 116], [0, -260, -260, -340], clamp);
  return (
  <AbsoluteFill>
    <div style={{ position: "absolute", top: 240, left: SAFE.side, right: SAFE.side, display: "flex", alignItems: "center", justifyContent: "center", gap: 18 }}>
      <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 80, letterSpacing: -2.5 }}>그리고 단톡방</span>
      <ExampleTag text="예시 대화" />
    </div>
    <div style={{ position: "absolute", top: 370, left: SAFE.side, right: SAFE.rightRail, height: 1040, overflow: "hidden" }}>
      <div style={{ transform: `translateY(${scroll}px)` }}>
      <PosterBubble p={ME} delay={4} mine />
      <Bubble name="○○" text="311등 뭐임ㅋㅋㅋ 선물 새벽 2시 24분에 옴?" delay={24} size={38} maxWidth={640} />
      <Bubble name="○○" text="나도 내 대화로 받아 옴" delay={56} size={38} maxWidth={640} />
      <PosterBubble p={FRIEND} delay={74} />
      <Bubble text="석탄 배송 확정 ㅋㅋㅋㅋ" mine delay={110} size={40} />
      </div>
    </div>
  </AbsoluteFill>
  );
};

const Both: React.FC = () => {
  const frame = useCurrentFrame();
  const l = usePop(4, 12);
  const r = usePop(14, 12);
  return (
    <Shake at={[16]} power={12}>
      <BigCaption lines={["착한 아이도", "나쁜 아이도 올림"]} top={260} size={100} red={[1]} />
      <div style={{ position: "absolute", top: 560, left: SAFE.side - 10, transform: `translateX(${(1 - l) * -600}px) rotate(-4deg)`, boxShadow: "0 20px 40px rgba(0,0,0,.25)" }}>
        <ConclusionPoster p={ME} width={400} />
      </div>
      <div style={{ position: "absolute", top: 600, right: SAFE.rightRail - 50, transform: `translateX(${(1 - r) * 600}px) rotate(4deg)`, boxShadow: "0 20px 40px rgba(0,0,0,.25)" }}>
        <ConclusionPoster p={FRIEND} width={400} />
      </div>
      <div style={{ opacity: fade(frame, 40, 46) }}>
        <Highlight text="석탄도 판정서는 나옴" top={1300} delay={40} size={66} />
      </div>
    </Shake>
  );
};

export const PosterShare: React.FC<ReelProps> = ({ guides, teaser }) => {
  const t = linearTiming({ durationInFrames: T });
  return (
    <Paper guides={guides} teaser={teaser}>
      <TransitionSeries>
        <TransitionSeries.Sequence durationInFrames={D[0]}>
          <Hook />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[1]}>
          <ShareIt />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-bottom" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[2]}>
          <Chat />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[3]}>
          <Both />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[4]}>
          <EndCard headline={["판정서 한 장으로", "단톡방 연말 결산"]} size={108} teaser={teaser} />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      <Sfx at={0} name="thud" volume={0.6} />
      <Sfx at={6} name="pop" volume={0.4} />
      <Sfx at={12} name="thud" volume={0.9} />
      <Sfx at={8} name="whoosh" volume={0.5} />
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      <Sfx at={starts[1] + PRESS} name="blip" volume={0.6} />
      <Sfx at={starts[1] + PRESS + 12} name="thud" volume={0.8} />
      {[4, 24, 56, 74].map((f) => (
        <Sfx key={`c${f}`} at={starts[2] + f} name="pop" volume={0.6} />
      ))}
      <Sfx at={starts[2] + 110} name="fail" volume={0.45} />
      <Sfx at={starts[3] + 4} name="whoosh" volume={0.5} />
      <Sfx at={starts[3] + 16} name="thud" volume={0.8} />
      <Sfx at={starts[3] + 42} name="ding" volume={0.5} />
      <Sfx at={starts[4] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
