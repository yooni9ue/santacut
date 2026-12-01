// Silent master for adding the chosen audio inside Instagram. No external audio is bundled.
import { bundle } from "@remotion/bundler";
import { renderMedia, renderStill, selectComposition } from "@remotion/renderer";
import { mkdirSync, copyFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
const root = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const out = resolve(root, "renders");
mkdirSync(out, { recursive: true });
const serveUrl = await bundle({ entryPoint: resolve(root, "src/index.ts"), publicDir: resolve(root, "public") });
const browser = process.env.REMOTION_CHROME ? { browserExecutable: process.env.REMOTION_CHROME } : {};
const id = process.argv[2] ?? "r10-arrest-dance";
if (!["r10-arrest-dance", "r11-neon-dance"].includes(id)) throw new Error(`Unknown dance: ${id}`);
const composition = await selectComposition({ serveUrl, id, ...browser });
for (const frame of [80, 250, 600]) {
  await renderStill({ serveUrl, composition, frame, output: resolve(out, `${id}-${frame}.png`), ...browser });
}
copyFileSync(resolve(out, `${id}-600.png`), resolve(out, `${id}-cover.png`));
await renderMedia({ serveUrl, composition, codec: "h264", crf: 20, pixelFormat: "yuv420p", colorSpace: "bt709", muted: true, concurrency: 4, outputLocation: resolve(out, `${id}.mp4`), ...browser,
  onProgress: ({ progress }) => { const percent = Math.floor(progress * 100); if (percent % 10 === 0 && percent !== globalThis.lastDancePercent) { console.log(`Rendering ${percent}%`); globalThis.lastDancePercent = percent; } }
});
console.log(`Rendered ${composition.width}x${composition.height}, ${composition.durationInFrames / composition.fps}s, silent.`);
