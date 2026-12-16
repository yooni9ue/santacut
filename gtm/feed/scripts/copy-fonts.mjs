// 폰트를 public/fonts로 복사한다(복사본은 git에 넣지 않는다).
// Gaegu(OFL): 프론트엔드 브랜드 제목 폰트. Noto Sans KR(OFL): 결과 화면 카드 글꼴. Pretendard(OFL): 본문 한글 폰트(npm 패키지).
import { copyFileSync, mkdirSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const out = join(root, "public", "fonts");
mkdirSync(out, { recursive: true });

const frontendFonts = join(root, "..", "..", "frontend", "public", "fonts");
const pretendard = join(root, "node_modules", "pretendard", "dist", "web", "static", "woff2");

const files = [
  [join(frontendFonts, "Gaegu-Bold.ttf"), "Gaegu-Bold.ttf"],
  [join(frontendFonts, "Gaegu-OFL.txt"), "Gaegu-OFL.txt"],
  [join(frontendFonts, "NotoSansKR-Variable.woff2"), "NotoSansKR-Variable.woff2"],
  [join(frontendFonts, "NotoSansKR-OFL.txt"), "NotoSansKR-OFL.txt"],
  [join(pretendard, "Pretendard-Bold.woff2"), "Pretendard-Bold.woff2"],
  [join(pretendard, "Pretendard-ExtraBold.woff2"), "Pretendard-ExtraBold.woff2"],
  [join(pretendard, "Pretendard-Black.woff2"), "Pretendard-Black.woff2"],
  [join(pretendard, "Pretendard-SemiBold.woff2"), "Pretendard-SemiBold.woff2"],
  [join(root, "node_modules", "pretendard", "dist", "LICENSE.txt"), "Pretendard-OFL.txt"],
];
for (const [src, name] of files) {
  copyFileSync(src, join(out, name));
}
console.log(`fonts -> ${out}`);
