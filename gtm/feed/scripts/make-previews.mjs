// GitHub은 저장소 안 MP4를 페이지에서 재생하지 않는다.
// 그래서 본편마다 작은 GIF 미리보기(216px, 6fps)를 previews/에 만들고,
// renders/README.md 갤러리를 다시 쓴다. 렌더를 바꾼 뒤 `npm run previews`로 돌린다.
import { execFileSync } from "node:child_process";
import { mkdirSync, statSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const ffmpeg = process.env.FFMPEG_PATH || join(root, "node_modules", "@remotion", "compositor-win32-x64-msvc", process.platform === "win32" ? "ffmpeg.exe" : "ffmpeg");
const only = process.argv[2]; // Optional slug substring: dance regenerates only R10/R11 GIFs.

// 게시 순서. 제목과 게시 슬롯은 posts/*.md와 맞춘다.
const REELS = [
  ["r12-deadline-d3", "R12. 마감 D-3, 산타 판결문 아직 안 받음?", "12/21(월) 21:00", "r12-deadline-d3"],
  ["r13-evidence-cards", "R13. 산타 판결 증거 공개: 착한 짓·나쁜 짓, 이유까지", "12/22(화) 21:00", "r13-evidence-cards"],
  ["r14-poster-share", "R14. 단톡방에 판정서 올림", "12/23(수) 21:00 · 12/24 18:00 스토리", "r14-poster-share"],
  ["r12-deadline-dday", "R12. 마감 D-DAY, 오늘 밤 0시 컷 닫힘", "12/24(목) 12:00 · 22:30 스토리", "r12-deadline-d3"],
  ["r10-arrest-dance", "R10. 산타·루돌프 체포하겠어", "게시일 미정 · 무음", "r10-arrest-dance"],
  ["r11-neon-dance", "R11. 산타·루돌프 니욘앤비욘", "게시일 미정 · 무음", "r11-neon-dance"],
];

mkdirSync(join(root, "previews"), { recursive: true });
const rows = [];
for (const [slug, title, slot, sheet] of REELS) {
  const src = join(root, "renders", `${slug}.mp4`);
  const gif = join(root, "previews", `${slug}.gif`);
  if (!only || slug.includes(only)) execFileSync(ffmpeg, [
    "-v", "error", "-y", "-i", src,
    "-vf", "scale=216:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=48:stats_mode=diff[p];[b][p]paletteuse=dither=bayer:bayer_scale=5:diff_mode=rectangle",
    "-r", "6", "-loop", "0", gif,
  ]);
  const mb = (statSync(src).size / 1e6).toFixed(1);
  rows.push({ slug, title, slot, mb, sheet });
  console.log(`${slug}.gif ${(statSync(gif).size / 1e3).toFixed(0)}KB`);
}

const cell = ({ slug, title, slot, mb, sheet }) =>
  `<td align="center" valign="top" width="33%">` +
  `<a href="${slug}.mp4?raw=1"><img src="../previews/${slug}.gif" width="216" alt="${title}"></a><br>` +
  `<b>${title}</b><br>${slot}<br>` +
  `<a href="${slug}.mp4?raw=1">MP4 받기</a>(${mb}MB) · ` +
  `<a href="${slug}-cover.png">커버</a> · <a href="../posts/${sheet}.md">게시 시트</a></td>`;

const table = [];
for (let i = 0; i < rows.length; i += 3) table.push(`<tr>${rows.slice(i, i + 3).map(cell).join("")}</tr>`);

writeFileSync(join(root, "renders", "README.md"), `<!-- scripts/make-previews.mjs가 만든다. 직접 고치지 말고 스크립트를 고친 뒤 \`npm run previews\`를 돌린다. -->
# 피드 릴스 렌더

게시 순서대로 놓았다. 움직이는 그림은 작은 미리보기(GIF, 소리 없음)이고, 누르거나 「MP4 받기」를 누르면 원본(1080×1920)을 내려받는다. R12~R14는 2026-12-21 지금 심판 덱 기준으로 새로 만든 소리 포함 묶음이고, R10·R11은 인스타에서 음원을 붙이는 무음 원본이다. 예전 R1~R9는 내렸다(\`gtm/feed/README.md\` 「내린 릴스」). GitHub은 저장소 안 MP4를 페이지에서 바로 재생하지 않는다.

<table>
${table.join("\n")}
</table>

- 그리드 고정 게시물 커버: [grid-cover-1080x1350.png](grid-cover-1080x1350.png)
- 캡션·해시태그·관문 조건은 [posts/](../posts/)에 있다.
`);
console.log("renders/README.md 갱신");
