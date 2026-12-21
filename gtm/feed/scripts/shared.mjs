import { bundle } from "@remotion/bundler";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

export const root = join(dirname(fileURLToPath(import.meta.url)), "..");

// 릴스별 커버 프레임(훅 자막이 다 박힌 시점)과 QA 키 프레임. 2026-12-21 묶음(R12~R14)은 티저 판이 없다(관문 뒤 게시).
export const reels = [
  // 덱 장면(160~360): 대기 180 → 착한 짓 1위 215 → 2위 250 → 나쁜 짓 1위 285 → 2위 315 → 산타의 판정 345
  { id: "r12-deadline-d3", crf: 25, cover: 40, qa: [0, 8, 40, 100, 140, 180, 215, 250, 285, 315, 345, 400, 470, 530] },
  { id: "r12-deadline-dday", crf: 25, cover: 40, qa: [0, 40, 530] },
  // 착한 짓(50~190): 이유 짚기 90, 2위 140 / 나쁜 짓(180~320): 이유 짚기 220, 2위 270 / 판정 330, 나머지 덱 362~420
  { id: "r13-evidence-cards", crf: 25, cover: 40, qa: [0, 8, 40, 65, 90, 140, 195, 220, 270, 330, 362, 371, 380, 389, 398, 407, 420, 470, 540, 600] },
  { id: "r14-poster-share", crf: 25, cover: 40, qa: [0, 8, 40, 70, 100, 140, 180, 200, 240, 270, 290, 300, 340, 380, 420, 470, 520] },
];

export const makeBundle = () => bundle({ entryPoint: join(root, "src", "index.ts"), publicDir: join(root, "public") });
