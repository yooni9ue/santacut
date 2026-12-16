import { bundle } from "@remotion/bundler";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

export const root = join(dirname(fileURLToPath(import.meta.url)), "..");

// 릴스별 커버 프레임(훅 자막이 다 박힌 시점)과 QA 키 프레임. 티저는 엔드 카드만 다르다.
const base = [
  { id: "r1-santa-read-groupchat", cover: 40, qa: [0, 8, 20, 50, 110, 150, 200, 270, 330, 350, 380, 420, 450, 480, 540] },
  { id: "r2-coal-vs-gift", cover: 40, qa: [0, 8, 12, 20, 90, 170, 230, 290, 360, 420, 480, 510, 560, 590] },
  { id: "r3-summon-friends", cover: 40, qa: [0, 8, 30, 120, 170, 190, 215, 260, 300, 330, 380, 420, 450, 510] },
  { id: "r4-countdown-d7", cover: 40, qa: [0, 8, 30, 80, 120, 150, 180, 230, 270, 330, 380, 420, 470, 495] },
  // 2차 묶음
  { id: "r5-habit-top3", crf: 23, cover: 40, qa: [0, 8, 40, 110, 215, 320, 395, 455, 530, 575] },
  { id: "r6-group-types", crf: 23, cover: 40, qa: [0, 8, 40, 120, 216, 312, 408, 504, 590, 635] },
  { id: "r7-thanks-counter", crf: 23, cover: 40, qa: [0, 8, 40, 110, 155, 200, 295, 330, 405, 490, 535] },
  { id: "r8-one-point", crf: 23, cover: 40, qa: [0, 8, 40, 90, 120, 165, 226, 306, 416, 486, 531] },
  { id: "r9-santa-delivery", crf: 23, cover: 40, qa: [0, 8, 40, 90, 160, 200, 270, 330, 400, 445] },
  // 3차(2026-12-16)
  { id: "r12-share-link", crf: 23, cover: 40, qa: [0, 8, 40, 110, 170, 230, 300, 360, 420, 470] },
];
// 카운트다운 변형: 12/21 D-3, 12/24 D-DAY(본편만).
const variants = [
  { id: "r4-countdown-d3", cover: 40, qa: [0, 40] },
  { id: "r4-countdown-dday", cover: 40, qa: [0, 40, 460] },
];
export const reels = [...base.flatMap((r) => [r, { id: `${r.id}-teaser`, cover: r.cover, qa: [r.qa[r.qa.length - 1]] }]), ...variants];

export const makeBundle = () => bundle({ entryPoint: join(root, "src", "index.ts"), publicDir: join(root, "public") });
