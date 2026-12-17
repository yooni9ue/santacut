import { bundle } from "@remotion/bundler";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

export const root = join(dirname(fileURLToPath(import.meta.url)), "..");

// 릴스별 커버 프레임(훅 자막이 다 박힌 시점)과 QA 키 프레임. 티저는 엔드 카드만 다르다.
const base = [
  { id: "r1-santa-read-groupchat", crf: 25, cover: 40, qa: [0, 8, 20, 50, 110, 150, 200, 270, 300, 315, 330, 340, 365, 400, 440, 470, 500, 560] },
  { id: "r2-coal-vs-gift", crf: 25, cover: 40, qa: [0, 8, 40, 90, 130, 180, 230, 280, 330, 400, 450, 520, 580] },
  { id: "r3-summon-friends", crf: 25, cover: 40, qa: [0, 8, 40, 90, 150, 200, 260, 320, 360, 390, 450, 500, 560, 620] },
  { id: "r4-countdown-d7", crf: 25, cover: 40, qa: [0, 8, 40, 100, 160, 200, 240, 300, 340, 370, 420, 470, 540, 610] },
  // 2차 묶음
  { id: "r5-nice-naughty-top", crf: 25, cover: 40, qa: [0, 8, 40, 90, 130, 160, 210, 250, 280, 330, 370, 420, 480] },
  { id: "r6-group-types", crf: 25, cover: 40, qa: [0, 8, 40, 100, 170, 250, 320, 390, 460, 540, 600, 660] },
  { id: "r7-thanks-counter", crf: 25, cover: 40, qa: [0, 8, 40, 80, 130, 180, 200, 230, 260, 300, 330, 380, 420, 450, 530] },
  { id: "r8-one-point", crf: 25, cover: 40, qa: [0, 8, 40, 90, 120, 165, 226, 260, 306, 416, 486, 531] },
  { id: "r9-santa-delivery", crf: 25, cover: 40, qa: [0, 8, 40, 90, 160, 200, 250, 300, 330, 380, 420, 440, 500, 550] },
];
// 카운트다운 변형: 12/21 D-3, 12/24 D-DAY(본편만).
const variants = [
  { id: "r4-countdown-d3", crf: 25, cover: 40, qa: [0, 40] },
  { id: "r4-countdown-dday", crf: 25, cover: 40, qa: [0, 40, 300, 560] },
];
export const reels = [...base.flatMap((r) => [r, { id: `${r.id}-teaser`, cover: r.cover, qa: [r.qa[r.qa.length - 1]] }]), ...variants];

export const makeBundle = () => bundle({ entryPoint: join(root, "src", "index.ts"), publicDir: join(root, "public") });
