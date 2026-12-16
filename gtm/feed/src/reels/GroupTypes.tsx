import React from "react";
import { AbsoluteFill, interpolate, useCurrentFrame } from "remotion";
import { linearTiming, TransitionSeries } from "@remotion/transitions";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { Bubble, clamp, EndCard, ExampleTag, fade, HookBg, Paper, PunchIn, ReelProps, Sfx, Shake, Slam, T, timeline, usePop } from "../components";
import { PillStamp } from "../JudgmentUI";

// R6. POV 몽타주: 산타 판정 유형 7종(심판 덱 판정 카드의 `type_title`).
// 유형 이름·판정 기준·한 줄은 서버 값이다(backend JudgmentType.kt: 앞 규칙부터 맞는 첫 유형, 한 줄은 화면이 쓰는 매운맛).
// 착한 아이면 착한 아이 한 줄, 나쁜 아이면 나쁜 아이 한 줄을 쓴다. 말풍선·점수·순위는 지어낸 예시이고,
// 점수·순위는 R1~R9와 같은 순위 계산(참가자 400명) 안의 숫자다(도토리·R1 화자·귤·민트·나·감자·땅콩).
type TypeCard = { type: string; rule: string; bubbles: string[]; time?: string; score: string; rank: string; line: string; good: boolean };
export const TYPES: TypeCard[] = [
  { type: "총대 메는 애", rule: "방에서 대화 먼저 연 횟수 1위", bubbles: ["연말 모임 날짜 정하자", "투표 올림 다들 눌러"], score: "82.10", rank: "참가자 400명 중 12등", line: "아무도 안 열면 내가 연다, 단톡방 셔터맨", good: true },
  { type: "칼답 요정", rule: "방에서 답장 속도 1위", bubbles: ["ㅇㅇ", "ㄱㄱ 바로 감"], score: "72.40", rank: "참가자 400명 중 97등", line: "읽자마자 답장, 손가락에 알림 달린 사람", good: true },
  { type: "단톡방 확성기", rule: "방에서 말풍선 수 1위", bubbles: ["ㄹㅇㅋㅋ", "ㄹㅇㅋㅋ", "ㄹㅇㅋㅋㅋ"], score: "47.80", rank: "참가자 400명 중 330등", line: "알림 폭탄 제조기, 무음 설정 1순위", good: false },
  { type: "새벽 감성 올빼미", rule: "새벽 0~5시 말풍선 20% 이상", bubbles: ["자?", "아 다들 자는구나"], time: "새벽 3:12", score: "52.70", rank: "참가자 400명 중 268등", line: "남들 꿈꿀 때 혼자 단톡방 야근", good: false },
  { type: "물음표 살포기", rule: "물음표 말풍선 30% 이상", bubbles: ["이거 언제였지?", "어디서 만나?", "몇 시?"], score: "41.30", rank: "참가자 400명 중 352등", line: "물음표 난사, 검색창보다 단톡방이 먼저", good: false },
  { type: "눈팅 장인", rule: "말풍선 지분이 한 사람 몫의 절반 아래", bubbles: ["ㅇ"], score: "58.20", rank: "참가자 400명 중 203등", line: "숫자 1은 지워도 대답은 안 지우는 사람", good: false },
  { type: "무난한 모범생", rule: "위 어디에도 안 걸리면", bubbles: ["좋아 그날 갈게"], score: "65.10", rank: "참가자 400명 중 133등", line: "선 넘는 법이 없는 단톡방 교과서", good: true },
];
const SCENE = 80;
const D = [60, ...TYPES.map(() => SCENE), 110];
const { starts, total } = timeline(D);
export const GROUP_TYPES_FRAMES = total;
const STAMP_AT = 26;
const GREEN = "#2f6b4f";

const Hook: React.FC = () => {
  const frame = useCurrentFrame();
  return (
    <HookBg color={GREEN}>
      <Shake at={[12]} power={20}>
        <PunchIn>
          <Slam lines={[["단톡방"], ["산타", "판정"], ["유형", "7종"]]} red={[2]} top={300} size={150} delay={-14} gap={5} ink="#fff" accent={C.gold} />
          <div style={{ position: "absolute", top: 860, left: SAFE.side - 20, right: SAFE.side - 20, display: "flex", flexWrap: "wrap", justifyContent: "center", gap: 18 }}>
            {TYPES.map((tp, i) => {
              const p = interpolate(frame - (2 + i * 4), [0, 6, 9], [0, 1.15, 1], clamp);
              return (
                <span key={tp.type} style={{ display: "inline-block", background: "#fff", color: C.ink, border: `5px solid ${C.ink}`, borderRadius: 999, padding: "10px 28px", fontSize: 40, fontWeight: 900, letterSpacing: -1.5, transform: `scale(${p}) rotate(${i % 2 ? 4 : -4}deg)`, boxShadow: `6px 8px 0 ${C.ink}` }}>
                  {tp.type}
                </span>
              );
            })}
          </div>
          <div style={{ position: "absolute", top: 1310, width: W, textAlign: "center", fontSize: 40, fontWeight: 800, color: "#e9f2ec", opacity: fade(frame, 20, 28) }}>너는 어디에 걸릴까</div>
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
    <Shake at={[STAMP_AT]} power={16}>
      <div style={{ position: "absolute", top: 270, left: SAFE.side, right: SAFE.side, display: "flex", justifyContent: "space-between", alignItems: "center" }}>
        <span style={{ fontSize: 36, fontWeight: 900, color: C.muted }}>산타 판정 유형 {i + 1}/{TYPES.length}</span>
        <ExampleTag />
      </div>
      <div style={{ position: "absolute", top: 330, width: W, textAlign: "center", fontFamily: FONT_HEAD, fontWeight: 700, fontSize: tp.type.length > 6 ? 116 : 136, letterSpacing: -4, color: C.ink, transform: `scale(${0.6 + 0.4 * name})`, opacity: name, whiteSpace: "nowrap" }}>{tp.type}</div>
      <div style={{ position: "absolute", top: 510, width: W, display: "flex", justifyContent: "center", opacity: fade(frame, 8, 14) }}>
        <span style={{ background: C.surface, border: `3px solid ${C.line}`, borderRadius: 999, padding: "8px 26px", fontSize: 34, fontWeight: 800, color: "#3c3c37" }}>판정 기준: {tp.rule}</span>
      </div>
      <div style={{ position: "absolute", top: 610, left: SAFE.side + 20, right: SAFE.side + 120 }}>
        {tp.bubbles.map((b, k) => (
          <Bubble key={k} text={b} mine delay={10 + k * 4} size={44} />
        ))}
        {tp.time ? <div style={{ textAlign: "right", fontSize: 30, fontWeight: 800, color: C.muted, marginTop: -6, opacity: fade(frame, 14, 18) }}>{tp.time}</div> : null}
      </div>
      <div style={{ position: "absolute", top: 1000, left: SAFE.side, right: SAFE.side + 60, display: "flex", alignItems: "center", gap: 28 }}>
        <PillStamp gift={tp.good} delay={STAMP_AT} size={46} rotate={-6} />
        <div style={{ opacity: fade(frame, STAMP_AT + 4, STAMP_AT + 10) }}>
          <div style={{ display: "flex", alignItems: "baseline", gap: 8 }}>
            <span style={{ fontSize: 40, fontWeight: 900, color }}>{tp.good ? "착한 아이" : "나쁜 아이"}</span>
            <span style={{ fontSize: 64, fontWeight: 900, letterSpacing: -3, lineHeight: 1.05 }}>{tp.score}</span>
          </div>
          <div style={{ fontSize: 30, fontWeight: 800, color: C.muted, whiteSpace: "nowrap" }}>{tp.rank}</div>
        </div>
      </div>
      <div style={{ position: "absolute", top: 1250, left: SAFE.side - 30, right: SAFE.side - 30, textAlign: "center", fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 48, color, letterSpacing: -1.5, opacity: fade(frame, STAMP_AT + 12, STAMP_AT + 18), whiteSpace: "nowrap" }}>
        {tp.line}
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
          <Sfx at={starts[i + 1] + 10} name="pop" volume={0.55} />
          <Sfx at={starts[i + 1] + STAMP_AT} name="thud" volume={0.95} />
          {tp.good ? <Sfx at={starts[i + 1] + STAMP_AT + 2} name="ding" volume={0.35} /> : <Sfx at={starts[i + 1] + STAMP_AT + 4} name="fail" volume={0.4} />}
        </React.Fragment>
      ))}
      <Sfx at={starts[starts.length - 1] + 10} name="pop" volume={0.6} />
    </Paper>
  );
};
