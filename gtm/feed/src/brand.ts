import { continueRender, delayRender, staticFile } from "remotion";

// 프론트엔드 토큰(frontend/src/app/toon.css, docs/design/visual-direction.md)과 같은 값.
export const C = {
  paper: "#ffffff",
  ink: "#242424",
  red: "#d9362b",
  surface: "#f5f5f3",
  line: "#e5e5e1",
  muted: "#777777",
  coal: "#3a3a3a",
  gold: "#f2c14e",
};

export const FONT_HEAD = '"Gaegu", "Pretendard", sans-serif';
export const FONT_BODY = '"Pretendard", "Malgun Gothic", sans-serif';
// 결과 화면 카드 글꼴(result-polish.css "Santa Recap Sans" = Noto Sans KR 가변 폰트).
export const FONT_CARD = '"Noto Sans KR", "Pretendard", sans-serif';

export const W = 1080;
export const H = 1920;
export const FPS = 30;

// 인스타 릴스 UI가 덮는 영역. 글자는 이 안쪽에만 둔다.
export const SAFE = { top: 220, bottom: 380, side: 90, rightRail: 150 };

const faces: Array<[string, string, string]> = [
  ["Gaegu", "fonts/Gaegu-Bold.ttf", "700"],
  ["Pretendard", "fonts/Pretendard-SemiBold.woff2", "600"],
  ["Pretendard", "fonts/Pretendard-Bold.woff2", "700"],
  ["Pretendard", "fonts/Pretendard-ExtraBold.woff2", "800"],
  ["Pretendard", "fonts/Pretendard-Black.woff2", "900"],
  ["Noto Sans KR", "fonts/NotoSansKR-Variable.woff2", "100 900"],
];

let loaded = false;
export const ensureFonts = () => {
  if (loaded || typeof document === "undefined") return;
  loaded = true;
  const handle = delayRender("fonts");
  Promise.all(
    faces.map(([family, file, weight]) => {
      const face = new FontFace(family, `url(${staticFile(file)})`, { weight });
      return face.load().then((f) => document.fonts.add(f));
    }),
  )
    .then(() => continueRender(handle))
    .catch((err) => {
      console.error(err);
      continueRender(handle);
    });
};
