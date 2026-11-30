import React from "react";
import { AbsoluteFill, interpolate, Sequence, useCurrentFrame } from "remotion";
import { C, FONT_HEAD, SAFE, W } from "../brand";
import { BigCaption, Bubble, Chip, Coal, EndCard, ExampleTag, fade, Gift, Paper, ReelProps, SubCaption, TopBrand, usePop, VerdictCard } from "../components";

// R2. 판정 리빌(플레이북 #2): "석탄 당첨됨. 사유: 고마워 0번"
export const COAL_FRAMES = 570; // 19초

const Hook: React.FC = () => {
  const p = usePop(2, 9);
  return (
    <AbsoluteFill>
      <TopBrand />
      <BigCaption lines={["석탄 당첨됨"]} red={[0]} top={340} size={176} delay={-16} />
      <BigCaption lines={["사유: 고마워 0번"]} top={560} size={112} delay={-14} />
      <div style={{ position: "absolute", top: 860, width: W, display: "flex", justifyContent: "center", transform: `scale(${p}) rotate(${(1 - p) * 40}deg)` }}>
        <Coal size={460} />
      </div>
    </AbsoluteFill>
  );
};

const GiftScene: React.FC<{ showRank: boolean }> = ({ showRank }) => {
  const giftP = usePop(30, 10);
  return (
    <AbsoluteFill>
      <TopBrand />
      <BigCaption lines={["같은 단톡방인데"]} top={330} size={116} />
      <div style={{ position: "absolute", top: 540, width: W, display: "flex", justifyContent: "center" }}>
        <VerdictCard kind="good" nickname="도토리" score="82.10" stamp="썰매 탑승" rank={showRank ? "전국 3등 · 상위 12%" : undefined} delivery="12월 25일 새벽 1:07" delay={2} stampDelay={22} />
      </div>
      <div style={{ position: "absolute", top: 1260, right: SAFE.side + 70, transform: `scale(${giftP}) rotate(${(1 - giftP) * -30}deg)` }}>
        <Gift size={200} />
      </div>
    </AbsoluteFill>
  );
};

const CoalScene: React.FC = () => {
  const coalP = usePop(30, 10);
  return (
    <AbsoluteFill>
      <TopBrand />
      <BigCaption lines={["나만 석탄임"]} red={[0]} top={330} size={124} />
      <div style={{ position: "absolute", top: 540, width: W, display: "flex", justifyContent: "center" }}>
        <VerdictCard kind="bad" nickname="나" score="41.30" stamp="석탄 당첨" delivery="12월 31일 새벽 5:48" delay={2} stampDelay={22} />
      </div>
      <div style={{ position: "absolute", top: 1235, left: SAFE.side + 40, transform: `scale(${coalP})` }}>
        <Coal size={190} />
      </div>
      <SubCaption text={"어차피 오늘\n울려고 했음"} top={1290} delay={44} size={54} />
    </AbsoluteFill>
  );
};

const CutCard: React.FC = () => {
  const frame = useCurrentFrame();
  const arrowO = fade(frame, 34, 42);
  return (
    <AbsoluteFill>
      <TopBrand />
      <BigCaption lines={["탈락 사유 카드"]} top={330} size={116} />
      <div style={{ position: "absolute", top: 520, left: SAFE.side, right: SAFE.side, background: "#fff", border: `4px solid ${C.ink}`, borderRadius: 28, padding: "34px 40px 40px", boxShadow: `10px 12px 0 ${C.coal}` }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", fontSize: 26, fontWeight: 800, letterSpacing: 2, color: C.muted }}>
          <span>CUT · 감사품절상</span>
          <ExampleTag />
        </div>
        <div style={{ marginTop: 30, marginRight: 60 }}>
          <Bubble text="그건 ○○이 알아서 해" mine delay={4} size={50} />
        </div>
        <div style={{ textAlign: "right", fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 64, color: C.red, opacity: arrowO, marginTop: 6, letterSpacing: -1 }}>
          ↑ 이 부분 진짜 감동
        </div>
        <div style={{ marginTop: 34, display: "flex", flexDirection: "column", gap: 24 }}>
          <Chip text="'고마워' 0번" delay={56} />
          <Chip text="물음표 살포율" note="남들의 2.4배" delay={66} />
        </div>
      </div>
      <SubCaption text="이름은 ○○로 가려서 나옴" top={1350} delay={80} size={42} color={C.muted} />
    </AbsoluteFill>
  );
};

const tiers = [
  { name: "굴뚝 프리패스", range: "90+" },
  { name: "썰매 탑승 완료", range: "75~89" },
  { name: "굴뚝에 걸쳐서 통과", range: "65~74" },
  { name: "굴뚝 앞 유턴", range: "55~64" },
  { name: "명단에 없음", range: "50~54" },
  { name: "석탄 당첨", range: "~49" },
];

const Cutline: React.FC = () => {
  const frame = useCurrentFrame();
  // 마커가 위에서 아래로 떨어져 마지막 칸(석탄)에 멈춘다.
  const idx = interpolate(frame, [8, 44], [0, 5], { extrapolateLeft: "clamp", extrapolateRight: "clamp" });
  const rowH = 132;
  return (
    <AbsoluteFill>
      <TopBrand />
      <BigCaption lines={["산타컷 6단계"]} top={330} size={116} />
      <div style={{ position: "absolute", top: 540, left: SAFE.side + 30, right: SAFE.side + 60 }}>
        {tiers.map((t, i) => {
          const active = Math.round(idx) === i;
          const isCut = i === 3;
          return (
            <div
              key={t.name}
              style={{
                height: rowH - 16,
                marginBottom: 16,
                borderRadius: 22,
                border: `4px solid ${active ? (i === 5 ? C.coal : C.red) : C.line}`,
                background: active ? (i === 5 ? C.coal : C.red) : "#fff",
                color: active ? "#fff" : C.ink,
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between",
                padding: "0 36px",
                fontSize: 48,
                fontWeight: 900,
                letterSpacing: -1.5,
                borderTop: isCut ? `6px dashed ${C.red}` : undefined,
              }}
            >
              <span>{t.name}</span>
              <span style={{ fontSize: 36, fontWeight: 800, opacity: 0.8 }}>{t.range}</span>
            </div>
          );
        })}
      </div>
    </AbsoluteFill>
  );
};

// showRank=false: 참가자 100명 전(상위 % 미노출 구간)에 쓰는 변형.
export type CoalProps = ReelProps & { showRank: boolean };
export const CoalVsGift: React.FC<CoalProps> = ({ guides, showRank }) => (
  <Paper guides={guides}>
    <Sequence durationInFrames={45}>
      <Hook />
    </Sequence>
    <Sequence from={45} durationInFrames={100}>
      <GiftScene showRank={showRank} />
    </Sequence>
    <Sequence from={145} durationInFrames={115}>
      <CoalScene />
    </Sequence>
    <Sequence from={260} durationInFrames={140}>
      <CutCard />
    </Sequence>
    <Sequence from={400} durationInFrames={80}>
      <Cutline />
    </Sequence>
    <Sequence from={480}>
      <EndCard delay={0} headline={["통과냐 석탄이냐", "너는 어느 칸?"]} />
    </Sequence>
  </Paper>
);
