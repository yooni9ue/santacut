import type { JudgmentCard, RecapResponse } from "@/lib/results";

/**
 * Realistic v3 judgment deck (docs/design/recap-judgment-deck.md): 12 cards in contract order, 착한 짓 1·2위 and 나쁜 짓 1·2위 first
 * (owner rules 2026-12-17/18), each with its reason. Quotes, dates and speakers are shaped like the server's (masked labels, Seoul "YYYY-MM-DD HH:mm").
 * The score breakdown card left the deck on 2026-12-18; scoreBreakdownCard below is only for links shared before that.
 */
export const judgmentCards: JudgmentCard[] = [
  { kind: "NICE_TOP", label: "약속발사상", quote: "토요일 7시 강남역 ㄱ? 내가 예약할게", sent_at: "2026-03-16 13:56", speaker: "본인", chip_text: "약속 제안 19번",
    reason: "약속을 먼저 잡는 사람. 이 행동이 협력 점수를 올렸어요.", line_mild: "판은 늘 여기서 열렸다.", line_spicy: "거절은 받아 본 적 없다. 받아 줄 사람이 없었을 뿐." },
  { kind: "NICE_TOP", label: "공감 모범상", quote: null, sent_at: null, speaker: null, chip_text: "공감 점수 80점",
    reason: "산타가 대화에서 상대 기분을 살피고 챙기는 말을 높게 봐 공감 점수 80점이 나왔어요. 그래서 착한 짓으로 쳤어요.", line_mild: "공감 점수 80점, 산타 장부에 착한 짓으로 적혔어", line_spicy: "공감 80점, 이건 인정" },
  { kind: "NAUGHTY_TOP", label: "읽씹장인상", quote: "아 미안 지금 봤어 ✳ 내일 답할게", sent_at: "2026-08-02 02:24", speaker: "본인", chip_text: "하루 넘긴 답장 23번",
    reason: "질문에 답을 하루 넘게 미룸. 이 행동이 존중 점수를 깎았어요.", line_mild: "답장이 조금 느렸던 한 해.", line_spicy: "'지금 봤어'가 23번. 산타도 지금 봤다." },
  { kind: "NAUGHTY_TOP", label: "협력 보충상", quote: null, sent_at: null, speaker: null, chip_text: "협력 점수 69점",
    reason: "산타가 대화에서 함께 돕고 나누는 말을 아쉽게 봐 협력 점수 69점에 그쳤어요. 그래서 나쁜 짓으로 적었어요.", line_mild: "협력 점수 69점, 산타 장부에 살짝 적혔어", line_spicy: "협력 69점, 내년엔 좀 더 하자" },
  { kind: "JUDGMENT", gift_eligible: true, verdict_word: "착한 아이", score: 72.4, score_text: "72.40", cut: 65, cut_distance: "+7.40", cut_distance_text: "+7.40", type_title: "총대 메는 애",
    type_line_mild: "약속은 늘 네가 먼저 잡았어. 산타가 고마워해.", type_line_spicy: "약속 잡는 건 너, 정작 늦는 것도 너. 그래도 선물은 준다.", rank_label: "우리 방 5명 중 2등 · 참가자 1,284명 중 311등" },
  { kind: "ROOM_TITLES", headline: "선톡왕", titles: [
    { title: "선톡왕", rank: 1, of: 5, value_text: "대화의 41%를 먼저 열었어요" }, { title: "수다왕", rank: 2, of: 5, value_text: "3,412개" },
    { title: "답장 속도왕", rank: 4, of: 5, value_text: "보통 18분" }, { title: "올빼미", rank: 1, of: 5, value_text: "새벽 메시지 31%" },
  ] },
  { kind: "SCENE_OF_YEAR", date: "2026-07-14", message_count: 412, lines: [
    { speaker: "상대1", text: "야 다들 내일 몇 시?", sent_at: "2026-07-14 21:02" }, { speaker: "본인", text: "7시 강남역 내가 예약함", sent_at: "2026-07-14 21:03" },
    { speaker: "상대2", text: "오 역시 총대", sent_at: "2026-07-14 21:03" }, { speaker: "본인", text: "늦으면 벌금 만 원", sent_at: "2026-07-14 21:04" },
  ], line_mild: "그날 단톡방은 네 덕에 살아 있었다.", line_spicy: "벌금 얘기 꺼낸 사람이 다음 날 20분 늦었다." },
  { kind: "ACTIVITY", big_value: "밤 11시", big_label: "하루 중 제일 시끄러웠던 시간",
    months: Array.from({ length: 12 }, (_, index) => ({ month: index + 1, count: [210, 180, 260, 240, 300, 280, 412, 330, 290, 310, 270, 330][index] })),
    hours: Array.from({ length: 24 }, (_, hour) => ({ hour, count: hour === 23 ? 420 : 40 + hour * 9 })) },
  { kind: "RELATION", partner: "상대1", exchange_count: 1287, median_reply_minutes: 4, line_mild: "둘이 대화하면 방이 조용해질 틈이 없었다.", line_spicy: "둘이 떠들 때 나머지 셋은 알림을 껐다." },
  { kind: "GIFT_SENTENCE", gift_eligible: true, gift_name: "에어팟 프로", delivery_label: "12월 25일 새벽 2:24",
    sentence_line_mild: "착하게 산 한 해, 선물로 돌려받는다.", sentence_line_spicy: "겨우 붙었다. 내년엔 답장부터 빨리 해라." },
  { kind: "SHARE_SUMMARY", verdict_word: "착한 아이", type_title: "총대 메는 애", headline_title: "선톡왕", score_text: "72.40", nice_label: "약속발사상", naughty_label: "읽씹장인상", delivery_label: "12월 25일 새벽 2:24" },
  { kind: "GROUP_TABLE", rows: [
    { speaker: "본인", verdict_word: "착한 아이", score_text: "72.40", type_title: "총대 메는 애", is_self: true },
    { speaker: "상대1", verdict_word: "착한 아이", score_text: "68.10", type_title: "리액션 자판기", is_self: false },
    { speaker: "상대2", verdict_word: "나쁜 아이", score_text: "58.30", type_title: "읽고 튀는 애", is_self: false },
    { speaker: "상대3", verdict_word: "나쁜 아이", score_text: "51.00", type_title: "새벽 출몰러", is_self: false },
    { speaker: "상대4", verdict_word: "착한 아이", score_text: "66.20", type_title: "조용한 응원단", is_self: false },
  ], basis: "내 줄은 실제 채점 점수, 다른 사람 줄은 서버가 센 통계로 만든 규칙 기반 간이 판정이에요." },
];

/** A 나쁜 아이 deck: same cards with the coal verdict, coal sentence and coal summary. */
export const naughtyJudgmentCards: JudgmentCard[] = judgmentCards.map(card => {
  if (card.kind === "JUDGMENT") return { ...card, gift_eligible: false, verdict_word: "나쁜 아이", score: 58.3, score_text: "58.30", cut_distance: "-6.70", cut_distance_text: "-6.70", type_title: "읽고 튀는 애",
    type_line_spicy: "읽음 표시는 빨랐는데 답장은 내년에 온다고 한다.", type_line_mild: "답장만 조금 빨랐다면 붙었을 거야." };
  if (card.kind === "GIFT_SENTENCE") return { ...card, gift_eligible: false, gift_name: "석탄", sentence_line_spicy: "석탄 한 덩이. 난방비는 아꼈다.", sentence_line_mild: "올해는 석탄이지만 내년은 모른다." };
  if (card.kind === "SHARE_SUMMARY") return { ...card, verdict_word: "나쁜 아이", score_text: "58.30", type_title: "읽고 튀는 애" };
  return card;
});

export const judgmentRecap: RecapResponse = {
  assessment_id: "judge-1", deck_version: 3, skin: "GIFT", gift_eligible: true, score: 72.4, score_text: "72.40", share_text: "산타 판결: 착한 아이 72.40점",
  rank: 311, top_percent: null, ranking_pending: false, cards: judgmentCards as unknown as RecapResponse["cards"],
};

/** The score breakdown card links shared before 2026-12-18 still carry (4 items re-add to the 72.40 total). New decks never have it. */
export const scoreBreakdownCard: JudgmentCard = { kind: "SCORE_BREAKDOWN", items: [
    { name: "공감", score: 80, weight: 30, contribution: 24 }, { name: "응원", score: 70, weight: 30, contribution: 21 },
    { name: "존중", score: 68, weight: 20, contribution: 13.6 }, { name: "협력", score: 69, weight: 20, contribution: 13.8 },
  ], excluded: [], total: 72.4, weight_sum: 100, cut: 65, cut_distance: "+7.40", formula: "항목 점수 × 가중치를 모두 더한 값" };
