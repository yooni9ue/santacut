import React from "react";
import { Composition, Still } from "remotion";
import { FPS, H, W } from "./brand";
import { GridCover } from "./GridCover";
import { COAL_FRAMES, CoalVsGift } from "./reels/CoalVsGift";
import { Countdown, COUNTDOWN_FRAMES } from "./reels/Countdown";
import { SANTA_READ_FRAMES, SantaReadGroupchat } from "./reels/SantaReadGroupchat";
import { SUMMON_FRAMES, SummonFriends } from "./reels/SummonFriends";

// 컴포지션 id = 파일 slug. renders/<id>.mp4 로 나간다.
// -teaser: Day-0 관문(D1~D5) 통과 전에 올리는 판. 링크·DM 안내 없이 예고 문구만 나온다.
const reels = [
  { id: "r1-santa-read-groupchat", component: SantaReadGroupchat, frames: SANTA_READ_FRAMES },
  { id: "r2-coal-vs-gift", component: CoalVsGift, frames: COAL_FRAMES },
  { id: "r3-summon-friends", component: SummonFriends, frames: SUMMON_FRAMES },
] as const;

export const Root: React.FC = () => (
  <>
    {reels.map((r) => (
      <React.Fragment key={r.id}>
        <Composition id={r.id} component={r.component} durationInFrames={r.frames} fps={FPS} width={W} height={H} defaultProps={{ guides: false, teaser: false }} />
        <Composition id={`${r.id}-teaser`} component={r.component} durationInFrames={r.frames} fps={FPS} width={W} height={H} defaultProps={{ guides: false, teaser: true }} />
      </React.Fragment>
    ))}
    <Composition id="r4-countdown-d7" component={Countdown} durationInFrames={COUNTDOWN_FRAMES} fps={FPS} width={W} height={H} defaultProps={{ guides: false, teaser: false, daysLeft: 7 }} />
    <Composition id="r4-countdown-d7-teaser" component={Countdown} durationInFrames={COUNTDOWN_FRAMES} fps={FPS} width={W} height={H} defaultProps={{ guides: false, teaser: true, daysLeft: 7 }} />
    <Composition id="r4-countdown-d3" component={Countdown} durationInFrames={COUNTDOWN_FRAMES} fps={FPS} width={W} height={H} defaultProps={{ guides: false, teaser: false, daysLeft: 3 }} />
    <Composition id="r4-countdown-dday" component={Countdown} durationInFrames={COUNTDOWN_FRAMES} fps={FPS} width={W} height={H} defaultProps={{ guides: false, teaser: false, daysLeft: 0 }} />
    <Still id="grid-cover" component={GridCover} width={1080} height={1350} />
  </>
);
