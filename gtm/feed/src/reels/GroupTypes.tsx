import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { Bubble, Chip, clamp, EndCard, ExampleTag, fade, HookBg, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, Stamp, T, timeline, usePop } from "../components";
import { gift, PEOPLE, Person, rankLabel, typeLine, verdictWord } from "../data";

// R6. POV 몽타주: 단톡방 판정 유형 7가지(backend JudgmentType.kt). 유형 이름과 산타 한 줄은 서버 고정 문구 그대로다
// (착한 아이면 매운맛 착한 줄, 나쁜 아이면 매운맛 나쁜 줄). 칩은 방 안 칭호 카드(ROOM_TITLES)의 "칭호 N등 / 방 N명" 꼴이다.
// 점수·등수는 src/data.ts(참가자 1,284명) 안의 숫자다.
type TypeCard = { p: Person; bubbles: string[]; time?: string; chip: string; note: string };
export const TYPES: TypeCard[] = [
  { p: PEOPLE.starter, bubbles: ["토요일 7시 ㄱ?", "내가 예약할게"], chip: "선톡왕 1등 / 5명", note: "대화의 41%를 먼저 열었어요" },
  { p: PEOPLE.fastReply, bubbles: ["ㅇㅋ 확인", "바로 감"], chip: "답장 속도왕 1등 / 5명", note: "보통 1분" },
  { p: PEOPLE.chatter, bubbles: ["아 그리고", "아 그리고 하나 더", "마지막으로 진짜"], chip: "수다왕 1등 / 5명", note: "3,412개" },
  { p: PEOPLE.owl, bubbles: ["자?", "아 다들 자는구나"], time: "새벽 3:12", chip: "올빼미 1등 / 5명", note: "새벽 메시지 41%" },
  { p: PEOPLE.question, bubbles: ["몇 시?", "어디서?", "누구 옴?"], chip: "물음표 대장 1등 / 5명", note: "말풍선 셋 중 하나가 질문" },
  { p: PEOPLE.lurker, bubbles: ["ㅇ"], chip: "수다왕 5등 / 5명", note: "올해 말 거의 안 함" },
  { p: PEOPLE.steady, bubbles: ["좋아요", "그날 갈게"], chip: "답장 속도왕 3등 / 5명", note: "보통 12분" },
];
const SCENE = 84;
const D = [60, ...TYPES.map(() => SCENE), 110];
const { starts, total } = timeline(D);
export const GROUP_TYPES_FRAMES = total;
const STAMP_AT = 28;
const GREEN = "#2f6b4f";

const Hook: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <HookBg color={GREEN}>
      <Shake at={[12]} power={20}>
        <PunchIn>
          <Slam lines={[["단톡방"], ["유형", "7가지"], ["산타", "판정"]]} red={[2]} top={320} size={150} delay={-14} gap={5} ink="#fff" accent={C.gold} />
          <div style={{ position: "absolute", top: 900, left: SAFE.side - 20, right: SAFE.side - 20, display: "flex", flexWrap: "wrap", justifyContent: "center", gap: 18 }}>
            {TYPES.map((tp, i) => {
              const p = interpolate(frame - (2 + i * 4), [0, 6, 9], [0, 1.15, 1], clamp);
              return (
                <span key={tp.p.type} style={{ display: "inline-block", background: "#fff", color: C.ink, border: `5px solid ${C.ink}`, borderRadius: 999, padding: "10px 26px", fontSize: 40, fontWeight: 900, letterSpacing: -1.5, transform: `scale(${p}) rotate(${i % 2 ? 4 : -4}deg)`, boxShadow: `6px 8px 0 ${C.ink}` }}>
                  {tp.p.type}
                </span>
              );
            })}
          </div>
          <div style={{ position: "absolute", top: 1330, width: W, textAlign: "center", fontSize: 40, fontWeight: 800, color: "#e9f2ec", opacity: fade(frame, 20, 28) }}>너는 어디에 걸릴까</div>
        </PunchIn>
      </Shake>
    </HookBg>
  );
};

const TypeScene: React.FC<{ tp: TypeCard; i: number }> = ({ tp, i }) => {
  const frame = useCurrentFrame();
  const name = usePop(0, 11);
  const good = gift(tp.p);
  const color = good ? C.red : C.coal;
  const len = Array.from(tp.p.type).length;
  const titleSize = Math.min(150, Math.floor(880 / (len * 0.95)));
  return (
    <Shake at={[STAMP_AT]} power={18}>
      <div style={{ position: "absolute", top: 270, left: SAFE.side, right: SAFE.side, display: "flex", justifyContent: "space-between", alignItems: "center" }}>
        <span style={{ fontSize: 36, fontWeight: 900, color: C.muted }}>POV: 산타 판정 {i + 1}/{TYPES.length}</span>
        <ExampleTag />
      </div>
      <div style={{ position: "absolute", top: 330, width: W, textAlign: "center", fontFamily: FONT_HEAD, fontWeight: 700, fontSize: titleSize, letterSpacing: -4, color: C.ink, transform: `scale(${0.6 + 0.4 * name})`, opacity: name, whiteSpace: "nowrap" }}>{tp.p.type}</div>
      <div style={{ position: "absolute", top: 540, left: SAFE.side + 20, right: SAFE.side + 120 }}>
        {tp.bubbles.map((b, k) => (
          <Bubble key={k} text={b} mine delay={6 + k * 5} size={46} />
        ))}
        {tp.time ? <div style={{ textAlign: "right", fontSize: 30, fontWeight: 800, color: C.muted, marginTop: -6, opacity: fade(frame, 10, 14) }}>{tp.time}</div> : null}
      </div>
      <div style={{ position: "absolute", top: 770, left: SAFE.side }}>
        <Chip text={tp.chip} note={tp.note} delay={18} />
      </div>
      <div style={{ position: "absolute", top: 950, left: SAFE.side - 10 }}>
        <Stamp text={good ? "선물 명단 등재" : "석탄 배송 확정"} delay={STAMP_AT} size={330} color={color} rotate={-12} />
      </div>
      <div style={{ position: "absolute", top: 960, left: SAFE.side + 350, right: SAFE.side + 60, opacity: fade(frame, STAMP_AT + 6, STAMP_AT + 12) }}>
        <div style={{ fontSize: 40, fontWeight: 900, color }}>{verdictWord(tp.p)}</div>
        <div style={{ display: "flex", alignItems: "baseline", gap: 8 }}>
          <span style={{ fontSize: 96, fontWeight: 900, letterSpacing: -4, lineHeight: 1.05 }}>{tp.p.score}</span>
          <span style={{ fontSize: 34, fontWeight: 800, color: C.muted }}>점</span>
        </div>
        <div style={{ display: "inline-block", background: C.ink, color: "#fff", borderRadius: 10, padding: "4px 12px", fontSize: 27, fontWeight: 900, letterSpacing: -1, whiteSpace: "nowrap" }}>{rankLabel(tp.p)}</div>
      </div>
      <div style={{ position: "absolute", top: 1285, left: SAFE.side, right: SAFE.rightRail, textAlign: "center", fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 48, lineHeight: 1.1, color, letterSpacing: -1.5, opacity: fade(frame, STAMP_AT + 14, STAMP_AT + 20), wordBreak: "keep-all" }}>
        산타: {typeLine(tp.p)}
      </div>
    </Shake>
  );
};

export const GroupTypes: React.FC<ReelProps> = ({ guides, teaser }) => {
  const t = linearTiming({ durationInFrames: T });
  return (
    <Paper guides={guides} teaser={teaser}>
      <TransitionSeries>
        <TransitionSeries.Sequence durationInFrames={D[0]}>
          <Hook />
        </TransitionSeries.Sequence>
        {TYPES.map((tp, i) => (
          <React.Fragment key={tp.p.type}>
            <TransitionSeries.Transition presentation={slide({ direction: i % 2 ? "from-left" : "from-right" })} timing={t} />
            <TransitionSeries.Sequence durationInFrames={SCENE}>
              <AbsoluteFill>
                <TypeScene tp={tp} i={i} />
              </AbsoluteFill>
            </TransitionSeries.Sequence>
          </React.Fragment>
        ))}
        <TransitionSeries.Transition presentation={wipe({ direction: "from-left" })} timing={t} />
        <TransitionSeries.Sequence durationInFrames={D[D.length - 1]}>
          <EndCard headline={["너는 어느 유형?", "댓글로 자수해"]} size={118} teaser={teaser} />
        </TransitionSeries.Sequence>
      </TransitionSeries>
      <Sfx at={0} name="thud" volume={0.6} />
      {TYPES.map((_, i) => (
        <Sfx key={`h${i}`} at={2 + i * 4} name="pop" volume={0.4} />
      ))}
      <Sfx at={12} name="thud" volume={0.9} />
      {starts.slice(1).map((s, i) => (
        <Sfx key={`w${i}`} at={s - 2} name="whoosh" volume={0.55} />
      ))}
      {TYPES.map((tp, i) => (
        <React.Fragment key={`s${i}`}>
          <Sfx at={starts[i + 1] + 6} name="pop" volume={0.4} />
          <Sfx at={starts[i + 1] + 18} name="pop" volume={0.55} />
          <Sfx at={starts[i + 1] + STAMP_AT} name="thud" volume={0.95} />
          {gift(tp.p) ? <Sfx at={starts[i + 1] + STAMP_AT + 2} name="ding" volume={0.35} /> : <Sfx at={starts[i + 1] + STAMP_AT + 4} name="fail" volume={0.4} />}
        </React.Fragment>
      ))}
      <Sfx at={starts[starts.length - 1] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
