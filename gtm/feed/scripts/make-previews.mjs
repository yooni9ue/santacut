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
  ["r1-santa-read-groupchat", "R1. 산타가 우리 단톡방 다 읽음", "12/3(목) 12:00"],
  ["r2-coal-vs-gift", "R2. 석탄 당첨됨. 사유: 고마워 0번", "12/4(금) 21:00"],
  ["r5-habit-top3", "R5. 산타가 센 내 단톡 습관 TOP3", "12/6(일) 12:00"],
  ["r3-summon-friends", "R3. 단톡방 6명 중 착한 아이 1명", "12/10(목) 21:00"],
  ["r7-thanks-counter", "R7. POV: 산타가 내 '고마워'를 세는 중", "12/13(일) 12:00"],
  ["r8-one-point", "R8. 컷 65점, 1점 차이로 갈림", "12/15(화) 21:00"],
  ["r4-countdown-d7", "R4. 마감 D-7", "12/17(목) 12:00"],
  ["r6-group-types", "R6. 단톡방 산타 판정 유형 7종", "12/18(금) 21:00"],
  ["r4-countdown-d3", "R4. 마감 D-3", "12/21(월)"],
  ["r12-share-link", "R12. 링크 하나로 내 판정 다 보여 줌", "12/23(수) 21:00"],
  ["r4-countdown-dday", "R4. 마감 D-DAY", "12/24(목) 12:00"],
  ["r9-santa-delivery", "R9. 선물 배송 조회 해 봄", "12/24(목) 18:00"],
  ["r10-arrest-dance", "R10. 산타·루돌프 체포하겠어", "게시일 미정 · 무음"],
  ["r11-neon-dance", "R11. 산타·루돌프 니욘앤비욘", "게시일 미정 · 무음"],
];

mkdirSync(join(root, "previews"), { recursive: true });
const rows = [];
for (const [slug, title, slot] of REELS) {
  const src = join(root, "renders", `${slug}.mp4`);
  const gif = join(root, "previews", `${slug}.gif`);
  if (!only || slug.includes(only)) execFileSync(ffmpeg, [
    "-v", "error", "-y", "-i", src,
    "-vf", "scale=216:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=48:stats_mode=diff[p];[b][p]paletteuse=dither=bayer:bayer_scale=5:diff_mode=rectangle",
    "-r", "6", "-loop", "0", gif,
  ]);
  const mb = (statSync(src).size / 1e6).toFixed(1);
  rows.push({ slug, title, slot, mb });
  console.log(`${slug}.gif ${(statSync(gif).size / 1e3).toFixed(0)}KB`);
}

const cell = ({ slug, title, slot, mb }) =>
  `<td align="center" valign="top" width="33%">` +
  `<a href="${slug}.mp4?raw=1"><img src="../previews/${slug}.gif" width="216" alt="${title}"></a><br>` +
  `<b>${title}</b><br>${slot}<br>` +
  `<a href="${slug}.mp4?raw=1">MP4 받기</a>(${mb}MB) · ` +
  `<a href="${slug}-cover.png">커버</a> · <a href="../posts/${slug.startsWith("r4-") ? "r4-countdown-d7" : slug}.md">게시 시트</a></td>`;

const table = [];
for (let i = 0; i < rows.length; i += 3) table.push(`<tr>${rows.slice(i, i + 3).map(cell).join("")}</tr>`);

writeFileSync(join(root, "renders", "README.md"), `<!-- scripts/make-previews.mjs가 만든다. 직접 고치지 말고 스크립트를 고친 뒤 \`npm run previews\`를 돌린다. -->
# 피드 릴스 렌더

게시 순서대로 놓았다. 움직이는 그림은 작은 미리보기(GIF, 소리 없음)이고, 누르거나 「MP4 받기」를 누르면 원본(1080×1920)을 내려받는다. R1~R9·R12는 소리 포함, R10·R11은 인스타에서 음원을 붙이는 무음 원본이다. GitHub은 저장소 안 MP4를 페이지에서 바로 재생하지 않는다.

<table>
${table.join("\n")}
</table>

- 그리드 고정 게시물 커버: [grid-cover-1080x1350.png](grid-cover-1080x1350.png)
- 티저 판(\`*-teaser.mp4\`)은 git에 올리지 않는다. \`node scripts/render-all.mjs teaser\`로 만든다.
- 캡션·해시태그·관문 조건은 [posts/](../posts/)에 있다.
`);
console.log("renders/README.md 갱신");
