// 릴스 본편·티저를 renders/<id>.mp4(H.264 + AAC 효과음)로, 커버를 renders/<id>-cover.png로 렌더한다.
// 소리는 렌더 뒤 ffmpeg loudnorm 2패스로 약 -16 LUFS(true peak -1.5dB)에 맞춘다.
// 사용: node scripts/render-all.mjs [main | id 일부]
import { renderMedia, renderStill, selectComposition } from "@remotion/renderer";
import { execFileSync, spawnSync } from "node:child_process";
import { mkdirSync, rmSync, statSync } from "node:fs";
import { join } from "node:path";
import { makeBundle, reels, root } from "./shared.mjs";
import { checkTerms } from "./check-terms.mjs";

// 예전 결과 화면 문구가 남았거나 판정 유형이 서버 enum과 다르면 렌더하지 않는다(scripts/check-terms.mjs).
const termErrors = checkTerms();
if (termErrors.length) {
  for (const m of termErrors) console.error(`문구 검사 실패: ${m}`);
  process.exit(1);
}

const ffmpeg = join(root, "node_modules", "@remotion", "compositor-win32-x64-msvc", process.platform === "win32" ? "ffmpeg.exe" : "ffmpeg");

const loudnorm = (src, dst, seconds) => {
  // AAC 인코딩이 피크를 1dB쯤 올려서 목표 true peak를 -3으로 둔다. 결과는 약 -16.5 LUFS, true peak -1.5dB 이하.
  const target = "I=-16:TP=-3:LRA=11";
  const pass1 = spawnSync(ffmpeg, ["-hide_banner", "-i", src, "-af", `loudnorm=${target}:print_format=json`, "-vn", "-f", "null", "-"], { encoding: "utf8" });
  const m = JSON.parse(pass1.stderr.slice(pass1.stderr.lastIndexOf("{"), pass1.stderr.lastIndexOf("}") + 1));
  const af = `loudnorm=${target}:measured_I=${m.input_i}:measured_TP=${m.input_tp}:measured_LRA=${m.input_lra}:measured_thresh=${m.input_thresh}:offset=${m.target_offset}:linear=true`;
  execFileSync(ffmpeg, ["-hide_banner", "-v", "error", "-y", "-i", src, "-af", af, "-ar", "48000", "-t", seconds.toFixed(3), "-c:v", "copy", "-c:a", "aac", "-b:a", "128k", "-movflags", "+faststart", dst]);
};

// 결과 파일의 RMS·피크(dBFS)를 잰다.
export const levels = (file) => {
  const wav = execFileSync(ffmpeg, ["-v", "error", "-i", file, "-vn", "-ac", "1", "-ar", "24000", "-c:a", "pcm_s16le", "-f", "wav", "-"], { maxBuffer: 1 << 28 });
  const pcm = wav.subarray(wav.indexOf("data") + 8);
  let sum = 0;
  let peak = 0;
  const n = pcm.length / 2;
  for (let i = 0; i < n; i++) {
    const v = pcm.readInt16LE(i * 2) / 32768;
    sum += v * v;
    peak = Math.max(peak, Math.abs(v));
  }
  const db = (x) => (20 * Math.log10(x)).toFixed(1);
  return { rms: db(Math.sqrt(sum / n)), peak: db(peak) };
};

const only = process.argv[2];
const serveUrl = await makeBundle();
const out = join(root, "renders");
mkdirSync(out, { recursive: true });

for (const r of reels) {
  if (only && only !== "main" && !r.id.includes(only)) continue;
  if (only === "main" && r.id.endsWith("-teaser")) continue;
  const composition = await selectComposition({ serveUrl, id: r.id });
  const raw = join(out, `${r.id}.raw.mp4`);
  const mp4 = join(out, `${r.id}.mp4`);
  await renderMedia({
    composition,
    serveUrl,
    codec: "h264",
    crf: r.crf ?? 20,
    pixelFormat: "yuv420p",
    colorSpace: "bt709",
    audioCodec: "aac",
    audioBitrate: "320k",
    outputLocation: raw,
  });
  // 한 번 돌리면 큰 쾅 소리 때문에 true peak가 목표를 넘는 일이 있어 정규화를 두 번 한다(둘째는 소리만 다시 인코딩).
  const mid = join(out, `${r.id}.mid.mp4`);
  loudnorm(raw, mid, composition.durationInFrames / composition.fps);
  loudnorm(mid, mp4, composition.durationInFrames / composition.fps);
  rmSync(raw);
  rmSync(mid);
  await renderStill({ composition, serveUrl, output: join(out, `${r.id}-cover.png`), frame: r.cover });
  const mb = (statSync(mp4).size / 1024 / 1024).toFixed(2);
  const lv = levels(mp4);
  console.log(`${r.id}: ${(composition.durationInFrames / composition.fps).toFixed(1)}s, ${mb}MB, RMS ${lv.rms} dBFS, peak ${lv.peak} dBFS`);
}

if (!only || "grid-cover".includes(only)) {
  const composition = await selectComposition({ serveUrl, id: "grid-cover" });
  await renderStill({ composition, serveUrl, output: join(out, "grid-cover-1080x1350.png") });
  console.log("grid-cover-1080x1350.png");
}
