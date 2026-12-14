import type { RecapCard, RecapResponse } from "@/lib/results";

export const top = { width: 1080, height: 1920, score_text: "72.40", rank: 48213, rank_label: "참가자 126,000명 중 48,213등 · 상위 38%", top_percent: 38 };
export const bands = [["PREMIUM", "굴뚝 프리패스", "90+"], ["GIFT_DEPARTED", "썰매 탑승 완료", "75~89"], ["SCRAPED_THROUGH", "굴뚝에 걸쳐서 통과", "65~74"], ["ONE_STEP_SHORT", "내년 맨 앞줄 대기", "55~64"], ["OFF_LIST", "내년 다크호스", "50~54"], ["COAL", "대기만성형", "≤49"]]
  .map(([code, label, range]) => ({ code, label, range, current: code === "SCRAPED_THROUGH" }));
export const highlights = [{ label: "말풍선", value: "3,412개" }, { label: "단톡 지분", value: "41%" }, { label: "최장 연속", value: "23일" }, { label: "올해 ㅋㅎ", value: "4,210개" }];
// Recap deck order (2026-12-15): numbers → stats → good deeds → naughty deeds → persona → verdict → summary. Strings are neutral examples.
export const cards: RecapCard[] = [
  { ...top, index: 0, kind: "NUMBERS", total: 126000, teaser: "올해 단톡방에 보낸 말풍선은…", message_count: 3412, big_value: "3,412개", comparison: "방 평균의 2.4배 · 5명 중 1위", longest_streak_days: 23, streak_line: "최장 23일 연속 단톡 출근", santa_aside: "조용할 틈을 안 주는 타입" },
  { ...top, index: 1, kind: "STAT", stat: "TIME", metric_key: "peak_hour", teaser: "올해 가장 자주 출몰한 시간은…", big_value: "밤 11시", caption: "자기 전 수다가 하루 중 최고치", comparison: null, secondary_line: "새벽 비율 31%", santa_aside: "내일의 나한테 졸음 떠넘김", chart: { type: "bar24", values: Array.from({ length: 24 }, (_, hour) => hour === 23 ? 40 : hour), highlight: 23 }, reveal: "SLOT" },
  { ...top, index: 2, kind: "STAT", stat: "HABIT", metric_key: "phrase_q", teaser: "올해 제일 많이 친 입버릇은…", big_value: "'ㄱ?' 19번", caption: "2위랑 격차가 꽤 남", comparison: "방 평균의 4.4배", secondary_line: "2위 '진짜' 12번", santa_aside: "'ㄱ?' 하면 떠오르는 얼굴", chart: null, reveal: "FLIP" },
  { ...top, index: 3, kind: "REASON", kicker: "착한 짓", side: "NICE", ordinal: 1, quote: "○○이는 언제 가능?", chip_text: "'ㄱ?' 19번", chip_note: "내 최다 입버릇", label: "약속발사상", line: "판은 늘 여기서 열렸다. 거절은 받아 본 적 없다.", dim_tag: null, sent_at: "2026-03-16 13:56" },
  { ...top, index: 4, kind: "CUT", kicker: "나쁜 짓", side: "NAUGHTY", ordinal: 1, quote: null, chip_text: "물음표 살포율 34%", chip_note: null, label: "물음표장인상", line: "답장 대신 물음표가 먼저 갔다.", dim_tag: null, sent_at: null },
  { ...top, index: 5, kind: "PERSONA", kicker: "올해의 단톡 캐릭터", title: "약속 발사대", persona_line: "설명은 길게 하고 답장은 짧게 닫는 사람.", traits: ["최고 17연타", "평균 11자"], archetype_code: "CAROL_LEADER", archetype_name: "호들갑 원탑", type_percent: 12, hero_quote: "○○이는 언제 가능?", hero_chip_text: null },
  { ...top, index: 6, kind: "VERDICT", teaser: "그래서 산타의 올해 판정은…", verdict: "착한 아이", passed: true, score: 72.4, cut: 65, cut_distance: "+7.40", cut_distance_value: 7.4, grade: "굴뚝에 걸쳐서 통과", grade_code: "SCRAPED_THROUGH", verdict_line: "물음표 들고 겨우 통과한 한 해", delivery_eta: "2026-12-24T17:24:00Z", delivery_label: "12월 25일 새벽", delivery_note: null, stamp: "겨우 실었다", band_position: 2, bands },
  { ...top, index: 7, kind: "CONCLUSION", verdict: "착한 아이", passed: true, grade: "굴뚝에 걸쳐서 통과", grade_code: "SCRAPED_THROUGH", band_tag: "걸쳐서통과", band_position: 2, title: "약속 발사대", archetype_code: "CAROL_LEADER", archetype_name: "호들갑 원탑", type_percent: 12, hero_quote: "○○이는 언제 가능?", hero_chip_text: "ㅋㅎ 639개", final_line: "약속은 네가 쏘고 선물은 산타가.", santa_memo: "내년에도 'ㄱ?' 보이면 산타가 먼저 알아본다.", cut_distance: "+7.40", friend_call: "우리 방에서 나보다 착한 애 나와", highlights,
    best_nice: { label: "약속발사상", quote: "○○이는 언제 가능?", chip_text: "'ㄱ?' 19번" }, worst_naughty: { label: "물음표장인상", quote: null, chip_text: "물음표 살포율 34%" } },
];
export const recap: RecapResponse = { assessment_id: "a", skin: "GIFT", score: 72.4, score_text: "72.40", share_text: "서버 공유 문구", rank: 48213, top_percent: 38, ranking_pending: false, cards };
