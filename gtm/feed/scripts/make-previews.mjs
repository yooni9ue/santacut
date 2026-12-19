// GitHub은 저장소 안 MP4를 페이지에서 재생하지 않는다.
// 그래서 본편마다 작은 GIF 미리보기(216px, 6fps)를 previews/에 만들고,
// renders/README.md 갤러리를 다시 쓴다. 렌더를 바꾼 뒤 `npm run previews`로 돌린다.
import { execFileSync } from "node:child_process";
import { existsSync, mkdirSync, statSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const ffmpeg = process.env.FFMPEG_PATH || join(root, "node_modules", "@remotion", "compositor-win32-x64-msvc", process.platform === "win32" ? "ffmpeg.exe" : "ffmpeg");
const galleryOnly = process.argv.includes("--gallery-only");
const only = process.argv.slice(2).find((arg) => arg !== "--gallery-only"); // Optional slug substring.

// 2026-12-19부터 시작하는 게시 순서. 카운트다운은 실제 D-숫자 날짜에만 쓴다.
const REELS = [
  ["r1-santa-read-groupchat", "R1. 산타가 우리 단톡방 다 읽음", "12/19(토) 21:00"],
  ["r2-coal-vs-gift", "R2. 나쁜 아이 판정 받음. 사유: 질문 17개 읽씹", "12/20(일) 12:00"],
  ["r5-nice-naughty-top", "R5. 산타 장부 공개: 내 착한 짓 vs 나쁜 짓", "12/20(일) 21:00"],
  ["r6-group-types", "R6. 단톡방 유형 7가지, 산타 판정", "12/21(월) 12:00"],
  ["r4-countdown-d3", "R4. 마감 D-3", "12/21(월) 21:00"],
  ["r3-summon-friends", "R3. 단톡방 6명 중 착한 아이 1명", "12/22(화) 12:00"],
  ["r7-thanks-counter", "R7. POV: 산타가 내 새벽 메시지를 세는 중", "12/22(화) 21:00"],
  ["r8-one-point", "R8. 컷 65점, 1점 차이로 갈림", "12/23(수) 21:00"],
  ["r4-countdown-dday", "R4. 마감 D-DAY", "12/24(목) 12:00"],
  ["r9-santa-delivery", "R9. 선물 배송 조회 해 봄", "12/24(목) 18:00"],
];
const OPTIONAL_REELS = [
  ["r10-arrest-dance", "R10. 산타·루돌프 체포하겠어", "선택 게시 · 무음"],
  ["r11-neon-dance", "R11. 산타·루돌프 니욘앤비욘", "선택 게시 · 무음"],
];
const ARCHIVED_REELS = [
  ["r4-countdown-d7", "R4. 마감 D-7", "12/17 경과 · 게시 제외"],
];

mkdirSync(join(root, "previews"), { recursive: true });
const rows = [];
for (const [slug, title, slot] of [...REELS, ...OPTIONAL_REELS, ...ARCHIVED_REELS]) {
  const src = join(root, "renders", `${slug}.mp4`);
  const gif = join(root, "previews", `${slug}.gif`);
  if (!galleryOnly && (!only || slug.includes(only))) execFileSync(ffmpeg, [
    "-v", "error", "-y", "-i", src,
    "-vf", "scale=216:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=48:stats_mode=diff[p];[b][p]paletteuse=dither=bayer:bayer_scale=5:diff_mode=rectangle",
    "-r", "6", "-loop", "0", gif,
  ]);
  if (!existsSync(gif)) throw new Error(`미리보기 없음: ${gif}`);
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

const makeTable = (items) => {
  const table = [];
  for (let i = 0; i < items.length; i += 3) table.push(`<tr>${items.slice(i, i + 3).map(cell).join("")}</tr>`);
  return `<table>\n${table.join("\n")}\n</table>`;
};

writeFileSync(join(root, "renders", "README.md"), `<!-- scripts/make-previews.mjs가 만든다. 직접 고치지 말고 스크립트를 고친 뒤 \`npm run previews\`를 돌린다. -->
# 피드 릴스 렌더

2026년 12월 19일부터 게시하는 순서다(한국 시간). 12/19 기준 아직 게시한 영상은 없다. 움직이는 그림은 작은 미리보기(GIF, 소리 없음)이고, 누르거나 「MP4 받기」를 누르면 원본(1080×1920)을 내려받는다. R1~R9는 소리 포함, R10·R11은 인스타에서 음원을 붙이는 무음 원본이다. GitHub은 저장소 안 MP4를 페이지에서 바로 재생하지 않는다.

${makeTable(rows.slice(0, REELS.length))}

게시 시트의 날짜·UTM은 이전 일정이므로 실제 게시 시 위 일정에 맞게 수정한다. 서비스 링크가 들어가는 본편은 [Day-0 관문 D1~D5](../../05-december-calendar.md#0-day-0-관문모든-채널-공통)를 통과한 뒤 올린다. 통과 전에는 링크 없는 티저만 사용한다.

## 선택 게시

${makeTable(rows.slice(REELS.length, REELS.length + OPTIONAL_REELS.length))}

## 지난 날짜 소재

D-7은 12/17용 영상이라 지금 게시하지 않는다. 기존 파일은 보관한다.

${makeTable(rows.slice(-ARCHIVED_REELS.length))}

- 그리드 고정 게시물 커버: [grid-cover-1080x1350.png](grid-cover-1080x1350.png)
- 티저 판(\`*-teaser.mp4\`)은 git에 올리지 않는다. \`node scripts/render-all.mjs teaser\`로 만든다.
- 캡션·해시태그·관문 조건은 [posts/](../posts/)에 있다.
`);
console.log("renders/README.md 갱신");
