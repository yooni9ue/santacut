// 릴스 4개를 renders/<id>.mp4(H.264, 무음)로, 커버를 renders/<id>-cover.png로 렌더한다.
// 사용: node scripts/render-all.mjs [id 일부]
import { renderMedia, renderStill, selectComposition } from "@remotion/renderer";
import { mkdirSync, statSync } from "node:fs";
import { join } from "node:path";
import { makeBundle, reels, root } from "./shared.mjs";

const only = process.argv[2];
const serveUrl = await makeBundle();
const out = join(root, "renders");
mkdirSync(out, { recursive: true });

for (const r of reels) {
  if (only && !r.id.includes(only)) continue;
  const composition = await selectComposition({ serveUrl, id: r.id });
  const mp4 = join(out, `${r.id}.mp4`);
  await renderMedia({
    composition,
    serveUrl,
    codec: "h264",
    crf: 20,
    pixelFormat: "yuv420p",
    colorSpace: "bt709",
    muted: true,
    outputLocation: mp4,
  });
  await renderStill({ composition, serveUrl, output: join(out, `${r.id}-cover.png`), frame: r.cover });
  const mb = (statSync(mp4).size / 1024 / 1024).toFixed(2);
  console.log(`${r.id}: ${(composition.durationInFrames / composition.fps).toFixed(1)}s, ${mb}MB`);
}

if (!only || "grid-cover".includes(only)) {
  const composition = await selectComposition({ serveUrl, id: "grid-cover" });
  await renderStill({ composition, serveUrl, output: join(out, "grid-cover-1080x1350.png") });
  console.log("grid-cover-1080x1350.png");
}
