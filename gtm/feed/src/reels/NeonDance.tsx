import React from "react";
import { AbsoluteFill, useCurrentFrame } from "remotion";
import { C, ensureFonts, FONT_BODY, FONT_HEAD } from "../brand";
import { Dancer } from "../DanceCharacter";
import motion from "../../../../frontend/src/components/flow/neon-motion.json";

export const NEON_DANCE_FRAMES = motion[0].length;

// 30fps source motion is reused without speeding up, trimming, or a new choreography.
export const NeonDance: React.FC = () => {
  ensureFonts();
  const frame = useCurrentFrame();
  const index = frame % motion[0].length;
  const rudolphOpacity = Math.max(0, Math.min(1, (index - 33) / 6));
  return <AbsoluteFill style={{ background: C.paper, color: C.ink, fontFamily: FONT_BODY }}>
    <div style={{ position: "absolute", top: 225, left: 90, fontSize: 38, fontWeight: 900 }}>
      산타<span style={{ color: C.red }}>컷✳</span>
    </div>
    <div style={{ position: "absolute", top: 300, width: "100%", textAlign: "center", fontFamily: FONT_HEAD, fontSize: 100, fontWeight: 700, lineHeight: 1.1 }}>
      <div>심사는 누가 봐?</div>
      <div style={{ color: C.red, fontSize: 120, marginTop: 12 }}>일단 춤부터.</div>
    </div>
    <svg viewBox="0 -230 570 540" fill="none" style={{ position: "absolute", top: 620, left: 60, width: 930, height: 881 }}>
      <Dancer pose={motion[1][index]} rudolph opacity={rudolphOpacity} />
      <Dancer pose={motion[0][index]} />
    </svg>
    <div style={{ position: "absolute", top: 1480, width: "100%", textAlign: "center", fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 47 }}>
      심사는 맡겨놓고 둘이 이러는 중.
    </div>
    <div style={{ position: "absolute", top: 1560, width: "100%", textAlign: "center", fontSize: 27, color: C.muted }}>
      산타컷 · 재미로 보는 크리스마스 심사
    </div>
  </AbsoluteFill>;
};
