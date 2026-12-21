import React from "react";
import { Composition, Still } from "remotion";
import { FPS, H, W } from "./brand";
import { GridCover } from "./GridCover";
import { ArrestDance, ARREST_DANCE_FRAMES } from "./reels/ArrestDance";
import { NeonDance, NEON_DANCE_FRAMES } from "./reels/NeonDance";
import { Deadline, DEADLINE_FRAMES } from "./reels/Deadline";
import { EVIDENCE_FRAMES, EvidenceCards } from "./reels/EvidenceCards";
import { POSTER_FRAMES, PosterShare } from "./reels/PosterShare";

// 컴포지션 id = 파일 slug. renders/<id>.mp4 로 나간다.
// 2026-12-21 지금 심판 덱 기준으로 새로 만든 묶음(R12~R14). 예전 R1~R9는 내렸다(gtm/feed/README.md 「내린 릴스」).
export const Root: React.FC = () => (
  <>
    <Composition id="r12-deadline-d3" component={Deadline} durationInFrames={DEADLINE_FRAMES} fps={FPS} width={W} height={H} defaultProps={{ guides: false, teaser: false, daysLeft: 3 }} />
    <Composition id="r12-deadline-dday" component={Deadline} durationInFrames={DEADLINE_FRAMES} fps={FPS} width={W} height={H} defaultProps={{ guides: false, teaser: false, daysLeft: 0 }} />
    <Composition id="r13-evidence-cards" component={EvidenceCards} durationInFrames={EVIDENCE_FRAMES} fps={FPS} width={W} height={H} defaultProps={{ guides: false, teaser: false }} />
    <Composition id="r14-poster-share" component={PosterShare} durationInFrames={POSTER_FRAMES} fps={FPS} width={W} height={H} defaultProps={{ guides: false, teaser: false }} />
    <Composition id="r10-arrest-dance" component={ArrestDance} durationInFrames={ARREST_DANCE_FRAMES} fps={FPS} width={W} height={H} />
    <Composition id="r11-neon-dance" component={NeonDance} durationInFrames={NEON_DANCE_FRAMES} fps={FPS} width={W} height={H} />
    <Still id="grid-cover" component={GridCover} width={1080} height={1350} />
  </>
);
