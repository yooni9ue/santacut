import { bundle } from "@remotion/bundler";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

export const root = join(dirname(fileURLToPath(import.meta.url)), "..");

// 릴스별 커버 프레임(훅 자막이 다 뜬 시점)과 QA 키 프레임.
export const reels = [
  { id: "r1-santa-read-groupchat", cover: 30, qa: [0, 30, 80, 150, 230, 330, 420, 470] },
  { id: "r2-coal-vs-gift", cover: 30, qa: [0, 30, 120, 230, 380, 445, 540] },
  { id: "r2-coal-vs-gift-norank", cover: 30, qa: [120] },
  { id: "r3-summon-friends", cover: 30, qa: [0, 30, 120, 230, 260, 400, 520] },
  { id: "r4-countdown-d7", cover: 30, qa: [0, 30, 150, 250, 330, 430] },
];

export const makeBundle = () =>
  bundle({ entryPoint: join(root, "src", "index.ts"), publicDir: join(root, "public") });
