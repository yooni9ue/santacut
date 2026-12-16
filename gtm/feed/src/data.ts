// 릴스에 나오는 예시 인물. 모두 지어낸 사람이고, 숫자는 참가자 1,284명인 순위 계산 하나에서 나온 값처럼 서로 맞췄다.
// 점수가 높을수록 등수가 앞이고, 선물 순서는 등수와 같은 줄 세우기(착한 아이만)다. 도착 시각은 순서가 빠를수록 이르다(분 단위).
// 유형 이름과 한 줄은 backend JudgmentType.kt 값 그대로다. scripts/check-terms.mjs가 대조한다.

export const PARTICIPANTS = 1284;
export const CUT = 65;

// backend/src/main/kotlin/com/santacut/domain/roast/model/JudgmentType.kt (title, gift, niceSpicy, naughtySpicy)
export const JUDGMENT_TYPES = {
  "총대 메는 애": { gift: "모임장 전용 메가폰", nice: "아무도 안 열면 내가 연다, 단톡방 셔터맨", naughty: "선톡은 1등인데 분위기 파악은 꼴등" },
  "칼답 요정": { gift: "칼답 인증 키보드", nice: "읽자마자 답장, 손가락에 알림 달린 사람", naughty: "답장 속도는 광속, 내용 검수는 생략" },
  "단톡방 확성기": { gift: "무제한 수다 이용권", nice: "단톡방 지분 독점, 혼자 라디오 진행 중", naughty: "알림 폭탄 제조기, 무음 설정 1순위" },
  "새벽 감성 올빼미": { gift: "숙면 안대", nice: "새벽 감성 전문 DJ, 출근은 해가 뜬 뒤", naughty: "남들 꿈꿀 때 혼자 단톡방 야근" },
  "물음표 살포기": { gift: "만능 답변 사전", nice: "질문으로 대화 멱살 잡고 끌고 가는 사람", naughty: "물음표 난사, 검색창보다 단톡방이 먼저" },
  "눈팅 장인": { gift: "투명 망토", nice: "읽기만 백 번, 말은 한 번, 존재감 절약형", naughty: "숫자 1은 지워도 대답은 안 지우는 사람" },
  "무난한 모범생": { gift: "모범 어린이 표창장", nice: "선 넘는 법이 없는 단톡방 교과서", naughty: "착한 척 평균값, 산타도 기억 못 할 무난함" },
} as const;
export type TypeTitle = keyof typeof JUDGMENT_TYPES;

export type Person = {
  name: string;
  score: string;
  type: TypeTitle;
  rank: number;
  /** 선물 도착 예정(착한 아이만). 서버 delivery_label 형식 */
  arrival?: string;
};

export const gift = (p: Person) => Number(p.score) >= CUT;
export const verdictWord = (p: Person) => (gift(p) ? "착한 아이" : "나쁜 아이");
export const num = (n: number) => n.toLocaleString("en-US");
/** 결과 화면 전체 등수 줄(참가자 순위만, 방 순위·상위 비율 없음) */
export const rankLabel = (p: Person) => `참가자 ${num(PARTICIPANTS)}명 중 ${num(p.rank)}등`;
export const orderLabel = (p: Person) => (gift(p) ? `${num(p.rank)}번째로 받아요` : "해당 없음");
/** 서버 GiftName 규칙: 85점 이상 "황금", 75점 이상 "반짝이는", 컷 아래는 석탄 */
export const giftName = (p: Person) => {
  if (!gift(p)) return "석탄";
  const base = JUDGMENT_TYPES[p.type].gift;
  const s = Number(p.score);
  return s >= 85 ? `황금 ${base}` : s >= 75 ? `반짝이는 ${base}` : base;
};
export const typeLine = (p: Person) => (gift(p) ? JUDGMENT_TYPES[p.type].nice : JUDGMENT_TYPES[p.type].naughty);
export const cutGap = (p: Person) => {
  const d = Number(p.score) - CUT;
  return `${d >= 0 ? "+" : ""}${d.toFixed(2)}`;
};

const P = (name: string, score: string, type: TypeTitle, rank: number, arrival?: string): Person => ({ name, score, type, rank, arrival });

// 점수 내림차순. 이름 없는 화자(R1·R5·R9의 "나")는 72.40점 한 사람이다.
export const PEOPLE = {
  fastReply: P("칼답 요정", "93.60", "칼답 요정", 3, "12월 25일 새벽 1:01"),
  dotori: P("도토리", "82.10", "단톡방 확성기", 41, "12월 25일 새벽 1:11"),
  starter: P("총대 메는 애", "81.40", "총대 메는 애", 47, "12월 25일 새벽 1:12"),
  me: P("나", "72.40", "총대 메는 애", 311, "12월 25일 새벽 2:24"),
  steady: P("무난한 모범생", "70.20", "무난한 모범생", 402, "12월 25일 새벽 2:49"),
  chatter: P("단톡방 확성기", "67.80", "단톡방 확성기", 540, "12월 25일 새벽 3:26"),
  ddangkong: P("땅콩", "65.10", "무난한 모범생", 618, "12월 25일 새벽 3:47"),
  oneShort: P("나", "64.10", "새벽 감성 올빼미", 652),
  hodu: P("호두", "63.90", "총대 메는 애", 660),
  owl: P("새벽 감성 올빼미", "61.20", "새벽 감성 올빼미", 760),
  gamja: P("감자", "58.20", "칼답 요정", 851),
  question: P("물음표 살포기", "57.40", "물음표 살포기", 880),
  mint: P("민트", "52.70", "물음표 살포기", 1019),
  lurker: P("눈팅 장인", "51.30", "눈팅 장인", 1044),
  gyul: P("귤", "47.80", "새벽 감성 올빼미", 1127),
  coalMe: P("나", "41.30", "눈팅 장인", 1203),
} satisfies Record<string, Person>;
