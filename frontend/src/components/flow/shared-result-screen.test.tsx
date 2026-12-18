import { act, fireEvent, render, screen, within } from "@testing-library/react";
import { afterEach, expect, test, vi } from "vitest";
import type { JudgmentCard, RecapTone } from "@/lib/results";
import { getPublicShare, shareMetaText, type PublicShare, type SharedCard } from "@/lib/shared-result";
import { judgmentCards, scoreBreakdownCard } from "@/test/judgment-deck";
import { JudgmentFace, judgmentCardClass } from "./judgment-cards";
import { sharedDeckOf } from "./shared-deck";
import { SharedResultMissing, SharedResultScreen } from "./shared-result-screen";

vi.mock("next/navigation", () => ({ useRouter: () => ({ push: vi.fn() }), usePathname: () => "/s/token", useSearchParams: () => new URLSearchParams() }));

const PUBLIC_DELIVERY = "12월 25일";

/**
 * What the backend stores for each result-page judgment card (RecapXxxCard.toDeckCard, card revision 22) and sends through
 * GET /v1/public/shares/{token}: partner lines dropped from the scene, delivery only as a date, the spicy line as `line`.
 */
function snapshotOf(card: JudgmentCard, index: number): SharedCard {
  const common = { index, kind: card.kind, score_text: "72.40", rank: 311, top_percent: null, rank_label: "참가자 1,284명 중 311등" };
  switch (card.kind) {
    case "JUDGMENT": return { ...common, verdict: card.verdict_word, passed: card.gift_eligible, gift_eligible: card.gift_eligible, cut_distance: card.cut_distance_text, title: card.type_title, line: card.type_line_spicy, details: [card.rank_label] };
    case "NICE_TOP":
    case "NAUGHTY_TOP": return { ...common, label: card.label, title: card.label, quote: card.quote, chip_text: card.chip_text, line: card.line_spicy, sent_at: card.sent_at, reason: card.reason };
    case "SCORE_BREAKDOWN": return { ...common, title: "72.40", cut_distance: card.cut_distance, items: card.items, excluded: card.excluded, weight_sum: card.weight_sum, formula: card.formula, details: ["공감 80 × 30", card.formula] };
    case "ROOM_TITLES": return { ...common, title: card.headline, titles: card.titles, details: ["선톡왕 5명 중 1위 · 대화의 41%를 먼저 열었어요"] };
    case "SCENE_OF_YEAR": return { ...common, title: card.date, message_count: card.message_count, line: card.line_spicy, lines: card.lines?.filter(line => line.speaker === "본인") };
    case "ACTIVITY": return { ...common, title: card.big_value, big_value: card.big_value, details: [card.big_label], months: card.months, hours: card.hours };
    case "RELATION": return { ...common, title: card.partner, line: card.line_spicy, exchange_count: card.exchange_count, median_reply_minutes: card.median_reply_minutes, details: ["주고받은 횟수 1287번"] };
    case "GIFT_SENTENCE": return { ...common, passed: card.gift_eligible, gift_eligible: card.gift_eligible, title: card.gift_name, line: card.sentence_line_spicy, delivery_label: PUBLIC_DELIVERY };
    case "SHARE_SUMMARY": return { ...common, verdict: card.verdict_word, title: card.type_title, headline_title: card.headline_title, nice_label: card.nice_label, naughty_label: card.naughty_label, delivery_label: PUBLIC_DELIVERY };
    case "GROUP_TABLE": return { ...common, title: "5명", rows: card.rows, basis: card.basis };
  }
}

const sharedCards = judgmentCards.map(snapshotOf);
const share = (overrides: Partial<PublicShare> = {}): PublicShare => ({
  nickname: "루돌프인턴", score_text: "72.40", rank: 311, tied: false, verdict: "착한 아이", comment: "선물은 준다", eta_date: "2026-12-25", stage: "PREVIEW",
  archetype_name: "총대 메는 애", top_percent: null, quote: null, shared_at: "2026-12-15T03:00:00Z", skin: "GIFT", cards: sharedCards,
  url: "https://santacut.me/s/token", image_url: "https://santacut.me/s/token/image.png", ...overrides,
});

function faceHtml(card: JudgmentCard, deck: JudgmentCard[], tone: RecapTone = "spicy") {
  const { container, unmount } = render(<article className={judgmentCardClass(card)}><JudgmentFace card={card} tone={tone} options={{ maskNames: false, hideQuotes: false }} deck={deck} /></article>);
  const html = container.innerHTML;
  unmount();
  return html;
}

test.each(["JUDGMENT", "NICE_TOP", "NAUGHTY_TOP", "ROOM_TITLES", "ACTIVITY", "RELATION", "GROUP_TABLE"])(
  "a shared %s card draws exactly the result page's card", kind => {
    const shared = sharedDeckOf(sharedCards).judgment;
    for (const [index, card] of judgmentCards.entries()) {
      if (card.kind === kind) expect(faceHtml(shared[index], shared)).toBe(faceHtml(card, judgmentCards));
    }
  });

test("shared 착한 짓·나쁜 짓 cards show their reason; links shared before reasons existed hide the row", () => {
  const shared = sharedDeckOf(sharedCards).judgment;
  const naughty = shared.findIndex(card => card.kind === "NAUGHTY_TOP");
  expect(faceHtml(shared[naughty], shared)).toContain("질문에 답을 하루 넘게 미룸. 이 행동이 존중 점수를 깎았어요.");
  const old = sharedDeckOf(sharedCards.map(card => ({ ...card, reason: undefined }))).judgment;
  expect(faceHtml(old[naughty], old)).not.toContain("flow-judge-reason");
});

test("a score breakdown card from a link shared before it left the deck still draws like the result page did", () => {
  const deck = [...judgmentCards, scoreBreakdownCard];
  const shared = sharedDeckOf(deck.map(snapshotOf)).judgment;
  expect(faceHtml(shared[deck.length - 1], shared)).toBe(faceHtml(scoreBreakdownCard, deck));
});

test("the shared scene keeps only the owner's own lines and the sentence and summary show the arrival as a date only", () => {
  const shared = sharedDeckOf(sharedCards).judgment;
  const scene = faceHtml(shared.find(card => card.kind === "SCENE_OF_YEAR")!, shared);
  expect(scene).toContain("7시 강남역 내가 예약함");
  expect(scene).not.toContain("야 다들 내일 몇 시?");
  expect(scene).not.toContain("오 역시 총대");
  for (const kind of ["GIFT_SENTENCE", "SHARE_SUMMARY"]) {
    const html = faceHtml(shared.find(card => card.kind === kind)!, shared);
    expect(html).toContain(PUBLIC_DELIVERY);
    expect(html).not.toContain("2:24");
  }
});

test("the share page shows the owner's deck read-only: no tone switch, save, share, toggles or link tools", () => {
  render(<SharedResultScreen share={share()} />);
  expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent("루돌프인턴의 산타컷");
  const deck = screen.getByRole("region", { name: "팩폭 산타 카드" });
  expect(within(deck).getByRole("group", { name: /카드를 눌러 넘겨요/ })).toHaveTextContent("착한 짓 1위");
  for (const name of [/매운맛|순한맛/, /자동 넘김/, /이 카드 공유/, /이 카드 저장/, /개별 저장/, /이름 가리기/, /인용문 숨기기/, /링크/, /결론 카드 공유하기/]) {
    expect(screen.queryByRole("button", { name })).not.toBeInTheDocument();
  }
  expect(within(deck).getByRole("group", { name: /카드를 눌러 넘겨요/ })).toHaveTextContent("약속발사상");
  fireEvent.click(within(deck).getByRole("button", { name: "다음 →" }));
  expect(within(deck).getByRole("group", { name: /카드를 눌러 넘겨요/ })).toHaveTextContent("착한 짓 2위");
  expect(screen.getByRole("link", { name: /나도 산타컷 받아보기/ })).toHaveAttribute("href", "/start");
  expect(screen.queryByRole("link", { name: /결론 카드 공유하기/ })).not.toBeInTheDocument();
});

test("like the result page, the gift verdict sits above the deck with the arrival as a date and no delivery order", () => {
  render(<SharedResultScreen share={share()} />);
  const verdict = screen.getByRole("region", { name: "산타 판정" });
  expect(verdict).toHaveTextContent("착한 아이");
  expect(verdict).toHaveTextContent("72.40점");
  expect(verdict).toHaveTextContent(`선물 도착 예정${PUBLIC_DELIVERY}`);
  expect(verdict).not.toHaveTextContent("선물 순서");
  expect(verdict.textContent).not.toMatch(/\d+:\d{2}/);
});

test("the deck does not move on by itself", () => {
  vi.useFakeTimers();
  try {
    render(<SharedResultScreen share={share()} />);
    const stage = screen.getByRole("group", { name: /카드를 눌러 넘겨요/ });
    act(() => { vi.advanceTimersByTime(60_000); });
    expect(stage).toHaveTextContent("착한 짓 1위");
    expect(screen.getByRole("progressbar", { name: "카드 진행" })).toHaveAttribute("aria-valuenow", "1");
  } finally {
    vi.useRealTimers();
  }
});

test("two 착한 짓 and two 나쁜 짓 cards are numbered 1위 and 2위 as on the result page", () => {
  render(<SharedResultScreen share={share()} />);
  fireEvent.click(screen.getByRole("button", { name: /목차/ }));
  const contents = screen.getByLabelText("카드 목차");
  const names = within(contents).getAllByRole("button").map(button => button.textContent);
  expect(names.slice(0, 5)).toEqual(["01착한 짓 1위", "02착한 짓 2위", "03나쁜 짓 1위", "04나쁜 짓 2위", "05산타의 판정"]);
  fireEvent.click(within(contents).getByRole("button", { name: /나쁜 짓 2위/ }));
  const stage = screen.getByRole("group", { name: /카드를 눌러 넘겨요/ });
  expect(stage).toHaveTextContent("나쁜 짓 2위");
  expect(stage).toHaveTextContent("협력 보충상");
  expect(stage.querySelector("article")).toHaveAttribute("aria-label", expect.stringContaining("나쁜 짓 2위"));
  expect(stage.querySelector(".flow-recap-kicker.flow-recap-side.is-naughty")).toHaveTextContent("나쁜 짓 2위");
});

test("the score card shows the arrival date without a time and the owner's line only when they chose to share it", () => {
  const { unmount } = render(<SharedResultScreen share={share()} />);
  expect(screen.getByText("◉‿◉").closest(".flow-result-card")).toHaveTextContent("선물 도착 예정12월 25일");
  expect(screen.queryByText(/님의 한마디/)).not.toBeInTheDocument();
  unmount();
  render(<SharedResultScreen share={share({ quote: "올해도 고마웠어" })} />);
  expect(screen.getByText(/루돌프인턴 님의 한마디 · “올해도 고마웠어”/)).toBeInTheDocument();
});

test("an older deck (deck v2 snapshot) still draws with the result page's card faces", () => {
  const cards: SharedCard[] = [
    { index: 0, kind: "REASON", score_text: "72.40", rank: 3, rank_label: "전국 3등", ordinal: 1, label: "칭찬폭격상", quote: "너 진짜 최고다", chip_text: "고마워 14번", line: "칭찬은 아끼지 않았다", side: "NICE", kicker: "착한 짓 1" },
    { index: 1, kind: "VERDICT", score_text: "72.40", rank: 3, rank_label: "전국 3등", verdict: "착한 아이", passed: true, grade: "선물 확정", cut_distance: "+7.40", verdict_line: "올해는 붙었다", delivery_label: PUBLIC_DELIVERY, gift_eligible: true, stamp: "산타 확인" },
  ];
  render(<SharedResultScreen share={share({ cards })} />);
  const stage = screen.getByRole("group", { name: /카드를 눌러 넘겨요/ });
  expect(stage).toHaveTextContent("칭찬폭격상");
  fireEvent.click(screen.getByRole("button", { name: "다음 →" }));
  expect(stage).toHaveTextContent("착한 아이");
  expect(stage).toHaveTextContent(`선물 도착 예정 ${PUBLIC_DELIVERY}`);
});

test("a link without a deck shows the result summary open, like the result page before cards", () => {
  render(<SharedResultScreen share={share({ cards: null, skin: null })} />);
  expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent("산타의 판정이도착했습니다.");
  expect(screen.queryByRole("region", { name: "팩폭 산타 카드" })).not.toBeInTheDocument();
  expect(screen.getByText("72.40").closest("details")).toHaveAttribute("open");
});

test("a revoked or missing link says it can no longer be seen", () => {
  render(<SharedResultMissing />);
  expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent("더 이상 볼 수 없는결과예요.");
});

afterEach(() => { vi.unstubAllGlobals(); });

test("getPublicShare reads the public endpoint, maps 404 to null and never calls it for a malformed token", async () => {
  const token = "a".repeat(43);
  const fetchMock = vi.fn(async () => new Response(JSON.stringify(share()), { status: 200 }));
  vi.stubGlobal("fetch", fetchMock);
  expect(await getPublicShare("bad")).toBeNull();
  expect(fetchMock).not.toHaveBeenCalled();
  expect((await getPublicShare(token))?.nickname).toBe("루돌프인턴");
  expect(fetchMock).toHaveBeenCalledWith(expect.stringMatching(new RegExp(`/v1/public/shares/${token}$`)), expect.anything());
  vi.stubGlobal("fetch", vi.fn(async () => new Response("{}", { status: 404 })));
  expect(await getPublicShare("b".repeat(43))).toBeNull();
});

test("link previews use the backend share page's title and description", () => {
  expect(shareMetaText(share({ tied: true }))).toEqual({ title: "루돌프인턴 · 산타컷 72.40점 · 총대 메는 애", description: "참가자 1,284명 중 공동 311위 · 선물 도착 예정 2026년 12월 25일 · 착한 아이" });
});
