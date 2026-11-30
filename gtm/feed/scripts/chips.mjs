// 릴스에 넣는 칩 글자(chip_text)와 비교 문구(chip_note)를 서버와 같은 규칙으로 만든다.
// 규칙 출처: backend MetricSpec.chipFormat·percentileOf·multipleOf, ChipNote.ofPercentile·ofPhrase·ofThanks, DossierFormat.
// 기준 분포는 backend/src/main/resources/dossier/metrics.json, 칩 이름은 roast/facts.json의 chip_label에서 읽는다.
// 사용: node scripts/chips.mjs   → 릴스에 쓰는 칩 목록을 출력하고, src/reels/*.tsx에 같은 글자가 있는지 검사한다(없으면 종료 코드 1).
import { readdirSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { fileURLToPath } from "node:url";

const backend = join(fileURLToPath(import.meta.url), "..", "..", "..", "..", "backend", "src", "main", "resources");
const metrics = Object.fromEntries(JSON.parse(readFileSync(join(backend, "dossier", "metrics.json"), "utf8")).metrics.map((m) => [m.key, m]));
const facts = Object.fromEntries(JSON.parse(readFileSync(join(backend, "roast", "facts.json"), "utf8")).facts.map((f) => [f.key, f]));

// DossierFormat
const grouped = (n) => n.toLocaleString("en-US");
const amount = (v, unit) => grouped(Math.round(v)) + unit;
const decimal = (v, unit) => {
  const tenths = Math.round(v * 10);
  return (tenths % 10 === 0 ? grouped(tenths / 10) : (tenths / 10).toLocaleString("en-US", { minimumFractionDigits: 1, maximumFractionDigits: 1 })) + unit;
};
const percent = (v) => `${Math.round(v)}%`;

// MetricSpec
const format = (spec, v) => {
  switch (spec.unit) {
    case "per100": return "100개당 " + decimal(v, "개");
    case "ratio": return percent(v * 100);
    case "chars": return decimal(v, "자");
    case "days": return amount(v, "일");
    case "times": return decimal(v, "배");
    default: return decimal(v, "개"); // count 등. minutes·hour는 릴스에 쓰지 않는다
  }
};
const chipFormat = (spec, v) => {
  if (spec.unit !== "per100" || v <= 0) return format(spec, v);
  if (v >= 50) return "한 번에 " + decimal(v / 100, "개");
  return amount(100 / v, "번에 1번");
};
const percentileOf = (spec, v) => {
  if (spec.low_remarkable === false && v < spec.p50) return 50;
  const raw = v <= spec.p50 ? 10 + ((v - spec.p10) * 40) / (spec.p50 - spec.p10) : 50 + ((v - spec.p50) * 40) / (spec.p90 - spec.p50);
  return Math.min(100, Math.max(0, raw));
};
const PROPORTIONAL = ["per100", "ratio", "count", "chars", "minutes", "days"];
const multipleOf = (spec, v) => (PROPORTIONAL.includes(spec.unit) && spec.p50 > 0 ? v / spec.p50 : null);

// ChipNote
const multipleText = (m) => (m >= 10 ? amount(m, "배") : decimal(m, "배"));
export const noteOfPercentile = (p, multiple) => {
  const high = p >= 50;
  const pct = Math.max(1, Math.ceil(high ? 100 - p : p));
  const share = `${high ? "상위 " : "하위 "}${percent(pct)}급`;
  if (pct <= 10) return share;
  if (multiple == null || multiple <= 0) return share;
  if (high && multiple >= 1.5) return "남들의 " + multipleText(multiple);
  if (!high && multiple >= 0.05 && multiple <= 0.5) return `남들의 ${Math.floor(1 / multiple)}분의 1`;
  return share;
};

/** 지표 칩. key는 metrics.json·facts.json의 key, value는 지표 값(ratio는 0~1). */
export const metricChip = (key, value) => {
  const spec = metrics[key];
  const label = facts[key].chip_label;
  return { text: `${label} ${chipFormat(spec, value)}`, note: noteOfPercentile(percentileOf(spec, value), multipleOf(spec, value)) };
};

/** 입버릇 칩. top이면 '내 최다 입버릇'(릴스는 모두 이 경우만 쓴다). */
export const phraseChip = (display, count) => ({ text: `'${display}' ${grouped(count)}번`, note: "내 최다 입버릇" });

/** 고마움 칩(올해 0번). */
export const thanksChip = (textCount) => ({ text: "'고마워' 0번", note: `말풍선 ${amount(textCount, "개 중 0번")}` });

// 릴스에서 쓰는 칩. 화면 문구(src/reels/*.tsx)와 게시 시트는 이 출력과 같아야 한다.
export const REEL_CHIPS = {
  "R5 3위": metricChip("night_ratio", 0.18),
  "R5 2위": phraseChip("ㅇㅇ", 61),
  "R5 1위": metricChip("laugh_density", 214),
  "R6 총무형": phraseChip("부탁", 33),
  "R6 읽씹형": metricChip("message_count", 38),
  "R6 새벽형": metricChip("night_ratio", 0.41),
  "R6 리액션봇": phraseChip("ㄹㅇㅋㅋ", 212),
  "R6 칭찬 장인": metricChip("kind_words_density", 9.4),
  "R7": thanksChip(2318),
};

/** 칩 글자·비교 문구가 src/reels/*.tsx와 posts/r<N>-*.md 모두에 있는지 검사한다. 빠진 항목 목록을 돌려준다. */
export const checkChips = () => {
  const here = join(fileURLToPath(import.meta.url), "..", "..");
  const read = (dir, pick) => readdirSync(join(here, dir)).filter(pick).map((f) => readFileSync(join(here, dir, f), "utf8")).join("\n");
  const src = read(join("src", "reels"), () => true);
  const missing = [];
  for (const [k, c] of Object.entries(REEL_CHIPS)) {
    const reel = k.split(" ")[0].toLowerCase(); // "R5 1위" → r5
    const post = read("posts", (f) => f.startsWith(`${reel}-`));
    for (const t of [c.text, c.note]) {
      if (!src.includes(t)) missing.push(`${k}: 화면(src/reels)에 "${t}" 없음`);
      if (!post.includes(t)) missing.push(`${k}: 게시 시트(posts/${reel}-*.md)에 "${t}" 없음`);
    }
  }
  return missing;
};

if (process.argv[1] && fileURLToPath(import.meta.url) === process.argv[1]) {
  for (const [k, c] of Object.entries(REEL_CHIPS)) console.log(`${k}: ${c.text} | ${c.note}`);
  const missing = checkChips();
  for (const m of missing) console.error(`MISSING ${m}`);
  console.log(missing.length ? `칩 검사 실패 ${missing.length}건` : "칩 검사 통과");
  process.exit(missing.length ? 1 : 0);
}
