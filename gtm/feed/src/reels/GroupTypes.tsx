import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, Bubble, Chip, clamp, EndCard, ExampleTag, fade, HookBg, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, Stamp, T, timeline, usePop } from "../components";

// R6. POV 몽타주: 단톡방 유형별 산타 판정.
// 칩 글자·비교 문구는 scripts/chips.mjs(서버 규칙)가 낸 값이다.
// 유형은 재미로 붙인 별명이다(제품의 산타 유형 10가지와 다름). 도장·구간·구간 문구·칩 형식은 서버 값(GiftGrade.kt, facts.json)을 쓴다.
// 점수·순위는 R1~R4와 같은 순위 계산(참가자 약 400명) 안의 숫자로 맞췄다.
type TypeCard = { type: string; bubbles: string[]; time?: string; chip: string; note: string; stamp: string; grade: string; score: string; rank: string; line: string; good: boolean };
export const TYPES: TypeCard[] = [
  { type: "총무형", bubbles: ["1인당 23,500원", "입금 부탁해"], chip: "'부탁' 33번", note: "내 최다 입버릇", stamp: "선물 실었다", grade: "썰매 탑승 완료", score: "81.40", rank: "전국 16등 · 상위 4%", line: "단톡방 살림 혼자 다 함", good: true },
  { type: "읽씹형", bubbles: ["ㅇ"], chip: "올해 말풍선 38개", note: "하위 7%급", stamp: "산타 읽씹", grade: "명단에 없음", score: "51.30", rank: "전국 279등 · 상위 70%", line: "읽씹하더니 산타한테 읽씹당함", good: false },
  { type: "새벽형", bubbles: ["자?", "아 다들 자는구나"], time: "새벽 3:12", chip: "새벽 출몰률 41%", note: "상위 1%급", stamp: "아깝다 진짜", grade: "굴뚝 앞 유턴", score: "61.20", rank: "전국 160등 · 상위 40%", line: "새벽 3시 '자?'만 아니었어도", good: false },
  { type: "리액션봇", bubbles: ["ㄹㅇㅋㅋ", "ㄹㅇㅋㅋ", "ㄹㅇㅋㅋㅋ"], chip: "'ㄹㅇㅋㅋ' 212번", note: "내 최다 입버릇", stamp: "겨우 실었다", grade: "굴뚝에 걸쳐서 통과", score: "67.80", rank: "전국 118등 · 상위 30%", line: "ㄹㅇㅋㅋ로 1년 버팀", good: true },
  { type: "칭찬 장인", bubbles: ["와 이거 너무 잘했다", "역시 우리 ○○ 최고"], chip: "따뜻한 말 11번에 1번", note: "상위 1%급", stamp: "산타 최애", grade: "굴뚝 프리패스", score: "93.60", rank: "전국 3등 · 상위 1%", line: "산타가 문 열어둠", good: true },
];
const SCENE = 106;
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
          <Slam lines={[["단톡방"], ["유형별"], ["산타", "판정"]]} red={[2]} top={320} size={150} delay={-14} gap={5} ink="#fff" accent={C.gold} />
          <div style={{ position: "absolute", top: 920, left: SAFE.side, right: SAFE.side, display: "flex", flexWrap: "wrap", justifyContent: "center", gap: 22 }}>
            {TYPES.map((tp, i) => {
              const p = interpolate(frame - (2 + i * 4), [0, 6, 9], [0, 1.15, 1], clamp);
              return (
                <span key={tp.type} style={{ display: "inline-block", background: "#fff", color: C.ink, border: `5px solid ${C.ink}`, borderRadius: 999, padding: "12px 34px", fontSize: 50, fontWeight: 900, letterSpacing: -1.5, transform: `scale(${p}) rotate(${i % 2 ? 4 : -4}deg)`, boxShadow: `6px 8px 0 ${C.ink}` }}>
                  {tp.type}
                </span>
              );
            })}
          </div>
          <div style={{ position: "absolute", top: 1260, width: W, textAlign: "center", fontSize: 40, fontWeight: 800, color: "#e9f2ec", opacity: fade(frame, 20, 28) }}>너는 어디에 걸릴까</div>
        </PunchIn>
      </Shake>
    </HookBg>
  );
};

const TypeScene: React.FC<{ tp: TypeCard; i: number }> = ({ tp, i }) => {
  const frame = useCurrentFrame();
  const name = usePop(0, 11);
  const color = tp.good ? C.red : C.coal;
  return (
    <Shake at={[STAMP_AT]} power={18}>
      <div style={{ position: "absolute", top: 270, left: SAFE.side, right: SAFE.side, display: "flex", justifyContent: "space-between", alignItems: "center" }}>
        <span style={{ fontSize: 36, fontWeight: 900, color: C.muted }}>POV: 산타 판정 {i + 1}/{TYPES.length}</span>
        <ExampleTag />
      </div>
      <div style={{ position: "absolute", top: 330, width: W, textAlign: "center", fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 150, letterSpacing: -5, color: C.ink, transform: `scale(${0.6 + 0.4 * name})`, opacity: name }}>{tp.type}</div>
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
        <Stamp text={tp.stamp} delay={STAMP_AT} size={330} color={color} rotate={-12} />
      </div>
      <div style={{ position: "absolute", top: 960, left: SAFE.side + 350, right: SAFE.side + 60, opacity: fade(frame, STAMP_AT + 6, STAMP_AT + 12) }}>
        <div style={{ fontSize: 36, fontWeight: 900, color }}>{tp.grade}</div>
        <div style={{ display: "flex", alignItems: "baseline", gap: 8 }}>
          <span style={{ fontSize: 96, fontWeight: 900, letterSpacing: -4, lineHeight: 1.05 }}>{tp.score}</span>
          <span style={{ fontSize: 34, fontWeight: 800, color: C.muted }}>점</span>
        </div>
        <div style={{ display: "inline-block", background: C.ink, color: "#fff", borderRadius: 10, padding: "4px 14px", fontSize: 32, fontWeight: 900, letterSpacing: -1, whiteSpace: "nowrap" }}>{tp.rank}</div>
      </div>
      <div style={{ position: "absolute", top: 1310, left: SAFE.side, right: SAFE.side, textAlign: "center", fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 54, color, letterSpacing: -1.5, opacity: fade(frame, STAMP_AT + 14, STAMP_AT + 20), whiteSpace: "nowrap" }}>
        {tp.line.startsWith("산타") ? tp.line : `산타: ${tp.line}`}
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
          <React.Fragment key={tp.type}>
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
          {tp.good ? <Sfx at={starts[i + 1] + STAMP_AT + 2} name="ding" volume={0.35} /> : <Sfx at={starts[i + 1] + STAMP_AT + 4} name="fail" volume={0.4} />}
        </React.Fragment>
      ))}
      <Sfx at={starts[starts.length - 1] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
