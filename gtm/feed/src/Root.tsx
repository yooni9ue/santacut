import React from "react";
import { Composition, Still } from "remotion";
import { FPS, H, W } from "./brand";
import { GridCover } from "./GridCover";
import { COAL_FRAMES, CoalVsGift } from "./reels/CoalVsGift";
import { Countdown, COUNTDOWN_FRAMES } from "./reels/Countdown";
import { SANTA_READ_FRAMES, SantaReadGroupchat } from "./reels/SantaReadGroupchat";
import { SUMMON_FRAMES, SummonFriends } from "./reels/SummonFriends";

// 컴포지션 id = 파일 slug. renders/<id>.mp4 로 나간다.
export const Root: React.FC = () => (
  <>
    <Composition id="r1-santa-read-groupchat" component={SantaReadGroupchat} durationInFrames={SANTA_READ_FRAMES} fps={FPS} width={W} height={H} defaultProps={{ guides: false }} />
    <Composition id="r2-coal-vs-gift" component={CoalVsGift} durationInFrames={COAL_FRAMES} fps={FPS} width={W} height={H} defaultProps={{ guides: false, showRank: true }} />
    <Composition id="r2-coal-vs-gift-norank" component={CoalVsGift} durationInFrames={COAL_FRAMES} fps={FPS} width={W} height={H} defaultProps={{ guides: false, showRank: false }} />
    <Composition id="r3-summon-friends" component={SummonFriends} durationInFrames={SUMMON_FRAMES} fps={FPS} width={W} height={H} defaultProps={{ guides: false }} />
    <Composition id="r4-countdown-d7" component={Countdown} durationInFrames={COUNTDOWN_FRAMES} fps={FPS} width={W} height={H} defaultProps={{ guides: false, daysLeft: 7 }} />
    <Still id="grid-cover" component={GridCover} width={1080} height={1350} />
  </>
);
