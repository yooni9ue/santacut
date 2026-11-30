// 안전 영역 가이드를 켠 키 프레임 스틸을 qa/에 만든다(git 제외).
import { renderStill, selectComposition } from "@remotion/renderer";
import { mkdirSync } from "node:fs";
import { join } from "node:path";
import { makeBundle, reels, root } from "./shared.mjs";

const only = process.argv[2];
const serveUrl = await makeBundle();
const out = join(root, "qa");
mkdirSync(out, { recursive: true });
for (const r of reels) {
  if (only && !r.id.includes(only)) continue;
  const inputProps = { guides: true };
  const composition = await selectComposition({ serveUrl, id: r.id, inputProps });
  for (const frame of r.qa) {
    const output = join(out, `${r.id}-f${String(frame).padStart(3, "0")}.png`);
    await renderStill({ composition, serveUrl, output, frame, inputProps, scale: 0.5 });
    console.log(output);
  }
}
