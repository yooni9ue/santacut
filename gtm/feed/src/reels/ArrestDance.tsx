import React from "react";
import { AbsoluteFill, useCurrentFrame } from "remotion";
import { C, ensureFonts, FONT_BODY, FONT_HEAD } from "../brand";
import { Dancer } from "../DanceCharacter";
import motion from "../../../../frontend/src/components/flow/center-motion.json";

export const ARREST_DANCE_FRAMES = motion.length;

// 30fps source motion is reused without speeding up, trimming, or a new choreography.
export const ArrestDance: React.FC = () => {
  ensureFonts();
  const frame = useCurrentFrame();
  const pose = motion[frame % motion.length];
  return <AbsoluteFill style={{ background: C.paper, color: C.ink, fontFamily: FONT_BODY }}>
    <div style={{ position: "absolute", top: 225, left: 90, fontSize: 38, fontWeight: 900 }}>
      산타<span style={{ color: C.red }}>컷✳</span>
    </div>
    <div style={{ position: "absolute", top: 300, width: "100%", textAlign: "center", fontFamily: FONT_HEAD, fontSize: 100, fontWeight: 700, lineHeight: 1.1 }}>
      <div>착한 척한 죄로</div>
      <div style={{ color: C.red, fontSize: 120, marginTop: 12 }}>체포하겠어.</div>
    </div>
    <svg viewBox="0 -280 570 610" fill="none" style={{ position: "absolute", top: 580, left: 60, width: 930, height: 995 }}>
      <g transform="translate(40 25) scale(.86)">
        <Dancer pose={pose} offsetX={-139} whistle />
        <Dancer pose={pose} offsetX={139} rudolph whistle />
      </g>
    </svg>
    <div style={{ position: "absolute", top: 1480, width: "100%", textAlign: "center", fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 47 }}>
      심사는 맡겨놓고 둘이 이러는 중.
    </div>
    <div style={{ position: "absolute", top: 1560, width: "100%", textAlign: "center", fontSize: 27, color: C.muted }}>
      산타컷 · 재미로 보는 크리스마스 심사
    </div>
  </AbsoluteFill>;
};
