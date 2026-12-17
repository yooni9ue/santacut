"use client";

import { useRef, useState } from "react";
import { StuckSanta } from "@/components/stuck-santa";
import { evidenceSide, isJudgmentCard, type JudgmentCard, type RecapCard, type RecapSide } from "@/lib/results";
import type { SharedCard } from "@/lib/shared-result";
import { deckDelivery, deckRankLabel, giftLine, isEvidence, RecapFace, recapCardClass, recapListName, SideMark } from "./recap-cards";
import { JudgmentFace, judgmentCardClass, judgmentCardName, type JudgmentShareOptions } from "./judgment-cards";
import { DeliveryNotice } from "./result-disclosure";

/** Gift cut in points (backend GiftVerdict.CUT_POINTS); shared snapshots do not store it. */
const GIFT_CUT = 65;
const RECAP_KINDS = new Set(["NUMBERS", "STAT", "VERDICT", "CUTLINE", "REASON", "CUT", "KEEP", "PERSONA", "CONCLUSION"]);
const NO_SHARE_OPTIONS: JudgmentShareOptions = { maskNames: false, hideQuotes: false };
const LONG_PRESS_MS = 400;
const SWIPE_PX = 50;
const SWIPE_CLICK_MS = 400;
const clock = () => Date.now();

const str = (value: unknown) => typeof value === "string" ? value : null;
const num = (value: unknown) => typeof value === "number" && Number.isFinite(value) ? value : null;
const firstDetail = (card: SharedCard) => Array.isArray(card.details) ? str(card.details[0]) : null;
const lastDetail = (card: SharedCard) => Array.isArray(card.details) ? str(card.details[card.details.length - 1]) : null;

/**
 * A judgment-deck card from the share snapshot in the shape the result page's JudgmentFace reads. The snapshot keeps the
 * card's title / verdict / line and, from card revision 21, the structured values; links saved earlier only have the text
 * lines, and the face hides whatever is missing.
 */
function judgmentOf(card: SharedCard): JudgmentCard {
  const gift = typeof card.gift_eligible === "boolean" ? card.gift_eligible : typeof card.passed === "boolean" ? card.passed : undefined;
  const base = { ...card, gift_eligible: gift } as Record<string, unknown>;
  switch (card.kind) {
    case "JUDGMENT": return { ...base, verdict_word: card.verdict, cut: GIFT_CUT, cut_distance_text: card.cut_distance, type_title: card.title, type_line: card.line, rank_label: firstDetail(card) ?? card.rank_label } as JudgmentCard;
    case "NICE_TOP":
    case "NAUGHTY_TOP": return { ...base, speaker: str(card.quote) ? "본인" : null } as JudgmentCard;
    case "SCORE_BREAKDOWN": return { ...base, cut: GIFT_CUT, total: num(Number(card.title)), formula: str(card.formula) ?? lastDetail(card) } as JudgmentCard;
    case "ROOM_TITLES": return { ...base, headline: card.title } as JudgmentCard;
    case "SCENE_OF_YEAR": return { ...base, date: card.title } as JudgmentCard;
    case "ACTIVITY": return { ...base, big_label: firstDetail(card) } as JudgmentCard;
    case "RELATION": return { ...base, partner: card.title } as JudgmentCard;
    case "GIFT_SENTENCE": return { ...base, gift_name: card.title, sentence_line: card.line } as JudgmentCard;
    case "SHARE_SUMMARY": return { ...base, verdict_word: card.verdict, type_title: card.title } as JudgmentCard;
    case "GROUP_TABLE": return { ...base, basis: str(card.basis) ?? lastDetail(card) } as JudgmentCard;
    default: return base as JudgmentCard;
  }
}

/** An older-deck card from the share snapshot in the shape RecapFace reads; the verdict gauge needs the cut and a numeric score. */
function recapOf(card: SharedCard): RecapCard {
  if (card.kind === "VERDICT") return { ...card, cut: GIFT_CUT, score: Number(card.score_text) } as unknown as RecapCard;
  if (card.kind === "CUTLINE" && Array.isArray(card.bands)) return { ...card, bands: card.bands.map(band => ({ ...band, code: band?.label })) } as unknown as RecapCard;
  return card as unknown as RecapCard;
}

/** The share snapshot as the result page's two deck kinds: the v3 judgment deck when any judgment card is there, else the older deck. */
export function sharedDeckOf(cards: SharedCard[]): { cards: RecapCard[]; judgment: JudgmentCard[] } {
  const judgment = cards.filter(card => isJudgmentCard(card as unknown as RecapCard)).map(judgmentOf);
  if (judgment.length > 0) return { cards: [], judgment };
  return { cards: cards.filter(card => RECAP_KINDS.has(card.kind)).map(recapOf), judgment: [] };
}

type Slide = { type: "card"; card: RecapCard } | { type: "judgment"; card: JudgmentCard };

/** Card name as the result page prints it; the second 착한 짓·나쁜 짓 card of a side reads "2위", so the name needs the whole deck. */
const slideName = (slide: Slide | undefined, deck: JudgmentCard[]) => slide?.type === "card" ? recapListName(slide.card) : slide?.type === "judgment" ? judgmentCardName(slide.card, deck) : "";
const slideSide = (slide: Slide | undefined): RecapSide | null => slide?.type === "card" && isEvidence(slide.card) ? evidenceSide(slide.card)
  : slide?.type === "judgment" && slide.card.kind === "NICE_TOP" ? "NICE" : slide?.type === "judgment" && slide.card.kind === "NAUGHTY_TOP" ? "NAUGHTY" : null;
/**
 * Read-only copy of the result page's card story (ResultExtras) for a shared link: the gift verdict panel above the deck, the
 * same card faces, classes, progress bar, taps, swipes, arrow keys and contents list. Like the result page there is no
 * auto-advance and no tone switch. Everything that belongs to the owner is left out: save and share buttons, share toggles,
 * link management and the writing slot (a shared deck is always complete).
 */
export function SharedDeck({ skin, cards, judgment, scoreText, etaLabel, rankLabel = "순위 계산 중" }: { skin: string; cards: RecapCard[]; judgment: JudgmentCard[]; scoreText: string; etaLabel: string; rankLabel?: string }) {
  const slides: Slide[] = judgment.length > 0 ? judgment.map(card => ({ type: "judgment", card }) as const) : cards.map(card => ({ type: "card", card }) as const);
  const slideCount = slides.length;
  const [activeIndex, setActiveIndex] = useState(0);
  const [showContents, setShowContents] = useState(false);
  // Cards change instantly with no reveal or slide motion (owner rule 2026-12-17 "리캡 넘길 때 애니메이션 없음").
  const touchStart = useRef<{ x: number; y: number } | undefined>(undefined);
  const swipedAt = useRef(0);
  const press = useRef<{ at: number; long: boolean }>({ at: 0, long: false });

  const activeSlide = slides[activeIndex];
  const activeKey = activeIndex;
  const atEnd = activeIndex >= slideCount - 1;
  const nameOf = (slide: Slide | undefined) => slideName(slide, judgment);

  function go(index: number) {
    if (index < 0 || index > slideCount - 1 || index === activeIndex) return;
    setActiveIndex(index);
  }

  function moveSwipe(event: React.TouchEvent<HTMLElement>) {
    const start = touchStart.current;
    if (!start || event.touches.length !== 1) return;
    const dx = event.touches[0].clientX - start.x;
    const dy = event.touches[0].clientY - start.y;
    if (Math.abs(dy) > Math.abs(dx) && Math.abs(dy) > 8) touchStart.current = undefined;
  }

  function finishSwipe(event: React.TouchEvent<HTMLElement>) {
    const start = touchStart.current;
    touchStart.current = undefined;
    if (!start) return;
    const dx = event.changedTouches[0].clientX - start.x;
    const dy = event.changedTouches[0].clientY - start.y;
    if (Math.abs(dx) <= SWIPE_PX || Math.abs(dx) <= Math.abs(dy)) return;
    swipedAt.current = clock();
    go(activeIndex + (dx < 0 ? 1 : -1));
  }

  function tap(back: boolean) {
    go(activeIndex + (back ? -1 : 1));
  }

  function tapCard(event: React.MouseEvent<HTMLElement>) {
    if (press.current.long) { press.current.long = false; return; }
    if (clock() - swipedAt.current < SWIPE_CLICK_MS) return;
    const box = event.currentTarget.getBoundingClientRect();
    tap(box.width > 0 && event.clientX - box.left < box.width / 3);
  }

  function keyCard(event: React.KeyboardEvent<HTMLElement>) {
    if (event.key === "ArrowRight" || event.key === "ArrowLeft") { event.preventDefault(); go(activeIndex + (event.key === "ArrowLeft" ? -1 : 1)); }
    else if (event.key === "Enter" || event.key === " ") { event.preventDefault(); tap(false); }
  }

  const deckRank = deckRankLabel(cards);
  const renderSlide = (slide: Slide | undefined) => {
    if (!slide) return null;
    if (slide.type === "judgment") return <JudgmentFace card={slide.card} tone="spicy" options={NO_SHARE_OPTIONS} deck={judgment} />;
    return <RecapFace card={slide.card} deckRank={deckRank} skin={skin} pending={false} live={false} gift={giftLine(slide.card, { cards, skin })} />;
  };
  const slideClass = (slide: Slide | undefined) => !slide ? "" : slide.type === "card" ? recapCardClass(slide.card, skin) : judgmentCardClass(slide.card);
  const position = (index: number) => `${slideCount}장 가운데 ${index + 1}장`;

  if (slideCount === 0) return null;
  return <section className="flow-recap" aria-label="팩폭 산타 카드">
    <SharedGiftVerdict skin={skin} cards={cards} judgment={judgment} scoreText={scoreText} etaLabel={etaLabel} rankLabel={rankLabel} />
    <div className="flow-recap-top"><strong><span>지금 카드</span> {String(activeIndex + 1).padStart(2, "0")} <i>/</i> {String(slideCount).padStart(2, "0")}</strong>
      <div className="flow-recap-top-actions">
        <button type="button" aria-expanded={showContents} onClick={() => setShowContents(value => !value)}>목차 <span aria-hidden="true">⌄</span></button>
      </div>
    </div>
    <p className="flow-sr-only" aria-live="polite" aria-atomic="true">{`${position(activeIndex)}, ${nameOf(activeSlide)}`}</p>
    <div className="flow-recap-progress" role="progressbar" aria-label="카드 진행" aria-valuemin={1} aria-valuemax={slideCount} aria-valuenow={activeIndex + 1} aria-valuetext={`${position(activeIndex)} · ${nameOf(activeSlide)}`}>
      {slides.map((slide, index) => {
        const side = slideSide(slide);
        return <span key={index} className={`${index < activeIndex ? "is-done" : ""}${index === activeIndex ? " is-active" : ""}${side ? ` is-${side.toLowerCase()}` : ""}`}>
          {index === activeIndex && <i className="is-full" />}
        </span>;
      })}
    </div>
    {showContents && <div className="flow-recap-contents" aria-label="카드 목차">{slides.map((slide, index) => {
      const side = slideSide(slide);
      return <button key={index} type="button" className={side ? `is-${side.toLowerCase()}` : undefined} aria-current={index === activeIndex ? "step" : undefined} onClick={() => { go(index); setShowContents(false); }}>
        <span>{String(index + 1).padStart(2, "0")}</span>{side && <SideMark side={side} />}{nameOf(slide)}
      </button>;
    })}</div>}
    <div className="flow-recap-stage" role="group" tabIndex={0} aria-label="카드를 눌러 넘겨요. 왼쪽 3분의 1은 이전, 나머지는 다음이에요."
      onTouchStart={event => { touchStart.current = event.touches.length === 1 ? { x: event.touches[0].clientX, y: event.touches[0].clientY } : undefined; }}
      onTouchMove={moveSwipe} onTouchEnd={finishSwipe} onTouchCancel={() => { touchStart.current = undefined; }}
      onPointerDown={() => { press.current = { at: clock(), long: false }; }}
      onPointerUp={() => { press.current.long = clock() - press.current.at >= LONG_PRESS_MS; }}
      onClick={tapCard} onKeyDown={keyCard}>
      <div className="flow-recap-track"><div className="flow-recap-slide">
        {activeSlide && <article key={activeKey} className={slideClass(activeSlide)} aria-roledescription="카드" aria-label={`${position(activeIndex)}, ${nameOf(activeSlide)}`}>
          {renderSlide(activeSlide)}
        </article>}
      </div></div>
    </div>
    <div className="flow-recap-nav"><button type="button" disabled={activeIndex === 0} onClick={() => go(activeIndex - 1)}>← 이전</button><span>{nameOf(activeSlide)}</span><button type="button" disabled={atEnd} onClick={() => go(activeIndex + 1)}>다음 →</button></div>
    {atEnd && slideCount > 1 && <button type="button" className="flow-recap-replay" onClick={() => go(0)}>처음부터 다시 보기 <span aria-hidden="true">↺</span></button>}
    <details className="flow-recap-context"><summary>공유 당시 기준 확인 <span aria-hidden="true">＋</span></summary><div>
      <DeliveryNotice />
      <p className="flow-recap-snapshot">이 카드는 링크를 만든 순간의 결과로 고정돼요. 지금 순위와 도착 예정일은 다를 수 있어요.</p>
    </div></details>
  </section>;
}

/**
 * The result page's gift verdict panel (ResultExtras GiftVerdict) for a shared link. The snapshot has no delivery order and others
 * only see the arrival date, so a gift result has no order row (a coal one reads 해당 없음 as on the result page) and the arrival is the date. No share shortcut.
 */
function SharedGiftVerdict({ skin, cards, judgment, scoreText, etaLabel, rankLabel }: { skin: string; cards: RecapCard[]; judgment: JudgmentCard[]; scoreText: string; etaLabel: string; rankLabel: string }) {
  const verdict = judgment.find(card => card.kind === "JUDGMENT");
  const giftEligible = (verdict?.kind === "JUDGMENT" ? verdict.gift_eligible : null) ?? skin === "GIFT";
  const sentence = judgment.find(card => card.kind === "GIFT_SENTENCE");
  const legacy = deckDelivery(cards);
  const arrival = etaLabel || (sentence?.kind === "GIFT_SENTENCE" ? sentence.delivery_label : null) || (legacy?.kind === "scheduled" ? legacy.date : null);
  return <section className={`flow-gift-verdict ${giftEligible ? "is-gift" : "is-coal"}`} aria-label="산타 판정">
    <div className="flow-gift-verdict-top"><p className="flow-gift-verdict-eyebrow">2026 산타컷 판정</p><span className="flow-gift-verdict-score">{scoreText}<small>점</small></span></div>
    <div className="flow-gift-verdict-hero"><h2>{giftEligible ? "착한 아이" : "나쁜 아이"}</h2><div className="flow-gift-verdict-mascot" aria-hidden="true"><StuckSanta freed={giftEligible} /></div></div>
    <div className="flow-gift-verdict-details">
      <div><span>선물 판정</span><strong>{giftEligible ? "선물 받을 수 있어요" : "올해 선물은 없어요"}</strong></div>
      <div><span>전체 등수</span><strong>{rankLabel}</strong></div>
      {giftEligible ? <div className="flow-gift-verdict-delivery"><span>선물 도착 예정</span><strong>{arrival}</strong></div> : <div><span>선물 순서</span><strong>해당 없음</strong></div>}
    </div>
    <p className="flow-gift-verdict-foot">{giftEligible ? "산타의 배송 명단에 올랐어요." : "다음 크리스마스에는 다시 도전해 봐요."}</p>
  </section>;
}
