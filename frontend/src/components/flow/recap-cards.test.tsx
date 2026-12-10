import { render, screen, within } from "@testing-library/react";
import { expect, test } from "vitest";
import type { RecapCard } from "@/lib/results";
import { bands, cards, highlights, top } from "@/test/recap-deck";
import { deckDelivery, deckRankLabel, RecapFace, recapCardClass } from "./recap-cards";

// Card faces are no longer shown on screen; they are what the saved and shared PNGs are drawn from.
function renderFace(card: RecapCard, deck: RecapCard[] = cards, { skin = "GIFT", pending = false } = {}) {
  const { container } = render(<article className={recapCardClass(card, skin)}>
    <RecapFace card={card} deckRank={deckRankLabel(deck)} skin={skin} pending={pending} delivery={deckDelivery(deck)} />
  </article>);
  return container.querySelector<HTMLElement>(".flow-recap-card")!;
}

test("every v2 card kind draws its kicker, the rank bar and every server line", () => {
  const expectations: Array<[string, string[]]> = [
    ["올해의 숫자", ["올해 단톡방에 보낸 말풍선은…", "3,412개", "방 평균의 2.4배 · 5명 중 1위", "최장 23일 연속 단톡 출근", "조용할 틈을 안 주는 타입"]],
    ["올해의 기록", ["밤 11시", "자기 전 수다가 하루 중 최고치", "새벽 비율 31%", "내일의 나한테 졸음 떠넘김"]],
    ["올해의 기록", ["'ㄱ?' 19번", "방 평균의 4.4배", "2위 '진짜' 12번"]],
    ["산타 픽 · 인정 부문", ["○○이는 언제 가능?", "내 최다 입버릇", "약속발사상"]],
    ["산타 픽 · 뻔뻔 부문", ["'고마워' 0번", "감사품절상"]],
    ["올해의 단톡 캐릭터", ["약속 발사대", "설명은 길게 하고 답장은 짧게 닫는 사람.", "최고 17연타", "평균 11자", "호들갑 원탑", "이 유형 12%"]],
    ["최종 판정", ["그래서 산타의 올해 판정은…", "착한 아이", "겨우 실었다", "물음표 들고 겨우 통과한 한 해", "12월 25일 새벽 굴뚝 도착"]],
    ["결론", ["굴뚝에 걸쳐서 통과", "약속 발사대 · 호들갑 원탑", "약속은 네가 쏘고 선물은 산타가.", "새벽", "#산타컷 #걸쳐서통과"]],
  ];
  for (const [index, [kicker, texts]] of expectations.entries()) {
    const face = renderFace(cards[index]);
    expect(face.querySelector(".flow-recap-card-top")).toHaveTextContent("참가자 126,000명 중 48,213등 · 상위 38%");
    expect(face.querySelector(".flow-recap-kicker")).toHaveTextContent(kicker);
    for (const text of texts) expect(within(face).getAllByText(text).length).toBeGreaterThan(0);
    expect(face).not.toHaveTextContent(/GIFT|COAL/);
    face.parentElement!.remove();
  }
});

test("supporting facts draw as a dot list and the catchphrase TOP 5 as a numbered chart", () => {
  const numbers = { ...cards[0], details: ["이 방 참여자 5명 중 1위", "제일 바쁜 달 8월 · 40개"] } as RecapCard;
  expect(renderFace(numbers)).toHaveClass("is-dense");
  expect(within(screen.getByRole("list", { name: "보조 기록" })).getAllByRole("listitem").map(item => item.textContent)).toEqual(["이 방 참여자 5명 중 1위", "제일 바쁜 달 8월 · 40개"]);
  const habit = { ...cards[2], ranking: ["'ㄱ?' 19번", "'진짜' 12번", "'ㅇㅋ' 9번", "'헐' 7번", "'빨리' 5번"], details: ["ㅋㅎ 4,210개", "최고 17연타"] } as RecapCard;
  const face = renderFace(habit);
  const rows = within(within(face).getByRole("list", { name: "입버릇 TOP 5" })).getAllByRole("listitem");
  expect(rows.map(row => row.textContent)).toEqual(["1'ㄱ?'19번", "2'진짜'12번", "3'ㅇㅋ'9번", "4'헐'7번", "5'빨리'5번"]);
  expect(rows[0]).toHaveClass("is-top");
  expect(within(within(face).getByRole("list", { name: "보조 기록" })).getAllByRole("listitem")).toHaveLength(2);
  const plain = renderFace(cards[1]);
  expect(within(plain).queryByRole("list", { name: "입버릇 TOP 5" })).toBeNull();
  expect(within(plain).queryByRole("list", { name: "보조 기록" })).toBeNull();
});

test("null lines leave no empty slots and a missing chart pulls the lines up", () => {
  const numbers = renderFace({ ...cards[0], comparison: null, streak_line: null, longest_streak_days: null } as RecapCard);
  expect(numbers.querySelector(".flow-recap-boxcap.is-accent")).toBeNull();
  expect(numbers.querySelector(".flow-recap-streak")).toBeNull();
  expect(numbers).toHaveTextContent("3,412개");
  const stat = renderFace({ ...cards[1], chart: null, comparison: null, secondary_line: null } as RecapCard);
  expect(stat.querySelector(".flow-recap-bars")).toBeNull();
  expect(stat.querySelector(".flow-recap-secondary")).toBeNull();
  const persona = renderFace({ ...cards[5], persona_line: null, traits: [], hero_quote: null, hero_chip_text: null, type_percent: null } as RecapCard);
  expect(persona.querySelector(".flow-recap-traits")).toBeNull();
  expect(persona.querySelector(".flow-recap-persona-line")).toBeNull();
  expect(persona.querySelector(".flow-recap-bubble")).toBeNull();
  const conclusion = renderFace({ ...cards[7], highlights: [], hero_quote: null, hero_chip_text: null, santa_memo: undefined } as RecapCard);
  expect(within(conclusion).queryByRole("definition")).toBeNull();
  expect(conclusion.querySelector(".flow-recap-highlights")).toBeNull();
  for (const face of [numbers, stat, persona, conclusion]) expect(face.querySelectorAll(".flow-recap-copy > :empty")).toHaveLength(0);
});

test("the stat chart lights only the highlight bar and unknown stats keep the same shape", () => {
  renderFace(cards[1]);
  const bars = screen.getByRole("img", { name: "시간대별 말풍선 막대 그래프" }).querySelectorAll("i");
  expect(bars).toHaveLength(24);
  expect(Array.from(bars).filter(bar => bar.classList.contains("is-current")).map(bar => Array.from(bars).indexOf(bar))).toEqual([23]);
  const future = renderFace({ ...cards[1], index: 2, stat: "FUTURE_STAT", reveal: "SPARKLE", big_value: "42회", chart: { type: "bar12", values: [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12], highlight: 4 } } as RecapCard);
  expect(future.querySelector(".flow-recap-kicker")).toHaveTextContent("올해의 기록");
  expect(future).toHaveTextContent("42회");
  expect(future.querySelector(".flow-recap-big")).toHaveClass("is-plain");
  expect(screen.getByRole("img", { name: "달별 말풍선 막대 그래프" }).querySelectorAll("i.is-current")).toHaveLength(1);
});

test("the verdict mini table lights only the current band", () => {
  const face = renderFace(cards[6]);
  const current = screen.getByRole("list", { name: "산타컷 구간표" }).querySelectorAll("[aria-current=true]");
  expect(current).toHaveLength(1);
  expect(current[0]).toHaveTextContent("굴뚝에 걸쳐서 통과");
  expect(current[0]).toHaveTextContent("나 72.40점");
  expect(screen.getByText("선물 컷 65")).toBeInTheDocument();
  expect(face.querySelector(".flow-recap-rank-chip.is-big")).toHaveTextContent("참가자 126,000명 중 48,213등 · 상위 38%");
});

test("the below-cut deck keeps the server words and never draws the delivery chip", () => {
  const coalBands = bands.map(band => ({ ...band, current: band.code === "COAL" }));
  const verdict = { ...cards[6], verdict: "내년 유망주", passed: false, grade: "대기만성형", grade_code: "COAL", stamp: "크게 될 상", delivery_eta: null, delivery_label: null, delivery_note: "선물은 내년 크리스마스로 예약됨", band_position: 5, bands: coalBands } as RecapCard;
  const keep = { ...cards[3], kind: "KEEP", kicker: "산타 픽 · 의외 부문", index: 1 } as RecapCard;
  const deck = [cards[4], keep, verdict];
  const cut = renderFace(cards[4], deck, { skin: "COAL" });
  expect(cut.querySelector(".flow-recap-kicker")).toHaveTextContent("산타 픽 · 뻔뻔 부문");
  expect(within(cut).getByText("'고마워' 0번")).toHaveClass("is-giant");
  expect(renderFace(keep, deck, { skin: "COAL" }).querySelector(".flow-recap-kicker")).toHaveTextContent("산타 픽 · 의외 부문");
  const face = renderFace(verdict, deck, { skin: "COAL" });
  expect(face).toHaveClass("is-coal");
  expect(face).toHaveTextContent("내년 유망주");
  expect(face).toHaveTextContent("선물은 내년 크리스마스로 예약됨");
  expect(face).not.toHaveTextContent(/굴뚝 도착|석탄|COAL/);
});

test("the conclusion card shows the verdict delivery, or the server note when there is no delivery time", () => {
  const face = renderFace(cards[7]);
  expect(face.querySelector(".flow-arrival-date")).toHaveTextContent("12월 25일");
  expect(face.querySelector(".flow-arrival-time")).toHaveTextContent("새벽");
  expect(face.querySelector(".flow-arrival-gift")).toBeInTheDocument();
  const verdict = { ...cards[6], delivery_eta: null, delivery_label: null, delivery_note: "선물은 내년 크리스마스로 예약됨" } as RecapCard;
  const deferred = renderFace(cards[7], [verdict, cards[7]], { skin: "COAL" });
  expect(deferred.querySelector(".flow-arrival-note")).toHaveTextContent("선물은 내년 크리스마스로 예약됨");
  expect(deferred.querySelector(".flow-arrival-time")).toBeNull();
});

test("conclusion highlights draw 0 to 6 cells, switching to a denser grid past four", () => {
  const six = [...highlights, { label: "최장 말풍선", value: "26자" }, { label: "출석", value: "187일" }];
  const face = renderFace({ ...cards[7], highlights: six } as RecapCard, [{ ...cards[7], highlights: six } as RecapCard]);
  const grid = face.querySelector<HTMLElement>(".flow-recap-highlights")!;
  expect(grid).toHaveClass("is-dense");
  expect(within(grid).getAllByRole("definition").map(cell => cell.textContent)).toEqual(six.map(item => item.value));
  expect(face).toHaveTextContent("내년에도 'ㄱ?' 보이면 산타가 먼저 알아본다.");
});

test("evidence without a kicker falls back to 산타 픽", () => {
  expect(renderFace({ ...cards[4], kicker: undefined } as RecapCard).querySelector(".flow-recap-kicker")).toHaveTextContent(/^산타 픽$/);
});

test("rank text always comes from the server label, borrowed from the deck or held by a skeleton", () => {
  const small = cards.map(item => ({ ...item, top_percent: null, rank_label: "참가자 4명 중 2등" }) as RecapCard);
  for (const item of small) {
    const face = renderFace(item, small);
    expect(face.querySelector(".flow-recap-card-top")).toHaveTextContent("참가자 4명 중 2등");
    face.parentElement!.remove();
  }
  const pending = cards.map(item => ({ ...item, rank: null, rank_label: "곧 나올 등수", top_percent: null }) as RecapCard);
  expect(renderFace(pending[0], pending, { pending: true }).querySelector(".flow-recap-card-top .is-pending")).toHaveTextContent("곧 나올 등수");
  const unlabeled = cards.map(item => ({ ...item, rank: 2, top_percent: 12, rank_label: undefined }) as RecapCard);
  for (const item of unlabeled) {
    const face = renderFace(item, unlabeled);
    expect(within(face).getAllByRole("img", { name: "순위 계산 중" })[0]).toHaveClass("flow-recap-rank-skeleton");
    expect(face).not.toHaveTextContent(/전국|상위 12%/);
    face.parentElement!.remove();
  }
  const mixed = cards.map((item, index) => ({ ...item, rank: 2, top_percent: 12, rank_label: index === 3 ? "참가자 4명 중 2등" : null }) as RecapCard);
  expect(renderFace(mixed[0], mixed).querySelector(".flow-recap-card-top")).toHaveTextContent("참가자 4명 중 2등");
  expect(renderFace(mixed[6], mixed).querySelector(".flow-recap-rank-chip.is-big")).toHaveTextContent("참가자 4명 중 2등");
  expect(screen.queryByText(/전국 2등/)).not.toBeInTheDocument();
});

test("a deck saved before v2 still draws its cutline card", () => {
  const legacy: RecapCard = { ...top, index: 1, kind: "CUTLINE", total: 126000, grade: "굴뚝에 걸쳐서 통과", grade_code: "SCRAPED_THROUGH", band_detail: "바지 걸렸는데 통과", band_position: 2, bands };
  renderFace(legacy);
  const current = screen.getByRole("list", { name: "산타컷 구간표" }).querySelectorAll("[aria-current=true]");
  expect(current).toHaveLength(1);
  expect(current[0]).toHaveTextContent("나 72.40점");
});
