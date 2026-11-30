import { bundle } from "@remotion/bundler";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

export const root = join(dirname(fileURLToPath(import.meta.url)), "..");

// 릴스별 커버 프레임(훅 자막이 다 박힌 시점)과 QA 키 프레임. 티저는 엔드 카드만 다르다.
const base = [
  { id: "r1-santa-read-groupchat", cover: 40, qa: [0, 8, 20, 50, 55, 110, 150, 200, 260, 330, 400, 445, 480, 500, 560] },
  { id: "r2-coal-vs-gift", cover: 40, qa: [0, 8, 20, 50, 55, 120, 200, 260, 330, 400, 460, 520, 545, 600] },
  { id: "r3-summon-friends", cover: 40, qa: [0, 8, 20, 50, 55, 120, 160, 200, 225, 250, 290, 340, 380, 430] },
  { id: "r4-countdown-d7", cover: 40, qa: [0, 8, 20, 50, 55, 130, 180, 250, 300, 360, 420, 470, 520, 580] },
];
export const reels = base.flatMap((r) => [r, { id: `${r.id}-teaser`, cover: r.cover, qa: [r.qa[r.qa.length - 1]] }]);

export const makeBundle = () => bundle({ entryPoint: join(root, "src", "index.ts"), publicDir: join(root, "public") });
