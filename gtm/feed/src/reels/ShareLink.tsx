import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_CARD, FONT_HEAD, SAFE, W } from "../brand";
import { Bubble, clamp, EndCard, ExampleTag, fade, Highlight, HookBg, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, SubCaption, T, timeline, usePop } from "../components";
import { DeckHead, DeckNav, Judge, JudgeCard, Phone, R, VerdictPanel } from "../JudgmentUI";

// R12. 공유 링크 루프: "링크 하나로 내 판정 다 보여 줌".
// 결과 화면의 「결과 링크 보내기」(result-link-share.tsx) → 단톡방 → 친구가 연 /s/{token}(shared-result-screen.tsx, shared-deck.tsx).
// 공유 페이지는 결과 화면과 같은 틀·선물 판정·카드 덱을 읽기 전용으로 보여 준다. 선물 순서 줄이 없고 도착은 날짜만 보이며,
// 카드 저장·공유 버튼 대신 「나도 산타컷 받아보기」가 있다. 도토리 82.10점(총대 메는 애, 참가자 400명 중 12등)은 R2·R3·R9와 같은 숫자다.
const D = [60, 120, 100, 160, 110];
const { starts, total } = timeline(D);
export const SHARE_LINK_FRAMES = total;
const SKY = "#dceaf7";
const TAP = 58;

const LinkChip: React.FC<{ delay: number; size?: number }> = ({ delay, size = 52 }) => {
  const p = usePop(delay, 12);
  return (
    <span style={{ display: "inline-flex", alignItems: "center", gap: 14, background: "#fff", border: `5px solid ${C.ink}`, borderRadius: 999, padding: "16px 40px", fontSize: size, fontWeight: 900, letterSpacing: -1, boxShadow: `8px 10px 0 ${C.red}`, transform: `scale(${p}) rotate(${(1 - p) * -12 - 2}deg)`, opacity: Math.min(1, p * 2) }}>
      <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
        <path d="M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1" stroke={C.red} strokeWidth="2.6" strokeLinecap="round" />
      </svg>
      santacut.me/s/…
    </span>
  );
};

const Hook: React.FC = () => (
  <HookBg color={SKY}>
    <Shake at={[16]} power={20}>
      <PunchIn>
        <Slam lines={[["링크", "하나로"], ["내", "판정"], ["다", "보여", "줌"]]} red={[1]} top={320} size={150} delay={-14} gap={5} />
        <div style={{ position: "absolute", top: 960, width: W, display: "flex", justifyContent: "center" }}>
          <LinkChip delay={-4} size={56} />
        </div>
      </PunchIn>
    </Shake>
  </HookBg>
);

// 결과 화면 아래쪽 「결과 링크 보내기」 상자(result-link-share.tsx).
const LinkShareBox: React.FC<{ width: number; pressed: boolean }> = ({ width, pressed }) => {
  const s = width / 340;
  return (
    <div style={{ width, boxSizing: "border-box", padding: 18 * s, border: `1px solid ${R.line}`, borderRadius: 16 * s, background: "#fff", fontFamily: FONT_CARD, color: R.ink, letterSpacing: "-0.025em" }}>
      <h2 style={{ margin: 0, fontSize: 18 * s, fontWeight: 800 }}>결과 링크 보내기</h2>
      <p style={{ margin: `${4 * s}px 0 ${12 * s}px`, fontSize: 13 * s, color: R.muted }}>친구에게 산타의 판정을 보여줘요.</p>
      {[["전체 등수", "참가자 400명 중 12등"], ["선물 도착 예정", "12월 25일 새벽 1:07"]].map(([k, v]) => (
        <p key={k} style={{ margin: 0, display: "flex", justifyContent: "space-between", padding: `${6 * s}px 0`, borderTop: `1px solid #e5e7e3`, fontSize: 13 * s }}>
          <span style={{ color: "#747a74" }}>{k}</span>
          <strong>{v}</strong>
        </p>
      ))}
      <div style={{ marginTop: 12 * s, minHeight: 46 * s, display: "flex", alignItems: "center", justifyContent: "center", gap: 6 * s, border: `1px solid ${R.ink}`, borderRadius: 10 * s, background: pressed ? R.ink : "#fff", color: pressed ? "#fff" : R.ink, fontSize: 14 * s, fontWeight: 750 }}>링크 공유하기 ↗</div>
      <p style={{ margin: `${8 * s}px 0 0`, fontSize: 11 * s, color: R.muted }}>링크를 받은 사람은 누구나 리캡 카드를 모두 볼 수 있어요.</p>
    </div>
  );
};

const Sender: React.FC = () => {
  const frame = useCurrentFrame();
  const enter = interpolate(frame, [0, 14], [600, 0], { ...clamp, easing: (t) => 1 - Math.pow(1 - t, 3) });
  const scroll = interpolate(frame, [20, 36], [0, -470], { ...clamp, easing: (t) => t * t * (3 - 2 * t) });
  const pressed = frame >= TAP && frame < TAP + 8;
  return (
    <AbsoluteFill>
      <div style={{ position: "absolute", top: 280, left: SAFE.side, right: SAFE.side, display: "flex", alignItems: "center", justifyContent: "center", gap: 18 }}>
        <span style={{ fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 88, letterSpacing: -3 }}>결과 밑에 이거 누름</span>
        <ExampleTag text="예시 화면" />
      </div>
      <div style={{ position: "absolute", top: 400, width: W, display: "flex", justifyContent: "center", transform: `translateY(${enter}px) scale(1.3)`, transformOrigin: "center top" }}>
        <Phone tilt={2}>
          <div style={{ padding: "22px 18px", transform: `translateY(${scroll}px)` }}>
            <VerdictPanel gift score="82.10" rank="참가자 400명 중 12등" order="12번째로 받아요" delivery="12월 25일 새벽 1:07" width={484} />
            <div style={{ height: 22 }} />
            <LinkShareBox width={484} pressed={pressed} />
          </div>
          {frame >= TAP - 6 && frame <= TAP + 8 ? <div style={{ position: "absolute", top: 560, left: 230, width: 70, height: 70, borderRadius: "50%", background: "rgba(36,36,36,.25)", border: "3px solid rgba(255,255,255,.8)", transform: `scale(${frame >= TAP ? 0.8 : 1})` }} /> : null}
        </Phone>
      </div>
      {frame >= TAP + 6 ? <Highlight text="링크 복사 완료" top={1300} delay={TAP + 6} size={66} /> : null}
    </AbsoluteFill>
  );
};

const Chat: React.FC = () => (
  <AbsoluteFill>
    <Slam lines={[["바로", "단톡방에", "투척"]]} top={280} size={110} delay={0} gap={4} />
    <div style={{ position: "absolute", top: 460, left: SAFE.side, right: SAFE.side + 30 }}>
      <Bubble mine size={42} delay={6} text="산타 판정 나옴ㅋㅋ 착한 아이래" />
      <Bubble mine size={42} delay={14} text="santacut.me/s/…" />
      <Bubble name="민트" text="뭔데 열어 봄" delay={36} />
      <Bubble name="감자" text="잠깐 너 착한 아이 맞음?" delay={58} />
    </div>
  </AbsoluteFill>
);

// 친구 폰에서 연 공유 페이지: 제목 → 선물 판정(순서 줄 없음, 도착은 날짜만) → 같은 카드 덱 → 나도 산타컷 받아보기.
const DECK: Array<"NICE" | "NAUGHTY" | null> = [null, "NICE", "NICE", "NAUGHTY", "NAUGHTY", null, null, null, null, null, null, null, null];
const judgment: Judge = { kind: "JUDGMENT", gift: true, type: "총대 메는 애", score: "82.10", cutDistance: "+17.10", typeLine: "아무도 안 열면 내가 연다, 단톡방 셔터맨", rank: "참가자 400명 중 12등 · 방 6명 중 말풍선 2등" };
const SCROLL = 50;
const Friend: React.FC = () => {
  const frame = useCurrentFrame();
  const enter = interpolate(frame, [0, 14], [600, 0], { ...clamp, easing: (t) => 1 - Math.pow(1 - t, 3) });
  const scroll = interpolate(frame, [SCROLL, SCROLL + 18], [0, -560], { ...clamp, easing: (t) => t * t * (3 - 2 * t) });
  const s = 484 / 340;
  return (
    <Shake at={[SCROLL + 40]} power={10}>
      <div style={{ position: "absolute", top: 270, left: SAFE.side, right: SAFE.side, textAlign: "center", fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 86, letterSpacing: -3, opacity: 1 - fade(frame, SCROLL + 24, SCROLL + 30) }}>친구 폰에서 열면</div>
      <div style={{ position: "absolute", top: 380, width: W, display: "flex", justifyContent: "center", transform: `translateY(${enter}px) scale(1.3)`, transformOrigin: "center top" }}>
        <Phone tilt={-2}>
          <div style={{ padding: "22px 18px", transform: `translateY(${scroll}px)`, fontFamily: FONT_CARD }}>
            <h1 style={{ margin: `${4 * s}px 0 ${14 * s}px`, fontSize: 26 * s, fontWeight: 750, letterSpacing: "-0.045em", color: "#242424" }}>도토리의 산타컷</h1>
            <VerdictPanel gift shared score="82.10" rank="참가자 400명 중 12등" delivery="12월 25일" width={484} />
            <div style={{ height: 24 }} />
            <DeckHead index={0} sides={DECK} width={484} />
            <div style={{ display: "flex", justifyContent: "center" }}>
              <JudgeCard card={judgment} width={408} base={SCROLL + 8} />
            </div>
            <DeckNav name="산타의 판정" width={484} />
          </div>
        </Phone>
      </div>
      {frame >= SCROLL + 30 ? <Highlight text="내 결과 화면이랑 똑같음" top={262} delay={SCROLL + 30} size={72} /> : null}
      {frame >= SCROLL + 44 ? (
        <div style={{ position: "absolute", top: 1330, width: W, display: "flex", justifyContent: "center", opacity: fade(frame, SCROLL + 44, SCROLL + 50) }}>
          <span style={{ background: "#fff", border: `4px solid ${C.ink}`, borderRadius: 18, padding: "10px 26px", fontSize: 36, fontWeight: 800, color: C.ink }}>로그인 없이 보임 · 공유한 순간 결과로 고정</span>
        </div>
      ) : null}
    </Shake>
  );
};

export const ShareLink: React.FC<ReelProps> = ({ guides, teaser }) => {
  const t = linearTiming({ durationInFrames: T });
  return (
    <Paper guides={guides} teaser={teaser}>
      <TransitionSeries>
        <TransitionSeries.Sequence durationInFrames={D[0]}>
          <Hook />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[1]}>
          <Sender />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={slide({ direction: "from-bottom" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[2]}>
          <Chat />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-right" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[3]}>
          <Friend />
        </TransitionSeries.Sequence>
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[4]}>
          <EndCard headline={["링크 하나로", "판정 공유 끝"]} size={118} teaser={teaser} note="링크 받은 사람은 카드 전부 볼 수 있음" />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      <Sfx at={0} name="pop" volume={0.5} />
      <Sfx at={4} name="whoosh" volume={0.5} />
      <Sfx at={16} name="thud" volume={0.9} />
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      <Sfx at={starts[1] + 20} name="whoosh" volume={0.4} />
      <Sfx at={starts[1] + TAP} name="blip" volume={0.7} />
      <Sfx at={starts[1] + TAP + 6} name="ding" volume={0.5} />
      {[6, 14, 36, 58].map((f) => (
        <Sfx key={`b${f}`} at={starts[2] + f} name="pop" volume={0.45} />
      ))}
      <Sfx at={starts[3] + SCROLL} name="whoosh" volume={0.45} />
      <Sfx at={starts[3] + SCROLL + 17} name="pop" volume={0.6} />
      <Sfx at={starts[3] + SCROLL + 40} name="thud" volume={0.85} />
      <Sfx at={starts[4] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
