import { render, screen, within } from "@testing-library/react";
import { expect, test } from "vitest";
import type { JudgmentCard, JudgmentKind, RecapTone } from "@/lib/results";
import { judgmentCards, naughtyJudgmentCards, scoreBreakdownCard } from "@/test/judgment-deck";
import { JudgmentFace, judgmentCardClass, judgmentCardName, type JudgmentShareOptions } from "./judgment-cards";

const plain: JudgmentShareOptions = { maskNames: false, hideQuotes: false };
function face(card: JudgmentCard, tone: RecapTone = "spicy", options: JudgmentShareOptions = plain) {
  const { container, unmount } = render(<article className={judgmentCardClass(card)}><JudgmentFace card={card} tone={tone} options={options} /></article>);
  return { article: container.firstElementChild as HTMLElement, unmount };
}
const of = <K extends JudgmentKind>(kind: K, deck = [...judgmentCards, scoreBreakdownCard]) => deck.find(card => card.kind === kind) as Extract<JudgmentCard, { kind: K }>;
const big = (article: HTMLElement) => article.querySelector(".flow-judge-big");

test("the deck fixture follows the contract order: 착한 짓 1·2위, 나쁜 짓 1·2위, the verdict, then the rest, with no score breakdown", () => {
  expect(judgmentCards.map(card => card.kind)).toEqual(["NICE_TOP", "NICE_TOP", "NAUGHTY_TOP", "NAUGHTY_TOP", "JUDGMENT", "ROOM_TITLES", "SCENE_OF_YEAR", "ACTIVITY", "RELATION", "GIFT_SENTENCE", "SHARE_SUMMARY", "GROUP_TABLE"]);
});

test.each(["NICE_TOP", "NAUGHTY_TOP"] as const)("every %s card shows its reason right under the title", kind => {
  for (const card of judgmentCards.filter(item => item.kind === kind)) {
    const { article, unmount } = face(card);
    const reason = article.querySelector(".flow-judge-reason");
    expect(reason).toHaveTextContent(`이유${card.kind === kind && "reason" in card ? card.reason : ""}`);
    const title = article.querySelector(".flow-judge-title");
    if (title) expect(title.compareDocumentPosition(reason!) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(reason!.compareDocumentPosition(big(article)!) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    unmount();
  }
});

test("a deed card from a link shared before reasons existed hides the reason row", () => {
  const { article } = face({ ...(of("NAUGHTY_TOP") as JudgmentCard), reason: undefined } as JudgmentCard);
  expect(article.querySelector(".flow-judge-reason")).toBeNull();
  expect(article).not.toHaveTextContent("이유");
});

test("the kicker names the side and its place: 나쁜 짓 1위 and 2위 like 착한 짓", () => {
  const names = judgmentCards.filter(card => card.kind === "NICE_TOP" || card.kind === "NAUGHTY_TOP").map(card => {
    const { container, unmount } = render(<article className={judgmentCardClass(card)}><JudgmentFace card={card} tone="spicy" options={plain} deck={judgmentCards} /></article>);
    const kicker = container.querySelector(".flow-recap-kicker.flow-recap-side");
    const name = [kicker?.classList.contains("is-naughty") ? "naughty" : "nice", kicker?.textContent];
    unmount();
    return name;
  });
  expect(names).toEqual([["nice", "착한 짓 1위"], ["nice", "착한 짓 2위"], ["naughty", "나쁜 짓 1위"], ["naughty", "나쁜 짓 2위"]]);
});

test.each([
  ["JUDGMENT", "72.40점", "약속 잡는 건 너, 정작 늦는 것도 너. 그래도 선물은 준다."],
  ["NICE_TOP", "약속 제안 19번", "거절은 받아 본 적 없다. 받아 줄 사람이 없었을 뿐."],
  ["NAUGHTY_TOP", "하루 넘긴 답장 23번", "'지금 봤어'가 23번. 산타도 지금 봤다."],
  ["SCORE_BREAKDOWN", "72.40점", "선물 컷 65점과 +7.40점 차이"],
  ["ROOM_TITLES", "1등/ 5명", "대화의 41%를 먼저 열었어요"],
  ["SCENE_OF_YEAR", "412개", "벌금 얘기 꺼낸 사람이 다음 날 20분 늦었다."],
  ["ACTIVITY", "밤 11시", "하루 중 제일 시끄러웠던 시간"],
  ["RELATION", "1,287번", "둘이 떠들 때 나머지 셋은 알림을 껐다."],
  ["GIFT_SENTENCE", null, "겨우 붙었다. 내년엔 답장부터 빨리 해라."],
  ["SHARE_SUMMARY", "72.40점", "방 안 칭호 · 선톡왕"],
  ["GROUP_TABLE", "5명의 판결", null],
] as Array<[JudgmentKind, string | null, string | null]>)("%s draws its kicker, one big number and its line", (kind, number, line) => {
  const card = of(kind);
  const { article } = face(card);
  expect(article).toHaveClass("flow-recap-card", "flow-judge-card", `is-${kind.toLowerCase().replaceAll("_", "-")}`);
  expect(article.querySelector(".flow-recap-kicker")).toHaveTextContent(judgmentCardName(card));
  expect(article.querySelectorAll(".flow-judge-big")).toHaveLength(number ? 1 : 0);
  if (number) expect(big(article)).toHaveTextContent(number);
  if (line) expect(article).toHaveTextContent(line);
  expect(article).not.toHaveTextContent(/null|undefined|NaN/);
});

test("the judgment card puts the verdict first, then the type, the score and the cut", () => {
  const { article } = face(of("JUDGMENT"));
  const copy = article.querySelector(".flow-judge-copy")!;
  expect(within(copy as HTMLElement).getByRole("heading", { level: 3 })).toHaveTextContent("착한 아이");
  expect(copy.querySelector(".flow-judge-verdict")!.compareDocumentPosition(big(article)!) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  expect(article).toHaveTextContent("총대 메는 애");
  expect(article).toHaveTextContent("선물 컷 65 · +7.40");
  expect(article).toHaveTextContent("우리 방 5명 중 2등 · 참가자 1,284명 중 311등");
  expect(article).toHaveClass("is-gift");
});

test("the gift sentence names the gift and its arrival to the minute", () => {
  const { article } = face(of("GIFT_SENTENCE"));
  expect(within(article).getByRole("heading", { level: 3 })).toHaveTextContent("에어팟 프로");
  expect(article.querySelector(".flow-judge-delivery")).toHaveTextContent("도착12월 25일 새벽 2:24");
});

test("a 나쁜 아이 deck says so and is sentenced to 석탄", () => {
  const judgment = face(of("JUDGMENT", naughtyJudgmentCards));
  expect(within(judgment.article).getByRole("heading", { level: 3 })).toHaveTextContent("나쁜 아이");
  expect(judgment.article).toHaveClass("is-coal");
  expect(judgment.article).toHaveTextContent("석탄 배송 확정");
  expect(judgment.article).toHaveTextContent("-6.70");
  judgment.unmount();
  const sentence = face(of("GIFT_SENTENCE", naughtyJudgmentCards));
  expect(within(sentence.article).getByRole("heading", { level: 3 })).toHaveTextContent("석탄");
  expect(sentence.article).toHaveClass("is-coal");
  expect(sentence.article).toHaveTextContent("석탄 한 덩이. 난방비는 아꼈다.");
  sentence.unmount();
  // Without a gift name the coal still shows.
  const nameless = face({ ...of("GIFT_SENTENCE", naughtyJudgmentCards), gift_name: null });
  expect(within(nameless.article).getByRole("heading", { level: 3 })).toHaveTextContent("석탄");
  nameless.unmount();
  const summary = face(of("SHARE_SUMMARY", naughtyJudgmentCards));
  expect(summary.article).toHaveClass("is-coal");
  expect(summary.article).toHaveTextContent("석탄 도착");
});

test("the tone picks the mild or spicy text, falling back to the other tone or the plain field", () => {
  const judgment = of("JUDGMENT");
  const mild = face(judgment, "mild");
  expect(mild.article).toHaveTextContent(judgment.type_line_mild!);
  expect(mild.article).not.toHaveTextContent(judgment.type_line_spicy!);
  mild.unmount();
  const onlySpicy = face({ ...of("RELATION"), line_mild: null }, "mild");
  expect(onlySpicy.article).toHaveTextContent("둘이 떠들 때 나머지 셋은 알림을 껐다.");
  onlySpicy.unmount();
  const plainLine = face({ ...of("RELATION"), line_mild: " ", line_spicy: "null", line: "평범한 한 줄" } as JudgmentCard, "spicy");
  expect(plainLine.article).toHaveTextContent("평범한 한 줄");
});

test("quotes carry the real date and speaker, and the share options mask speakers and hide quotes", () => {
  const top = face(of("NICE_TOP"));
  expect(top.article.querySelector("blockquote")).toHaveTextContent("토요일 7시 강남역 ㄱ? 내가 예약할게");
  expect(top.article.querySelector("figcaption")).toHaveTextContent("본인3월 16일 13:56");
  top.unmount();
  const hidden = face(of("NICE_TOP"), "spicy", { maskNames: false, hideQuotes: true });
  expect(hidden.article.querySelector("blockquote")).toBeNull();
  hidden.unmount();

  const table = face(of("GROUP_TABLE"));
  const speakers = () => Array.from(table.article.querySelectorAll("tbody th")).map(cell => cell.firstChild?.textContent);
  expect(speakers()).toEqual(["본인", "상대1", "상대2", "상대3", "상대4"]);
  table.unmount();
  const masked = face(of("GROUP_TABLE"), "spicy", { maskNames: true, hideQuotes: false });
  expect(Array.from(masked.article.querySelectorAll("tbody th")).map(cell => cell.firstChild?.textContent)).toEqual(["나", "○○", "○○", "○○", "○○"]);
  expect(masked.article).not.toHaveTextContent("상대");
  masked.unmount();

  const scene = face(of("SCENE_OF_YEAR"), "spicy", { maskNames: true, hideQuotes: false });
  expect(scene.article).not.toHaveTextContent("상대");
  expect(scene.article.querySelector(".flow-judge-dialogue")).toHaveTextContent("나7시 강남역 내가 예약함");
  scene.unmount();
  const sceneHidden = face(of("SCENE_OF_YEAR"), "spicy", { maskNames: false, hideQuotes: true });
  expect(sceneHidden.article.querySelector(".flow-judge-dialogue")).toBeNull();
  expect(big(sceneHidden.article)).toHaveTextContent("412개");
});

test("cards with every optional field missing or null print no null, undefined or NaN", () => {
  const nulls: JudgmentCard[] = [
    { kind: "JUDGMENT", gift_eligible: null, verdict_word: null, score: null, score_text: null, cut: null, cut_distance: null, type_title: null, type_line_mild: null, type_line_spicy: null, rank_label: null },
    { kind: "NICE_TOP", label: null, quote: null, sent_at: null, speaker: null, chip_text: null, line_mild: null, line_spicy: null },
    { kind: "NAUGHTY_TOP", label: "읽씹장인상", quote: "봤어", sent_at: "언젠가", speaker: null, chip_text: "undefined", line_mild: null, line_spicy: null },
    { kind: "SCORE_BREAKDOWN", items: [{ name: null, score: null, weight: null, contribution: null }], excluded: null, total: null, cut: null, cut_distance: null, formula: null },
    { kind: "ROOM_TITLES", headline: null, titles: [{ title: "수다왕", rank: null, of: null, value_text: null }, { title: null, rank: 1, of: 2, value_text: null }] },
    { kind: "SCENE_OF_YEAR", date: null, message_count: null, lines: [{ speaker: null, text: "안녕", sent_at: null }, { speaker: "상대1", text: null, sent_at: null }], line_mild: null, line_spicy: null },
    { kind: "ACTIVITY", big_value: null, big_label: null, months: null, hours: [{ hour: 1, count: null }] },
    { kind: "RELATION", partner: null, exchange_count: null, median_reply_minutes: null, line_mild: null, line_spicy: null },
    { kind: "GIFT_SENTENCE", gift_eligible: null, gift_name: null, delivery_label: null, sentence_line_mild: null, sentence_line_spicy: null },
    { kind: "SHARE_SUMMARY", verdict_word: null, type_title: null, headline_title: null, score_text: null, nice_label: null, naughty_label: null, delivery_label: null },
    { kind: "GROUP_TABLE", rows: [{ speaker: "상대1", verdict_word: null, score_text: null, type_title: null, is_self: false }, { speaker: null, verdict_word: null, score_text: null, type_title: null, is_self: true }], basis: null },
  ] as unknown as JudgmentCard[];
  for (const card of nulls) {
    for (const options of [plain, { maskNames: true, hideQuotes: true }]) {
      const { article, unmount } = face(card, "mild", options);
      expect(article, card.kind).not.toHaveTextContent(/null|undefined|NaN/);
      expect(article.querySelector(".flow-recap-kicker")).toHaveTextContent(judgmentCardName(card));
      unmount();
    }
  }
  // Even bare cards with only a kind render.
  for (const kind of judgmentCards.map(card => card.kind)) {
    const { article, unmount } = face({ kind } as JudgmentCard);
    expect(article, kind).not.toHaveTextContent(/null|undefined|NaN/);
    unmount();
  }
  expect(screen.queryByText(/null|undefined/)).toBeNull();
});

test("SHARE_SUMMARY carries the deck's real NICE_TOP and NAUGHTY_TOP quotes, and 인용문 숨기기 drops them", () => {
  const summary = of("SHARE_SUMMARY");
  const shown = render(<article><JudgmentFace card={summary} tone="spicy" options={plain} deck={judgmentCards} /></article>);
  expect(shown.container.querySelectorAll(".flow-judge-sides q")).toHaveLength(2);
  expect(shown.container).toHaveTextContent("토요일 7시 강남역 ㄱ? 내가 예약할게");
  shown.unmount();
  const hidden = render(<article><JudgmentFace card={summary} tone="spicy" options={{ maskNames: false, hideQuotes: true }} deck={judgmentCards} /></article>);
  expect(hidden.container.querySelectorAll(".flow-judge-sides q")).toHaveLength(0);
  expect(hidden.container).toHaveTextContent("약속발사상");
});

test("SCORE_BREAKDOWN prints weights as the formula's percent and JUDGMENT prefers cut_distance_text", () => {
  const breakdown = face(of("SCORE_BREAKDOWN"));
  expect(breakdown.article).toHaveTextContent("80 × 30%");
  breakdown.unmount();
  const judgment = face({ ...of("JUDGMENT"), cut_distance: 7.4, cut_distance_text: "+5.63" });
  expect(judgment.article.querySelector(".flow-judge-chip")).toHaveTextContent("선물 컷 65 · +5.63");
});
