import React from "react";
import { AbsoluteFill } from "remotion";
import { C, FONT_BODY, FONT_HEAD } from "./brand";
import { Logo, Santa, Stamp } from "./components";

// 프로필 그리드용 4:5 정지 커버(1080x1350). 고정 게시물 위에 둔다.
export const GridCover: React.FC = () => (
  <AbsoluteFill style={{ background: C.paper, fontFamily: FONT_BODY, color: C.ink }}>
    <div style={{ position: "absolute", top: 90, left: 90 }}>
      <Logo size={64} />
    </div>
    <div style={{ position: "absolute", top: 98, right: 90, fontSize: 30, fontWeight: 800, color: C.muted }}>CHRISTMAS, 2026</div>
    <div style={{ position: "absolute", top: 240, left: 90, right: 90, fontFamily: FONT_HEAD, fontWeight: 700, fontSize: 150, lineHeight: 1.04, letterSpacing: -4 }}>
      너 올해
      <br />
      <span style={{ color: C.red }}>착한 아이</span>
      <br />
      가능?
    </div>
    <div style={{ position: "absolute", top: 770, left: 70 }}>
      <Santa width={600} />
    </div>
    <Stamp text="65점 컷" sub="SANTA CUT" delay={-30} size={290} style={{ position: "absolute", right: 90, top: 820 }} />
    <div style={{ position: "absolute", bottom: 70, left: 90, right: 90, fontSize: 32, fontWeight: 700, color: "#555" }}>카톡 대화 올리면 산타가 착한 아이·나쁜 아이 판정 · 재미용 · 12/25 0시 마감</div>
  </AbsoluteFill>
);
