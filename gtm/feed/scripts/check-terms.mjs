// 릴스 화면(src/)과 게시 시트(posts/), 갤러리 제목(scripts/make-previews.mjs, renders/README.md)에 예전 결과 화면(리캡 v11) 문구가 남았는지, 판정 유형 이름이 서버 enum과 같은지 검사한다.
// 사용: node scripts/check-terms.mjs   → 문제가 있으면 목록을 찍고 종료 코드 1. render-all.mjs도 이 검사를 먼저 돌리고, 실패하면 렌더하지 않는다.
import { readdirSync, readFileSync, statSync } from "node:fs";
import { join, relative } from "node:path";
import { fileURLToPath } from "node:url";

const here = join(fileURLToPath(import.meta.url), "..", "..");
const enumFile = join(here, "..", "..", "backend", "src", "main", "kotlin", "com", "santacut", "domain", "roast", "model", "JudgmentType.kt");

// 지금 제품에 없는 말. 문자열은 그대로, 정규식은 꼴로 찾는다.
const STALE = [
  // 예전 6구간 이름과 구간 문구
  "굴뚝 프리패스", "썰매 탑승 완료", "굴뚝에 걸쳐서 통과", "굴뚝 앞 유턴", "명단에 없음", "석탄 당첨", "바지 걸렸는데 통과", "석탄 특송", "산타컷 6단계", "산타컷 표",
  // 예전 도장
  "선물 실었다", "겨우 실었다", "반품 불가", "아깝다 진짜", "산타 읽씹", "산타 최애",
  // 예전 도착·석탄 문구와 카드 이름
  "석탄은 택배로 감", "굴뚝 도착", "리캡 v11", "RecapFace", "전국 순위", "전국 몇 등", "순위 칩",
  // 빠진 카드(입버릇·퀴즈)와 예전 칩
  "입버릇", "퀴즈 카드", "새벽 출몰률", "물음표 살포율", "ㅋ 밀도", "따뜻한 말 ", "고마워' 0번", "고마워 0번", "'고마워'를 세는", "고마워 카운터",
  // 예전 R6 별명과 제품 enum에 없는 유형 이름(프론트 테스트 픽스처 값)
  "총무형", "읽씹형", "새벽형", "리액션봇", "칭찬 장인", "리액션 자판기", "읽고 튀는 애", "새벽 출몰러", "조용한 응원단",
  // 2026-12-18 덱에서 뺀 카드와 결과 화면 동작: 점수 계산서 카드, 덱 끝 "쓰는 중" 자리
  "점수 계산서", "SCORE_BREAKDOWN", "쓰는 중",
  // 예전 순위 꼴: 전국 N등, 상위·하위 N%
  /전국 [\d,N]+등/, /[상하]위 [\d.N]+%/,
  // 따옴표 친 낱말 횟수 칩: 'ㅇㅇ' 61번, '부탁' 33번
  /'[^'\n]{1,12}' [\d,N]+번/,
];

const files = (dir) =>
  readdirSync(dir).flatMap((name) => {
    const full = join(dir, name);
    return statSync(full).isDirectory() ? files(full) : /\.(tsx?|md)$/.test(name) ? [full] : [];
  });

export const checkTerms = () => {
  const errors = [];
  // 갤러리 제목(make-previews.mjs)과 그 결과물(renders/README.md)도 본다.
  const extra = [join(here, "scripts", "make-previews.mjs"), join(here, "renders", "README.md")];
  for (const file of [...files(join(here, "src")), ...files(join(here, "posts")), ...extra]) {
    const lines = readFileSync(file, "utf8").split("\n");
    lines.forEach((line, i) => {
      for (const term of STALE) {
        const hit = typeof term === "string" ? line.includes(term) && term : line.match(term)?.[0];
        if (hit) errors.push(`${relative(here, file)}:${i + 1} 예전 문구 "${hit}"`);
      }
    });
  }

  // 판정 유형: src/data.ts의 JUDGMENT_TYPES(이름·선물·한 줄)가 JudgmentType.kt와 같은지
  const kotlin = readFileSync(enumFile, "utf8");
  const backend = [...kotlin.matchAll(/^\s{4}[A-Z_]+\(\s*\n\s*"([^"]+)", "([^"]+)",\s*\n\s*"([^"]+)", "([^"]+)",\s*\n\s*"([^"]+)", "([^"]+)",/gm)].map((m) => ({ title: m[1], gift: m[2], nice: m[4], naughty: m[6] }));
  if (backend.length === 0) errors.push("JudgmentType.kt에서 유형을 읽지 못함(형식이 바뀌었는지 확인)");
  const data = readFileSync(join(here, "src", "data.ts"), "utf8");
  const ours = [...data.matchAll(/^\s+"([^"]+)": \{ gift: "([^"]+)", nice: "([^"]+)", naughty: "([^"]+)" \},/gm)].map((m) => ({ title: m[1], gift: m[2], nice: m[3], naughty: m[4] }));
  for (const b of backend) {
    const o = ours.find((x) => x.title === b.title);
    if (!o) errors.push(`src/data.ts에 유형 "${b.title}"이 없음`);
    else for (const key of ["gift", "nice", "naughty"]) if (o[key] !== b[key]) errors.push(`유형 "${b.title}"의 ${key}가 서버와 다름: "${o[key]}" ≠ "${b[key]}"`);
  }
  for (const o of ours) if (!backend.some((b) => b.title === o.title)) errors.push(`src/data.ts의 유형 "${o.title}"이 서버 enum에 없음`);
  return errors;
};

if (process.argv[1] && fileURLToPath(import.meta.url) === process.argv[1]) {
  const errors = checkTerms();
  for (const m of errors) console.error(m);
  console.log(errors.length ? `문구 검사 실패 ${errors.length}건` : "문구 검사 통과: 예전 문구 없음, 판정 유형 7개가 서버 enum과 같음");
  process.exit(errors.length ? 1 : 0);
}
