import { JCard } from "./ProductScreen";
import { P, PEOPLE } from "./data";

// "나"(72.40점 착한 아이, 총대 메는 애)의 심판 덱 12장. 순서와 필드는 docs/design/recap-judgment-deck.md(deck_version 3)를 따른다.
// 착한 짓·나쁜 짓은 쪽마다 두 장이고, 모두 제목 바로 아래 "이유" 줄(reason)이 있다. 이유는 서버 규칙 꼴
// "{관찰 문장}. 이 행동이 {항목} 점수를 올렸어요/깎았어요."이고, 항목은 공감·응원·존중·협력 가운데 하나다.
// 카드 숫자는 서버가 센 횟수라는 설정, 인용문은 본인 말만, 날짜는 "M월 D일 HH:mm"(sentAtLabel).
const ME = PEOPLE.me;

export const NICE_1: JCard = { kind: "NICE_TOP", ordinal: 1, label: "약속발사상", reason: "모임 날짜를 먼저 꺼내고 예약까지 맡음. 이 행동이 협력 점수를 올렸어요.", chip: "약속 제안 19번", quote: "토요일 7시 강남역 ㄱ? 내가 예약할게", sentAt: "3월 16일 13:56", line: "거절은 받아 본 적 없다. 받아 줄 사람이 없었을 뿐." };
export const NICE_2: JCard = { kind: "NICE_TOP", ordinal: 2, label: "생일 알람상", reason: "친구 생일마다 자정에 가장 먼저 축하함. 이 행동이 응원 점수를 올렸어요.", chip: "생일 축하 1등 12번", quote: "생일 축하해!! 케이크는 내가 쏜다", sentAt: "5월 2일 00:01", line: "자정 땡 하면 축하부터, 알람보다 정확했다." };
export const NAUGHTY_1: JCard = { kind: "NAUGHTY_TOP", ordinal: 1, label: "읽씹장인상", reason: "질문을 받고 하루 넘게 답을 미룸. 이 행동이 공감 점수를 깎았어요.", chip: "하루 넘긴 답장 23번", quote: "아 미안 지금 봤어 내일 답할게", sentAt: "8월 2일 02:24", line: "'지금 봤어'가 23번. 산타도 지금 봤다." };
export const NAUGHTY_2: JCard = { kind: "NAUGHTY_TOP", ordinal: 2, label: "벌금 선언상", reason: "벌금을 걸어 놓고 본인이 약속에 늦음. 이 행동이 존중 점수를 깎았어요.", chip: "약속 지각 7번", quote: "늦으면 벌금 만 원", sentAt: "7월 14일 21:04", line: "벌금 얘기 꺼낸 사람이 다음 날 20분 늦었다." };
export const JUDGMENT: JCard = { kind: "JUDGMENT", p: ME, room: "방 5명 중 선톡 1등" };

export const DECK: JCard[] = [
  NICE_1,
  NICE_2,
  NAUGHTY_1,
  NAUGHTY_2,
  JUDGMENT,
  { kind: "ROOM_TITLES", titles: [{ title: "선톡왕", rank: 1, of: 5, value: "먼저 말 건 날 142일" }, { title: "수다왕", rank: 2, of: 5, value: "" }, { title: "답장 속도왕", rank: 4, of: 5, value: "" }] },
  { kind: "SCENE_OF_YEAR", day: "3월 16일", count: "384", lines: [{ who: "본인", text: "토요일 7시 강남역 ㄱ? 내가 예약할게" }, { who: "상대1", text: "콜 나 무조건 감" }, { who: "상대2", text: "7시 반 되면 안 돼?" }, { who: "본인", text: "안 됨 이미 예약함" }], line: "통보형 총무의 탄생. 그날 단톡방이 제일 시끄러웠다." },
  { kind: "ACTIVITY", big: "12월", label: "가장 바빴던 달 · 메시지 1,204개", months: [310, 280, 640, 420, 380, 300, 520, 460, 350, 410, 690, 1204], peak: 11 },
  { kind: "RELATION", partner: "상대1", count: "1,862", reply: "4", line: "답장은 4분, 약속은 매번 지각. 우정은 확실하다." },
  { kind: "GIFT_SENTENCE", p: ME, line: "모임장 전용 메가폰 당첨, 내년에도 예약은 네가 해라" },
  { kind: "SHARE_SUMMARY", p: ME, headline: "선톡왕", nice: "약속발사상", niceQuote: "토요일 7시 강남역 ㄱ? 내가 예약할게", naughty: "읽씹장인상", naughtyQuote: "아 미안 지금 봤어 내일 답할게" },
  {
    kind: "GROUP_TABLE",
    rows: [
      { who: "나", p: ME, self: true },
      { who: "상대1", p: P("상대1", "82.10", "단톡방 확성기", 0) },
      { who: "상대2", p: P("상대2", "63.90", "새벽 감성 올빼미", 0) },
      { who: "상대3", p: P("상대3", "58.20", "칼답 요정", 0) },
      { who: "상대4", p: P("상대4", "47.80", "눈팅 장인", 0) },
    ],
  },
];
