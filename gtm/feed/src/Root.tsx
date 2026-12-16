import React from "react";
import { NeonDance, NEON_DANCE_FRAMES } from "./reels/NeonDance";
import { ArrestDance, ARREST_DANCE_FRAMES } from "./reels/ArrestDance";
import { Composition, Still } from "remotion";
import { FPS, H, W } from "./brand";
import { GridCover } from "./GridCover";
import { COAL_FRAMES, CoalVsGift } from "./reels/CoalVsGift";
import { Countdown, COUNTDOWN_FRAMES } from "./reels/Countdown";
import { SANTA_READ_FRAMES, SantaReadGroupchat } from "./reels/SantaReadGroupchat";
import { SUMMON_FRAMES, SummonFriends } from "./reels/SummonFriends";
import { HABIT_TOP3_FRAMES, HabitTop3 } from "./reels/HabitTop3";
import { GROUP_TYPES_FRAMES, GroupTypes } from "./reels/GroupTypes";
import { THANKS_FRAMES, ThanksCounter } from "./reels/ThanksCounter";
import { ONE_POINT_FRAMES, OnePoint } from "./reels/OnePoint";
import { DELIVERY_FRAMES, SantaDelivery } from "./reels/SantaDelivery";
import { SHARE_LINK_FRAMES, ShareLink } from "./reels/ShareLink";

// 컴포지션 id = 파일 slug. renders/<id>.mp4 로 나간다.
// -teaser: Day-0 관문(D1~D5) 통과 전에 올리는 판. 링크·DM 안내 없이 예고 문구만 나온다.
const reels = [
  { id: "r1-santa-read-groupchat", component: SantaReadGroupchat, frames: SANTA_READ_FRAMES },
  { id: "r2-coal-vs-gift", component: CoalVsGift, frames: COAL_FRAMES },
  { id: "r3-summon-friends", component: SummonFriends, frames: SUMMON_FRAMES },
  // 2차 묶음(R5~R9)
  { id: "r5-habit-top3", component: HabitTop3, frames: HABIT_TOP3_FRAMES },
  { id: "r6-group-types", component: GroupTypes, frames: GROUP_TYPES_FRAMES },
  { id: "r7-thanks-counter", component: ThanksCounter, frames: THANKS_FRAMES },
  { id: "r8-one-point", component: OnePoint, frames: ONE_POINT_FRAMES },
  { id: "r9-santa-delivery", component: SantaDelivery, frames: DELIVERY_FRAMES },
  // 3차(2026-12-16): 공유 링크 루프
  { id: "r12-share-link", component: ShareLink, frames: SHARE_LINK_FRAMES },
] as const;

export const Root: React.FC = () => (
  <>
    <Composition id="r11-neon-dance" component={NeonDance} durationInFrames={NEON_DANCE_FRAMES} fps={FPS} width={W} height={H} />
    <Composition id="r10-arrest-dance" component={ArrestDance} durationInFrames={ARREST_DANCE_FRAMES} fps={FPS} width={W} height={H} />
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
