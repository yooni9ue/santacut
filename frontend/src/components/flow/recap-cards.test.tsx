import { render, screen, within } from "@testing-library/react";
import { expect, test } from "vitest";
import { evidenceSide, sentAtLabel, type AnalysisScope, type RecapCard } from "@/lib/results";
import { bands, cards, top } from "@/test/recap-deck";
import { CoverFace, deckRankLabel, giftLine, RecapFace, recapCardClass, recapListName } from "./recap-cards";

// Card faces as the deck, the saved PNGs and the shared images draw them.
function renderFace(card: RecapCard, deck: RecapCard[] = cards, { skin = "GIFT", pending = false, giftEligible = undefined as boolean | undefined } = {}) {
  const { container } = render(<article className={recapCardClass(card, skin)}>
    <RecapFace card={card} deckRank={deckRankLabel(deck)} skin={skin} pending={pending} gift={giftLine(card, { cards: deck, skin, gift_eligible: giftEligible })} />
  </article>);
  return container.querySelector<HTMLElement>(".flow-recap-card")!;
}

test("every card kind draws its kicker, the rank bar and every server line", () => {
  const expectations: Array<[string, string[]]> = [
    ["올해의 숫자", ["올해 단톡방에 보낸 말풍선은…", "3,412개", "방 평균의 2.4배 · 5명 중 1위", "최장 23일 연속 단톡 출근", "조용할 틈을 안 주는 타입"]],
    ["올해의 기록", ["밤 11시", "자기 전 수다가 하루 중 최고치", "새벽 비율 31%", "내일의 나한테 졸음 떠넘김"]],
    ["올해의 기록", ["'ㄱ?' 19번", "방 평균의 4.4배", "2위 '진짜' 12번"]],
    ["착한 짓", ["○○이는 언제 가능?", "'ㄱ?' 19번", "내 최다 입버릇", "약속발사상", "3월 16일 13:56", "판은 늘 여기서 열렸다. 거절은 받아 본 적 없다."]],
    ["나쁜 짓", ["물음표 살포율 34%", "물음표장인상", "답장 대신 물음표가 먼저 갔다."]],
    ["올해의 단톡 캐릭터", ["약속 발사대", "설명은 길게 하고 답장은 짧게 닫는 사람.", "최고 17연타", "평균 11자", "호들갑 원탑", "이 유형 12%"]],
    ["최종 판정", ["그래서 산타의 올해 판정은…", "착한 아이", "겨우 실었다", "물음표 들고 겨우 통과한 한 해", "선물 도착 예정 12월 25일 새벽"]],
    ["", ["착한 아이", "선물 도착 예정 12월 25일 새벽", "굴뚝에 걸쳐서 통과", "약속 발사대", "약속발사상", "물음표장인상"]],
  ];
  for (const [index, [kicker, texts]] of expectations.entries()) {
    const face = renderFace(cards[index]);
    // The summary poster prints the rank in its ledger and needs no kicker; every other card carries both up top.
    expect(face.querySelector(kicker ? ".flow-recap-card-top" : ".flow-concl-facts")).toHaveTextContent("참가자 126,000명 중 48,213등 · 상위 38%");
    if (kicker) expect(face.querySelector(".flow-recap-kicker")).toHaveTextContent(kicker);
    else expect(face.querySelector(".flow-recap-kicker")).toBeNull();
    for (const text of texts) expect(within(face).getAllByText(text).length).toBeGreaterThan(0);
    expect(face).not.toHaveTextContent(/GIFT|COAL|null|undefined/);
    face.parentElement!.remove();
  }
});

test("good and naughty deeds look apart by side: tag word, mark and card class, not color alone", () => {
  const nice = renderFace(cards[3]);
  expect(nice).toHaveClass("is-side-nice");
  const niceTag = nice.querySelector(".flow-recap-kicker")!;
  expect(niceTag).toHaveClass("flow-recap-side", "is-nice");
  expect(niceTag).toHaveTextContent(/^착한 짓$/);
  expect(niceTag.querySelector("svg.flow-side-mark")).not.toBeNull();
  expect(nice.querySelector(".flow-recap-art.is-side svg")).not.toBeNull();
  const naughty = renderFace(cards[4]);
  expect(naughty).toHaveClass("is-side-naughty");
  expect(naughty).not.toHaveClass("is-side-nice");
  expect(naughty.querySelector(".flow-recap-kicker")).toHaveClass("flow-recap-side", "is-naughty");
  expect(naughty.querySelector(".flow-recap-kicker")).toHaveTextContent(/^나쁜 짓$/);
  // The side wins over the deck skin: a naughty card in a gift deck and a good one in a coal deck keep their side look.
  expect(renderFace(cards[3], cards, { skin: "COAL" })).toHaveClass("is-side-nice", "is-coal");
});

test("without a side the kind decides it, and old category kickers stay behind the side word", () => {
  expect(evidenceSide({ kind: "REASON" })).toBe("NICE");
  expect(evidenceSide({ kind: "KEEP", side: null })).toBe("NICE");
  expect(evidenceSide({ kind: "CUT" })).toBe("NAUGHTY");
  expect(evidenceSide({ kind: "CUT", side: "NICE" })).toBe("NICE");
  const legacyCut = { ...cards[4], side: undefined, kicker: "산타 픽 · 명장면 부문" } as RecapCard;
  const face = renderFace(legacyCut);
  expect(face).toHaveClass("is-side-naughty");
  expect(face.querySelector(".flow-recap-kicker")).toHaveTextContent("나쁜 짓 · 산타 픽 · 명장면 부문");
  const legacyKeep = { ...cards[3], kind: "KEEP", side: undefined, kicker: undefined } as RecapCard;
  expect(renderFace(legacyKeep, cards, { skin: "COAL" }).querySelector(".flow-recap-kicker")).toHaveTextContent(/^착한 짓$/);
  expect(recapListName({ ...cards[3], kicker: "착한 짓 2" } as RecapCard)).toBe("착한 짓 2 · 약속발사상");
});

test("a deed card without a quote shows the count big; missing note, date or line leave no slot and never print null", () => {
  const bare = { ...cards[3], quote: null, chip_note: null, line: null, sent_at: null } as RecapCard;
  const face = renderFace(bare);
  expect(within(face).getByText("'ㄱ?' 19번")).toHaveClass("is-giant");
  expect(face.querySelector(".flow-recap-bubble")).toBeNull();
  expect(face.querySelector(".flow-recap-chip-note")).toBeNull();
  expect(face.querySelector(".flow-recap-sent")).toBeNull();
  expect(face.querySelector(".flow-recap-line")).toBeNull();
  expect(face.querySelectorAll(".flow-recap-copy > :empty")).toHaveLength(0);
  expect(face).not.toHaveTextContent(/null|undefined/);
  const quoted = renderFace(cards[3]);
  expect(within(quoted).getByText("○○이는 언제 가능?")).toHaveClass("flow-recap-bubble");
  expect(within(quoted).getByText("'ㄱ?' 19번")).not.toHaveClass("is-giant");
  expect(quoted.querySelector(".flow-recap-sent time")).toHaveAttribute("dateTime", "2026-03-16 13:56");
});

test("the sent time reads as a Korean date and anything malformed is dropped", () => {
  expect(sentAtLabel("2026-03-16 13:56")).toBe("3월 16일 13:56");
  expect(sentAtLabel("2026-12-05T09:07")).toBe("12월 5일 09:07");
  for (const value of [null, undefined, "", "null", "03-16 13:56"]) expect(sentAtLabel(value)).toBeNull();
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
  expect(face).not.toHaveClass("is-solo");
  const plain = renderFace(cards[1]);
  expect(within(plain).queryByRole("list", { name: "입버릇 TOP 5" })).toBeNull();
  expect(within(plain).queryByRole("list", { name: "보조 기록" })).toBeNull();
});

test("the catchphrase TOP 5 shows each phrase's first use and how the counts were made (#260)", () => {
  const facts = [
    { phrase: "ㄱㄱ", count: 24, first_at: "03-16 13:56", first_text: "4월첫재쭈 ㄱㄱㅍ" },
    { phrase: "ㄱ?", count: 22, first_at: "02-10 12:02", first_text: null },
  ];
  const habit = { ...cards[2], ranking: ["'ㄱㄱ' 24번", "'ㄱ?' 22번", "'ㅇㅋ' 21번"], phrase_facts: facts } as RecapCard;
  const face = renderFace(habit);
  const rows = within(within(face).getByRole("list", { name: "입버릇 TOP 5" })).getAllByRole("listitem");
  expect(rows[0]).toHaveTextContent("첫 3월 16일 13:56 '4월첫재쭈 ㄱㄱㅍ'");
  expect(rows[1]).toHaveTextContent("첫 2월 10일 12:02");
  expect(rows[1]).not.toHaveTextContent("'null'");
  expect(rows[2]).not.toHaveTextContent("첫 ");
  expect(face).toHaveTextContent("횟수는 내 말풍선에 나온 자리를 모두 센 값");
});

test("the merged intro NUMBERS card (2026-12-15) shows the catchphrase TOP 5 with first use and the peak line", () => {
  const facts = [{ phrase: "ㄱㄱ", count: 24, first_at: "03-16 13:56", first_text: "4월첫재쭈 ㄱㄱㅍ" }];
  const intro = { ...cards[0], ranking: ["'ㄱㄱ' 24번", "'ㅇㅋ' 17번"], peak_line: "새벽 2시 · 남들 잘 때 제일 말 많았음", phrase_facts: facts } as RecapCard;
  const face = renderFace(intro);
  const rows = within(within(face).getByRole("list", { name: "입버릇 TOP 5" })).getAllByRole("listitem");
  expect(rows).toHaveLength(2);
  expect(rows[0]).toHaveTextContent("첫 3월 16일 13:56 '4월첫재쭈 ㄱㄱㅍ'");
  expect(face).toHaveTextContent("새벽 2시 · 남들 잘 때 제일 말 많았음");
  expect(face).toHaveTextContent("횟수는 내 말풍선에 나온 자리를 모두 센 값");
  expect(face).toHaveClass("is-numbers", "is-dense");
});

test("an older NUMBERS card without ranking or peak line keeps its old layout, and older STAT cards still render", () => {
  const face = renderFace(cards[0]);
  expect(within(face).queryByRole("list", { name: "입버릇 TOP 5" })).toBeNull();
  expect(face.querySelector(".flow-recap-secondary")).toBeNull();
  expect(renderFace(cards[1])).toHaveClass("is-stat");
});

test("a stat card with one number and nothing under it gets the big solo layout", () => {
  expect(renderFace(cards[2])).toHaveClass("is-solo");
  expect(renderFace(cards[1])).not.toHaveClass("is-solo");
  const extra = { ...cards[2], index: 9, stat: "EMOJI", metric_key: "emoji_count", big_value: "248개", details: ["최다 ㅋㅋ"] } as RecapCard;
  const face = renderFace(extra);
  expect(face).toHaveClass("is-stat", "is-solo", "is-stat-emoji");
  expect(face).toHaveTextContent("248개");
});

test("null lines leave no empty slots and a missing chart pulls the lines up", () => {
  const numbers = renderFace({ ...cards[0], comparison: null, streak_line: null, longest_streak_days: null } as RecapCard);
  expect(numbers.querySelector(".flow-recap-boxcap.is-accent")).toBeNull();
  expect(numbers.querySelector(".flow-recap-streak")).toBeNull();
  const stat = renderFace({ ...cards[1], chart: null, comparison: null, secondary_line: null } as RecapCard);
  expect(stat.querySelector(".flow-recap-bars")).toBeNull();
  expect(stat.querySelector(".flow-recap-secondary")).toBeNull();
  const persona = renderFace({ ...cards[5], persona_line: null, traits: [], hero_quote: null, hero_chip_text: null, type_percent: null } as RecapCard);
  expect(persona.querySelector(".flow-recap-traits")).toBeNull();
  expect(persona.querySelector(".flow-recap-persona-line")).toBeNull();
  expect(persona.querySelector(".flow-recap-bubble")).toBeNull();
  const conclusion = renderFace({ ...cards[7], highlights: [], hero_quote: null, hero_chip_text: null, santa_memo: null } as RecapCard);
  expect(conclusion).not.toHaveTextContent(/null|undefined/);
  for (const face of [numbers, stat, persona, conclusion]) {
    expect(face.querySelectorAll(".flow-recap-copy > :empty")).toHaveLength(0);
    expect(face).not.toHaveTextContent(/null|undefined/);
  }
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

test("the verdict card shows the score against the 65 cut, the deed tally, the rank with its population, the delivery and Santa's quote", () => {
  const face = renderFace(cards[6]);
  expect(within(face).getByRole("heading", { level: 3 })).toHaveTextContent(/^착한 아이$/);
  expect(face.querySelector(".flow-recap-stamp")).toHaveTextContent("겨우 실었다");
  // Score and cut on one gauge: the marker sits at the score, the dashed line at the cut.
  expect(within(face).getByRole("img", { name: "점수 72.40점, 선물 컷 65점과 차이 +7.40점" })).toBeInTheDocument();
  expect(face.querySelector(".flow-recap-gauge")).toHaveClass("is-above");
  expect(face.querySelector(".flow-recap-gauge-score")).toHaveTextContent("72.40점컷 +7.40");
  expect(face.querySelector<HTMLElement>(".flow-recap-gauge-me")!.style.left).toBe("72.4%");
  expect(face.querySelector<HTMLElement>(".flow-recap-gauge-cut")!.style.left).toBe("65%");
  expect(screen.getByText("선물 컷 65")).toBeInTheDocument();
  // The deck holds one good and one naughty deed card; the tally names each side's award.
  const tally = within(face).getByRole("region", { name: "착한 짓 1장, 나쁜 짓 1장" });
  expect(tally).toHaveTextContent("약속발사상");
  expect(tally).toHaveTextContent("물음표장인상");
  expect(face).toHaveTextContent("참가자 126,000명 중 48,213등 · 상위 38%");
  expect(face.querySelector(".flow-recap-delivery")).toHaveTextContent("선물 도착 예정 12월 25일 새벽재미로 보는 배송 시뮬레이션이에요");
  expect(face.querySelector(".flow-recap-verdict-quote")).toHaveTextContent("물음표 들고 겨우 통과한 한 해산타");
  // The band list and the score chips were noise next to the gauge (owner report 2026-12-15).
  expect(screen.queryByRole("list", { name: "산타컷 구간표" })).toBeNull();
  expect(face.querySelector(".flow-recap-chips")).toBeNull();
  expect(face.querySelector(".flow-recap-art")).toBeNull();
});

test("the verdict card for a coal deck says no gift, marks the score below the cut and skips an empty tally", () => {
  const verdict = { ...cards[6], verdict: "나쁜 아이", passed: false, score: 48.1, score_text: "48.10", cut_distance: "-16.90", cut_distance_value: -16.9, grade: "대기만성형", delivery_label: null, delivery_eta: null, delivery_note: null, gift_eligible: false } as RecapCard;
  const face = renderFace(verdict, [verdict], { skin: "COAL" });
  expect(face).toHaveClass("is-verdict", "is-coal");
  expect(face.querySelector(".flow-recap-gauge")).toHaveClass("is-below");
  expect(within(face).getByRole("img", { name: "점수 48.10점, 선물 컷 65점과 차이 -16.90점" })).toBeInTheDocument();
  expect(face.querySelector(".flow-recap-delivery")).toHaveTextContent("올해 선물은 없어요");
  expect(face).not.toHaveTextContent("선물 도착 예정");
  expect(face.querySelector(".flow-recap-tally")).toBeNull();
});

test("the below-cut deck keeps the server words and never draws the delivery chip", () => {
  const coalBands = bands.map(band => ({ ...band, current: band.code === "COAL" }));
  const verdict = { ...cards[6], verdict: "내년 유망주", passed: false, grade: "대기만성형", grade_code: "COAL", stamp: "크게 될 상", delivery_eta: null, delivery_label: null, delivery_note: "선물은 내년 크리스마스로 예약됨", band_position: 5, bands: coalBands } as RecapCard;
  const face = renderFace(verdict, [verdict], { skin: "COAL" });
  expect(face).toHaveClass("is-coal");
  expect(within(face).getByRole("heading", { level: 3 })).toHaveTextContent(/^나쁜 아이$/);
  expect(face.querySelector(".flow-recap-grade")).toHaveTextContent("대기만성형 · 내년 유망주");
  expect(face).toHaveTextContent("선물은 내년 크리스마스로 예약됨");
  expect(face).not.toHaveTextContent(/선물 도착 예정|시뮬레이션|석탄|COAL/);
});

test("the verdict and summary cards say 착한 아이 or 나쁜 아이 and the arrival, falling back from the card to the verdict card to the response (2026-12-15)", () => {
  const verdict = renderFace(cards[6]);
  expect(within(verdict).getByRole("heading", { level: 3 })).toHaveTextContent(/^착한 아이$/);
  expect(verdict.querySelector(".flow-recap-kid")).toHaveClass("is-gift");
  // The verdict word from the server is the same word here, so the grade line does not repeat it.
  expect(verdict.querySelector(".flow-recap-grade")).toHaveTextContent(/^굴뚝에 걸쳐서 통과$/);
  // Summary card without its own fields borrows the arrival from the verdict card.
  const summary = renderFace(cards[7]);
  expect(within(summary).getByRole("heading", { level: 3 })).toHaveTextContent(/^착한 아이$/);
  expect(summary.querySelector(".flow-recap-delivery")).toHaveTextContent(/^선물 도착 예정 12월 25일 새벽$/);
  expect(summary.querySelector(".flow-concl-grade")).toHaveTextContent("굴뚝에 걸쳐서 통과");
  // Its own delivery_label wins, and its own gift_eligible wins over the verdict card and the skin.
  const own = renderFace({ ...cards[7], delivery_label: "12월 24일 밤 11:58" } as RecapCard);
  expect(own.querySelector(".flow-recap-delivery")).toHaveTextContent("선물 도착 예정 12월 24일 밤 11:58");
  const naughty = renderFace({ ...cards[7], gift_eligible: false } as RecapCard);
  expect(within(naughty).getByRole("heading", { level: 3 })).toHaveTextContent(/^나쁜 아이$/);
  expect(naughty).not.toHaveTextContent("선물 도착 예정");
  // The verdict card's gift_eligible decides for the summary card, then the response, then the skin.
  const deck = cards.map(card => card.kind === "VERDICT" ? { ...card, gift_eligible: false } as RecapCard : card);
  expect(within(renderFace(deck[7], deck)).getByRole("heading", { level: 3 })).toHaveTextContent(/^나쁜 아이$/);
  expect(within(renderFace(cards[7], cards, { giftEligible: false })).getByRole("heading", { level: 3 })).toHaveTextContent(/^나쁜 아이$/);
  expect(within(renderFace(cards[7], cards, { skin: "COAL" })).getByRole("heading", { level: 3 })).toHaveTextContent(/^나쁜 아이$/);
  expect(within(renderFace(cards[6], cards, { skin: "COAL", giftEligible: true })).getByRole("heading", { level: 3 })).toHaveTextContent(/^착한 아이$/);
  // An eta without a label still prints a date and time of day.
  const etaOnly = renderFace({ ...cards[6], delivery_label: null, delivery_eta: "2026-12-24T17:24:00Z" } as RecapCard);
  expect(etaOnly.querySelector(".flow-recap-delivery b")).toHaveTextContent(/^선물 도착 예정 12월 25일 새벽$/);
});

const rows = (face: HTMLElement, name: string) => Array.from(within(face).getByRole("region", { name }).querySelectorAll("li")).map(row => row.textContent);
const slot = (label: string, chip: string | null, quote: string | null = null) => ({ label, chip_text: chip, quote });

test("the summary poster leads with the stamp, the score against the gift cut and the grade, then character, rank and arrival", () => {
  const face = renderFace(cards[7]);
  const head = face.querySelector<HTMLElement>(".flow-concl-head")!;
  expect(head).toHaveClass("is-gift");
  expect(within(head).getByRole("heading", { level: 3 })).toHaveTextContent(/^착한 아이$/);
  expect(head.querySelector(".flow-concl-score")).toHaveTextContent(/^72\.40점$/);
  expect(head.querySelector(".flow-concl-grade")).toHaveTextContent(/^굴뚝에 걸쳐서 통과컷 65 · \+7\.40$/);
  const facts = Array.from(face.querySelectorAll(".flow-concl-facts > div")).map(row => row.textContent);
  expect(facts).toEqual(["캐릭터약속 발사대", "순위참가자 126,000명 중 48,213등 · 상위 38%", "선물선물 도착 예정 12월 25일 새벽"]);
  expect(face.querySelector(".flow-recap-card-bottom")).toHaveTextContent(/^santacut\.me · 2026$/);
  // The old summary pieces are gone: no four numbers, hashtags or hero bubble.
  expect(face.querySelector(".flow-recap-highlights, .flow-recap-hashtags, .flow-recap-bubble")).toBeNull();
  const coal = renderFace({ ...cards[7], gift_eligible: false } as RecapCard);
  expect(coal.querySelector(".flow-concl-head")).toHaveClass("is-coal");
  expect(coal.querySelector(".flow-concl-facts .is-coal")).toHaveTextContent(/^석탄올해는 석탄 한 덩이, 내년에 다시 도전$/);
});

test("the summary poster lists 착한 짓 and 나쁜 짓 TOP 3 from the server lists, numbered, chip before quote, at most three", () => {
  const face = renderFace({ ...cards[7],
    top_nice: [slot("약속발사상", "'ㄱ?' 19번", "○○이는 언제 가능?"), slot("새벽위로상", null, "괜찮아"), slot("생일챙김상", "12번"), slot("넷째상", "4번")],
    top_naughty: [slot("물음표장인상", "34%"), slot("", null, null), slot("", "읽씹 9번")] } as RecapCard);
  expect(rows(face, "착한 짓 TOP 3")).toEqual(["1약속발사상'ㄱ?' 19번○○이는 언제 가능?", "2새벽위로상괜찮아", "3생일챙김상12번"]);
  // The quote next to a chip is its own line (shown on wider cards); a quote alone takes the chip's place.
  expect(within(face).getByRole("region", { name: "착한 짓 TOP 3" }).querySelector(".is-quote")).toHaveTextContent(/^○○이는 언제 가능\?$/);
  // A row with neither label nor line is dropped and the rest renumber.
  expect(rows(face, "나쁜 짓 TOP 3")).toEqual(["1물음표장인상34%", "2읽씹 9번"]);
  expect(within(face).getByRole("region", { name: "나쁜 짓 TOP 3" }).querySelector("h4")).toHaveTextContent("나쁜 짓 TOP 2");
  // Ribbon on the good side and coal on the naughty side, so the sides never rest on color alone.
  expect(face.querySelector(".flow-concl-col.is-nice .flow-side-mark")).not.toBeNull();
  expect(face.querySelector(".flow-concl-col.is-naughty .flow-side-mark")).not.toBeNull();
  expect(face).not.toHaveTextContent(/null|undefined/);
});

test("without TOP 3 lists the poster falls back to the one summary slot, and an empty side says Santa found none", () => {
  const legacy = renderFace(cards[7]);
  expect(rows(legacy, "착한 짓 TOP 3")).toEqual(["1약속발사상'ㄱ?' 19번○○이는 언제 가능?"]);
  expect(rows(legacy, "나쁜 짓 TOP 3")).toEqual(["1물음표장인상물음표 살포율 34%"]);
  const noNaughty = renderFace({ ...cards[7], worst_naughty: null } as RecapCard);
  expect(within(noNaughty).getByRole("region", { name: "나쁜 짓 TOP 3" })).toHaveTextContent(/^나쁜 짓 TOP 1산타가 못 찾았어요$/);
  expect(within(noNaughty).getByRole("region", { name: "착한 짓 TOP 3" })).not.toHaveTextContent("산타가 못 찾았어요");
  const emptyLists = renderFace({ ...cards[7], top_nice: [], top_naughty: [slot("", null)] } as RecapCard);
  expect(emptyLists.querySelectorAll(".flow-concl-empty")).toHaveLength(2);
  const blank = renderFace({ ...cards[7], best_nice: { label: "", quote: null, chip_text: null } } as RecapCard);
  expect(within(blank).getByRole("region", { name: "착한 짓 TOP 3" })).toHaveTextContent("산타가 못 찾았어요");
  for (const face of [noNaughty, emptyLists, blank]) expect(face).not.toHaveTextContent(/null|undefined/);
});

test("the cover shows the year, the message count, sampling when it applies, and the road to the verdict", () => {
  const scope: AnalysisScope = { file_message_count: 10_909, file_first_date: "2019-04-01", file_last_date: "2026-12-07", period_start: "2026-01-01", period_end: "2026-12-07",
    analyzed_message_count: 8_812, analyzed_self_count: 412, sampled: false, sampled_message_count: 8_812, sampled_self_count: 412 };
  const { container, rerender } = render(<article className="flow-recap-card is-cover"><CoverFace scope={scope} /></article>);
  expect(container).toHaveTextContent("산타가 2026년 대화를 읽었어요");
  expect(container.querySelector(".flow-recap-big")).toHaveTextContent("8,812개");
  expect(within(screen.getByRole("list", { name: "이어지는 카드" })).getAllByRole("listitem").map(item => item.textContent)).toEqual(["착한 짓", "나쁜 짓", "산타 판정"]);
  expect(container).toHaveTextContent("착한 짓부터 볼게요");
  expect(container).not.toHaveTextContent("채점했어요");
  rerender(<article className="flow-recap-card is-cover"><CoverFace scope={{ ...scope, sampled: true, sampled_message_count: 6_000 }} /></article>);
  expect(container).toHaveTextContent("이 가운데 6,000개로 채점했어요");
});

test("rank text always comes from the server label, borrowed from the deck or held by a skeleton", () => {
  const small = cards.map(item => ({ ...item, top_percent: null, rank_label: "참가자 4명 중 2등" }) as RecapCard);
  for (const item of small) {
    const face = renderFace(item, small);
    // The summary poster prints the rank in its ledger instead of the top strip.
    expect(face.querySelector(item.kind === "CONCLUSION" ? ".flow-concl-facts" : ".flow-recap-card-top")).toHaveTextContent("참가자 4명 중 2등");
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
  expect(renderFace(mixed[6], mixed)).toHaveTextContent("참가자 4명 중 2등");
  expect(screen.queryByText(/전국 2등/)).not.toBeInTheDocument();
});

test("a deck saved before v2 still draws its cutline card", () => {
  const legacy: RecapCard = { ...top, index: 1, kind: "CUTLINE", total: 126000, grade: "굴뚝에 걸쳐서 통과", grade_code: "SCRAPED_THROUGH", band_detail: "바지 걸렸는데 통과", band_position: 2, bands };
  renderFace(legacy);
  const current = screen.getByRole("list", { name: "산타컷 구간표" }).querySelectorAll("[aria-current=true]");
  expect(current).toHaveLength(1);
  expect(current[0]).toHaveTextContent("나 72.40점");
});

test("the persona rarity line replaces the bare type share when the server sends it, and blank stat lines leave no slot", () => {
  const rare = renderFace({ ...cards[5], rarity_line: "참가자 1,204명 중 12%가 같은 유형" } as RecapCard);
  expect(rare.querySelector(".flow-recap-rarity")).toHaveTextContent("참가자 1,204명 중 12%가 같은 유형");
  expect(rare).not.toHaveTextContent("이 유형 12%");
  const plain = renderFace({ ...cards[5], rarity_line: null } as RecapCard);
  expect(plain.querySelector(".flow-recap-rarity")).toBeNull();
  expect(plain).toHaveTextContent("이 유형 12%");
  const stat = renderFace({ ...cards[2], caption: "", santa_aside: "" } as RecapCard);
  expect(stat.querySelector(".flow-recap-caption")).toBeNull();
  expect(stat.querySelector(".flow-recap-aside")).toBeNull();
  expect(stat.querySelectorAll(".flow-recap-copy > :empty")).toHaveLength(0);
});
