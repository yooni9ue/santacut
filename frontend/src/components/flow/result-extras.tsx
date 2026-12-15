"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { flushSync } from "react-dom";
import { useEffect, useLayoutEffect, useRef, useState, useSyncExternalStore } from "react";
import { StuckSanta } from "@/components/stuck-santa";
import { evidenceSide, getMyRecap, RECAP_STREAM_SAFETY_POLL_MS, recapRefetchInterval, resultError, timingLine, type AnalysisScope, type JudgmentCard, type RecapCard, type RecapResponse, type RecapSide, type RecapTone } from "@/lib/results";

import { COVER_NAME, CoverFace, deckDelivery, deckRankLabel, giftLine, isEvidence, RankText, RecapFace, recapCardClass, recapListName, SideMark, STAGED_KINDS, type GiftLine } from "./recap-cards";
import { isShareCard, JudgmentFace, judgmentCardClass, judgmentCardName, type JudgmentShareOptions } from "./judgment-cards";
import { ResultLinkShare } from "./result-link-share";
import { DeliveryNotice, ScopeNotice, ScoreDefinitions } from "./result-disclosure";

// Saved PNGs are drawn from a static 9:16 copy at this width, then scaled to 1080 x 1920.
const EXPORT_WIDTH = 340;
const FONT_ERROR_MESSAGE = "공유 이미지 글꼴을 불러오지 못했어요. 다시 시도해 주세요.";
const exportError = (failure: unknown) => failure instanceof Error && failure.message === FONT_ERROR_MESSAGE ? FONT_ERROR_MESSAGE : resultError(failure);
/** Name of the trailing slot that stands in for the cards the writer has not finished yet. */
const WRITING_NAME = "산타가 쓰는 중인 카드";
/** Auto-advance (recap deck design §6): 6s per card, 8s for text-heavy ones, plus the reveal on cards that play one. */
export const AUTO_ADVANCE_MS = 6_000;
export const AUTO_ADVANCE_LONG_MS = 8_000;
export const REVEAL_MS = 2_000;
/** Wall clock for the auto-advance timer, read only inside effects and event handlers. */
const clock = () => Date.now();
/** A press held at least this long pauses the deck and does not count as a tap. */
const LONG_PRESS_MS = 400;
/** Share of the stage that must be on screen before the deck plays its reveal or moves on by itself. */
const STAGE_VISIBLE_RATIO = .5;
/** Whether at least half of the stage is on screen right now; with no layout box (jsdom) the observer's last answer stands. */
function stageOnScreen(stage: HTMLElement | null, fallback: boolean) {
  const box = stage?.getBoundingClientRect();
  if (!box || box.height <= 0) return fallback;
  return (Math.min(box.bottom, window.innerHeight) - Math.max(box.top, 0)) / box.height >= STAGE_VISIBLE_RATIO;
}

/** One slide of the deck: the screen's cover, a server card (old deck or v3 judgment deck), or the writing slot while the card writer is still going. */
type Slide = { type: "cover"; scope: AnalysisScope } | { type: "card"; card: RecapCard } | { type: "judgment"; card: JudgmentCard } | { type: "writing" };

/** Viewer's roasting tone, kept per browser. Storage can throw (private mode, blocked cookies), so every access is guarded. */
const TONE_KEY = "santacut.recap.tone";
function readTone(): RecapTone {
  try { return window.localStorage.getItem(TONE_KEY) === "mild" ? "mild" : "spicy"; } catch { return "spicy"; }
}
function saveTone(tone: RecapTone) {
  try { window.localStorage.setItem(TONE_KEY, tone); } catch { /* the choice still holds for this visit */ }
}
const NO_SHARE_OPTIONS: JudgmentShareOptions = { maskNames: false, hideQuotes: false };
const LONG_JUDGMENT = new Set(["JUDGMENT", "SCORE_BREAKDOWN", "SCENE_OF_YEAR", "GIFT_SENTENCE", "GROUP_TABLE"]);

function slidesOf(recap: RecapResponse | undefined): Slide[] {
  if (!recap) return [];
  // v3 judgment deck: the conclusion comes first, so there is no cover.
  if (recap.judgment_cards?.length) return [
    ...recap.judgment_cards.map(card => ({ type: "judgment", card }) as const),
    ...(recap.recap_pending ? [{ type: "writing" } as const] : []),
  ];
  return [
    ...(recap.scope ? [{ type: "cover", scope: recap.scope } as const] : []),
    ...recap.cards.map(card => ({ type: "card", card }) as const),
    ...(recap.recap_pending ? [{ type: "writing" } as const] : []),
  ];
}
const slideName = (slide: Slide | undefined) => slide?.type === "card" ? recapListName(slide.card) : slide?.type === "judgment" ? judgmentCardName(slide.card) : slide?.type === "cover" ? COVER_NAME : WRITING_NAME;
const slideSide = (slide: Slide | undefined): RecapSide | null => slide?.type === "card" && isEvidence(slide.card) ? evidenceSide(slide.card)
  : slide?.type === "judgment" && slide.card.kind === "NICE_TOP" ? "NICE" : slide?.type === "judgment" && slide.card.kind === "NAUGHTY_TOP" ? "NAUGHTY" : null;
/** How long a slide stays before the deck moves on by itself. */
function slideDwell(slide: Slide | undefined) {
  if (slide?.type === "cover") return AUTO_ADVANCE_MS + REVEAL_MS;
  if (slide?.type === "judgment") return (LONG_JUDGMENT.has(slide.card.kind) ? AUTO_ADVANCE_LONG_MS : AUTO_ADVANCE_MS) + REVEAL_MS;
  if (slide?.type !== "card") return AUTO_ADVANCE_MS;
  const card = slide.card;
  const long = card.kind === "VERDICT" || card.kind === "CONCLUSION" || card.kind === "PERSONA" || recapCardClass(card, "").includes("is-dense") || (isEvidence(card) && !!card.line);
  return (long ? AUTO_ADVANCE_LONG_MS : AUTO_ADVANCE_MS) + (STAGED_KINDS.has(card.kind) ? REVEAL_MS : 0);
}

const motionQuery = "(prefers-reduced-motion: reduce)";
function subscribeMotion(onChange: () => void) {
  if (typeof window.matchMedia !== "function") return () => {};
  const query = window.matchMedia(motionQuery);
  query.addEventListener?.("change", onChange);
  return () => query.removeEventListener?.("change", onChange);
}
const reducedMotionNow = () => typeof window.matchMedia === "function" && window.matchMedia(motionQuery).matches;
function subscribeVisibility(onChange: () => void) {
  document.addEventListener("visibilitychange", onChange);
  return () => document.removeEventListener("visibilitychange", onChange);
}

/** What the hidden export copy draws: an old-deck card or a v3 judgment card with the viewer's tone and share options. */
type ExportPreview = { type: "card"; card: RecapCard; skin: string; width: number; deckRank: string | null; gift: GiftLine }
  | { type: "judgment"; card: JudgmentCard; width: number; tone: RecapTone; options: JudgmentShareOptions };

/**
 * Result page: the gift verdict stays visible above the recap story; the v3 judgment deck follows it.
 * one segmented progress bar, taps on the left third or the rest of the card, swipes, arrow keys, a contents list, and auto-advance
 * that pauses on the auto-advance toggle, a held press, a hidden tab, an open contents list or a stage less than half on screen, and never runs under reduced motion.
 * The long-form report is off (owner decision 2026-12-14), so recap.report is ignored even when an older result still carries one.
 * While the card writer is still going (recap_pending) a writing slot closes the deck and share tools wait until the deck is whole.
 */
export function ResultExtras({ recapAvailable, ranked = false, streaming = false }: { recapAvailable?: boolean; ranked?: boolean; streaming?: boolean }) {
  const recapQuery = useQuery({
    queryKey: ["me", "recap"],
    queryFn: ({ signal }) => getMyRecap(signal),
    enabled: Boolean(recapAvailable),
    staleTime: 0,
    placeholderData: keepPreviousData,
    // Keep asking while the latest result waits for its rank or card text; stop on errors or after the poll cap.
    // While the recap stream is live it pushes every update, so polling waits until it settles or drops.
    refetchInterval: query => { const interval = recapRefetchInterval(query.state); return streaming && interval !== false ? Math.max(interval, RECAP_STREAM_SAFETY_POLL_MS) : interval; },
  });
  const recap = recapAvailable ? recapQuery.data ?? undefined : undefined;
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);
  const exportLock = useRef(false);
  const exportRef = useRef<HTMLElement | null>(null);
  const [exportPreview, setExportPreview] = useState<ExportPreview>();
  const [tone, setTone] = useState<RecapTone>(readTone);
  const [shareOptions, setShareOptions] = useState<JudgmentShareOptions>({ maskNames: false, hideQuotes: false });
  const [exportProgress, setExportProgress] = useState("");
  const [activeIndex, setActiveIndex] = useState(0);
  const [showContents, setShowContents] = useState(false);
  const [assessmentId, setAssessmentId] = useState<string>();
  // Slides already left in this visit; coming back to one skips its reveal. A tap during a reveal skips it for this visit.
  const [seenSlides, setSeenSlides] = useState<ReadonlySet<string>>(() => new Set());
  const [skippedSlide, setSkippedSlide] = useState<string>();
  const [paused, setPaused] = useState(false);
  const [holding, setHolding] = useState(false);
  // The deck sits below the gift verdict card: it only auto-advances while at least half of the stage is on screen.
  const [inView, setInView] = useState(false);
  const inViewRef = useRef(false);
  // The one slide allowed to play its reveal, chosen when it first shows (owner report 2026-12-15 "보였다가 사라졌다").
  // A card painted in its final state is never put back to the hidden start of a reveal.
  const [revealKey, setRevealKey] = useState<string>();
  const decidedKey = useRef<string | undefined>(undefined);
  const reducedMotion = useSyncExternalStore(subscribeMotion, reducedMotionNow, () => true);
  const hidden = useSyncExternalStore(subscribeVisibility, () => document.hidden, () => false);
  const touchStart = useRef<{ x: number; y: number } | undefined>(undefined);
  const swipeTimer = useRef<ReturnType<typeof setTimeout> | undefined>(undefined);
  const press = useRef<{ at: number; long: boolean }>({ at: 0, long: false });
  const remaining = useRef<{ key: string; ms: number } | undefined>(undefined);
  const stageRef = useRef<HTMLDivElement | null>(null);
  const [swipe, setSwipe] = useState<{ x: number; neighbor: number | null; settling: boolean }>({ x: 0, neighbor: null, settling: false });

  useEffect(() => () => { if (swipeTimer.current) clearTimeout(swipeTimer.current); }, []);

  const hasDeck = Boolean(recap);
  useLayoutEffect(() => {
    const stage = stageRef.current;
    if (!stage || typeof IntersectionObserver === "undefined") return;
    const observer = new IntersectionObserver(entries => {
      const visible = entries.some(entry => entry.isIntersecting && entry.intersectionRatio >= STAGE_VISIBLE_RATIO);
      inViewRef.current = visible;
      setInView(visible);
    }, { threshold: [0, STAGE_VISIBLE_RATIO] });
    observer.observe(stage);
    return () => observer.disconnect();
  }, [hasDeck]);

  // Written cards behind an optional cover, plus one writing slot at the end while the card writer is still going.
  const slides = slidesOf(recap);
  const slideCount = slides.length;
  // A new assessment starts from the first slide; rank refreshes and newly written cards keep the current one.
  if (recap && recap.assessment_id !== assessmentId) {
    setAssessmentId(recap.assessment_id);
    setActiveIndex(0);
  } else if (recap && slideCount > 0 && activeIndex > slideCount - 1) {
    setActiveIndex(slideCount - 1);
  }

  const error = recapQuery.isError ? resultError(recapQuery.error) : "";
  const activeSlide = slides[activeIndex];
  const slideKey = (index: number) => `${recap?.assessment_id}-${index}`;
  const activeKey = slideKey(activeIndex);
  const stagedKind = activeSlide?.type === "cover" || activeSlide?.type === "judgment" || (activeSlide?.type === "card" && STAGED_KINDS.has(activeSlide.card.kind));
  const staged = !reducedMotion && revealKey === activeKey && skippedSlide !== activeKey;
  // Before the first paint of each slide: it plays its reveal only if it has one, was never shown, and the stage is on screen now.
  // Otherwise it shows its final state for good, so text that was on screen never fades out and waits for a tap.
  useLayoutEffect(() => {
    if (!hasDeck || decidedKey.current === activeKey) return;
    decidedKey.current = activeKey;
    setRevealKey(stagedKind && !seenSlides.has(activeKey) && stageOnScreen(stageRef.current, inViewRef.current) ? activeKey : undefined);
  }, [hasDeck, activeKey, stagedKind, seenSlides]);
  // Every card can be saved or shared once the whole deck is written.
  const canShare = Boolean(recap && !recap.recap_pending && (activeSlide?.type === "card" || activeSlide?.type === "judgment"));
  const deckCards: Array<{ type: "card"; card: RecapCard } | { type: "judgment"; card: JudgmentCard }> = recap
    ? recap.judgment_cards?.length ? recap.judgment_cards.map(card => ({ type: "judgment", card }) as const) : recap.cards.map(card => ({ type: "card", card }) as const) : [];
  const previewOf = (item: (typeof deckCards)[number], snapshot: RecapResponse): ExportPreview => item.type === "judgment"
    ? { type: "judgment", card: item.card, width: EXPORT_WIDTH, tone, options: shareOptions }
    : { type: "card", card: item.card, skin: snapshot.skin, width: EXPORT_WIDTH, deckRank: deckRankLabel(snapshot.cards), gift: giftLine(item.card, snapshot) };
  const locked = busy || swipe.settling;
  const atEnd = activeIndex >= slideCount - 1;
  const dwell = slideDwell(activeSlide);
  const autoplay = Boolean(recap) && inView && !reducedMotion && !paused && !holding && !hidden && !showContents && !locked && Math.abs(swipe.x) === 0 && !atEnd && activeSlide?.type !== "writing";

  /** Every move goes through here so the slide being left is remembered as seen. */
  function go(index: number) {
    if (index < 0 || index > slideCount - 1 || index === activeIndex) return;
    setSeenSlides(seen => seen.has(activeKey) ? seen : new Set(seen).add(activeKey));
    setActiveIndex(index);
  }

  // Auto-advance: the active segment fills over the dwell time, then the deck moves on. Pausing keeps the time left.
  useEffect(() => {
    if (!autoplay) return;
    if (remaining.current?.key !== activeKey) remaining.current = { key: activeKey, ms: dwell };
    const started = clock();
    const left = remaining.current;
    const timer = setTimeout(() => { remaining.current = undefined; setSeenSlides(seen => new Set(seen).add(activeKey)); setActiveIndex(index => Math.min(index + 1, slideCount - 1)); }, left.ms);
    return () => { clearTimeout(timer); left.ms = Math.max(0, left.ms - (clock() - started)); };
  }, [autoplay, activeKey, dwell, slideCount]);

  async function exportCard(resolveNode: () => HTMLElement | null | undefined, name: string, text: string, share: boolean) {
    if (exportLock.current) return;
    exportLock.current = true;
    setBusy(true);
    setMessage("");
    try {
      const node = resolveNode();
      if (!node) throw new Error("카드를 준비하지 못했어요. 다시 시도해 주세요.");
      const blob = await renderCard(node);
      const file = new File([blob], name, { type: "image/png" });
      if (share && navigator.share && navigator.canShare?.({ files: [file] })) {
        try {
          await navigator.share({ files: [file], text });
          return;
        } catch (failure) {
          if (failure instanceof DOMException && failure.name === "AbortError") return;
        }
      }
      downloadFile(file, name);
      if (share) setMessage("공유 메뉴를 사용할 수 없어 이미지를 저장했어요.");
    } catch (failure) {
      setMessage(exportError(failure));
    } finally {
      setExportPreview(undefined);
      exportLock.current = false;
      setBusy(false);
    }
  }

  // Saved PNGs always come from a static final-state copy of the card on screen.
  function exportActiveCard(share: boolean) {
    if (!recap || (activeSlide?.type !== "card" && activeSlide?.type !== "judgment")) return;
    const preview = previewOf(activeSlide, recap);
    const number = deckCards.findIndex(item => item.card === activeSlide.card) + 1;
    void exportCard(() => {
      flushSync(() => setExportPreview(preview));
      return exportRef.current;
    }, `santacut-recap-${String(Math.max(1, number)).padStart(2, "0")}.png`, share ? recap.share_text : "", share);
  }

  async function exportAll() {
    if (!recap || !deckCards.length || exportLock.current) return;
    exportLock.current = true;
    setBusy(true);
    setMessage("");
    const snapshot = recap;
    const items = deckCards;
    try {
      const images: Blob[] = [];
      for (const [index, item] of items.entries()) {
        flushSync(() => {
          setExportPreview(previewOf(item, snapshot));
          setExportProgress(`전체 카드 저장 준비 중 · ${index + 1} / ${items.length}`);
        });
        if (!exportRef.current) throw new Error("카드를 준비하지 못했어요. 다시 시도해 주세요.");
        const blob = await renderCard(exportRef.current);
        images.push(blob);
      }
      images.forEach((blob, index) => {
        window.setTimeout(() => downloadFile(blob, `santacut-recap-${String(index + 1).padStart(2, "0")}.png`), index * 350);
      });
      setMessage(`카드 ${items.length}장을 각각 PNG로 저장했어요. 브라우저에서 여러 파일 다운로드를 허용해 주세요.`);
    } catch (failure) {
      setMessage(exportError(failure));
    } finally {
      setExportPreview(undefined);
      setExportProgress("");
      exportLock.current = false;
      setBusy(false);
    }
  }

  function moveSwipe(event: React.TouchEvent<HTMLElement>) {
    const start = touchStart.current;
    if (!start || !recap || busy || swipe.settling || event.touches.length !== 1) return;
    const dx = event.touches[0].clientX - start.x;
    const dy = event.touches[0].clientY - start.y;
    if (Math.abs(dy) > Math.abs(dx) && Math.abs(dy) > 8) {
      touchStart.current = undefined;
      if (swipe.x) setSwipe({ x: 0, neighbor: null, settling: false });
      return;
    }
    if (Math.abs(dx) < 8) return;
    const neighbor = activeIndex + (dx < 0 ? 1 : -1);
    const canMove = neighbor >= 0 && neighbor < slideCount;
    const width = stageRef.current?.querySelector<HTMLElement>(".flow-recap-slide")?.getBoundingClientRect().width || EXPORT_WIDTH;
    setSwipe({ x: Math.sign(dx) * Math.min(canMove ? Math.abs(dx) : Math.abs(dx) * .18, canMove ? width : 28), neighbor: canMove ? neighbor : null, settling: false });
  }

  function finishSwipe(event: React.TouchEvent<HTMLElement>) {
    const start = touchStart.current;
    touchStart.current = undefined;
    if (!start || !recap || busy || swipe.settling) return;
    const dx = event.changedTouches[0].clientX - start.x;
    const dy = event.changedTouches[0].clientY - start.y;
    const neighbor = activeIndex + (dx < 0 ? 1 : -1);
    const advance = Math.abs(dx) > 50 && Math.abs(dx) > Math.abs(dy) && neighbor >= 0 && neighbor < slideCount;
    if (!swipe.x && !advance) return;
    const width = stageRef.current?.querySelector<HTMLElement>(".flow-recap-slide")?.getBoundingClientRect().width || EXPORT_WIDTH;
    setSwipe({ x: advance ? Math.sign(dx) * (width + 12) : 0, neighbor: advance ? neighbor : swipe.neighbor, settling: true });
    const duration = reducedMotion ? 0 : 280;
    swipeTimer.current = setTimeout(() => {
      if (advance) go(neighbor);
      setSwipe({ x: 0, neighbor: null, settling: false });
      swipeTimer.current = undefined;
    }, duration);
  }

  /** A tap during a reveal shows the card's final state; otherwise the left third goes back and the rest goes on. */
  function tap(back: boolean) {
    if (locked) return;
    if (staged) { setSkippedSlide(activeKey); return; }
    go(activeIndex + (back ? -1 : 1));
  }

  function tapCard(event: React.MouseEvent<HTMLElement>) {
    if (press.current.long) { press.current.long = false; return; }
    const box = event.currentTarget.getBoundingClientRect();
    tap(box.width > 0 && event.clientX - box.left < box.width / 3);
  }

  function keyCard(event: React.KeyboardEvent<HTMLElement>) {
    if (event.key === "ArrowRight" || event.key === "ArrowLeft") { event.preventDefault(); if (!locked) go(activeIndex + (event.key === "ArrowLeft" ? -1 : 1)); }
    else if (event.key === "Enter" || event.key === " ") { event.preventDefault(); tap(false); }
  }

  const renderSlide = (slide: Slide | undefined, live: boolean) => {
    if (!recap || !slide) return null;
    if (slide.type === "writing") return <WritingCard recap={recap} animate={!reducedMotion && slide === activeSlide} />;
    if (slide.type === "cover") return <CoverFace scope={slide.scope} live={live} />;
    if (slide.type === "judgment") return <JudgmentFace card={slide.card} tone={tone} options={isShareCard(slide.card) ? shareOptions : NO_SHARE_OPTIONS} deck={recap.judgment_cards} />;
    return <RecapFace card={slide.card} deckRank={deckRankLabel(recap.cards)} skin={recap.skin} pending={recap.ranking_pending} live={live} gift={giftLine(slide.card, recap)} />;
  };
  const slideClass = (slide: Slide | undefined) => !recap || !slide ? "" : slide.type === "card" ? recapCardClass(slide.card, recap.skin) : slide.type === "judgment" ? judgmentCardClass(slide.card)
    : slide.type === "cover" ? `flow-recap-card is-cover ${recap.skin === "COAL" ? "is-coal" : ""}` : `flow-recap-card is-writing ${recap.skin === "COAL" ? "is-coal" : ""}`;
  const position = (index: number) => `${slideCount}장 가운데 ${index + 1}장`;

  return <>
    {recap && <section className="flow-recap" aria-label="팩폭 산타 카드">
      <GiftVerdict recap={recap} />
      {recap.recap_pending && <p className="flow-status-pill flow-recap-writing-note" role="status">산타가 남은 카드를 쓰는 중이에요</p>}
      <div className="flow-recap-top"><strong><span>지금 카드</span> {String(activeIndex + 1).padStart(2, "0")} <i>/</i> {String(slideCount).padStart(2, "0")}</strong>
        <div className="flow-recap-top-actions">
          {recap.judgment_cards?.length ? <button type="button" className="flow-recap-tone" aria-pressed={tone === "spicy"} aria-label={`말투 ${tone === "spicy" ? "매운맛" : "순한맛"}, 눌러서 ${tone === "spicy" ? "순한맛" : "매운맛"}으로 바꾸기`}
            onClick={() => setTone(value => { const next = value === "spicy" ? "mild" : "spicy"; saveTone(next); return next; })}>{tone === "spicy" ? "매운맛" : "순한맛"}</button> : null}
          {!reducedMotion && <button type="button" className="flow-recap-pause" aria-pressed={!paused} onClick={() => setPaused(value => !value)}><span aria-hidden="true">{paused ? "▶" : "❚❚"}</span>자동 넘김</button>}
          <button type="button" disabled={locked} aria-expanded={showContents} onClick={() => setShowContents(value => !value)}>목차 <span aria-hidden="true">⌄</span></button>
        </div>
      </div>
      <p className="flow-sr-only" aria-live="polite" aria-atomic="true">{`${position(activeIndex)}, ${slideName(activeSlide)}`}</p>
      <div className="flow-recap-progress" role="progressbar" aria-label="카드 진행" aria-valuemin={1} aria-valuemax={slideCount} aria-valuenow={activeIndex + 1} aria-valuetext={`${position(activeIndex)} · ${slideName(activeSlide)}`}>
        {slides.map((slide, index) => {
          const side = slideSide(slide);
          return <span key={index} className={`${index < activeIndex ? "is-done" : ""}${index === activeIndex ? " is-active" : ""}${side ? ` is-${side.toLowerCase()}` : ""}`}>
            {index === activeIndex && <i key={activeKey} className={autoplay ? "is-running" : atEnd || reducedMotion || activeSlide?.type === "writing" ? "is-full" : "is-paused"} style={{ animationDuration: `${dwell}ms` }} />}
          </span>;
        })}
      </div>
      {showContents && <div className="flow-recap-contents" aria-label="카드 목차">{slides.map((slide, index) => {
        const side = slideSide(slide);
        return <button key={index} type="button" disabled={locked} className={side ? `is-${side.toLowerCase()}` : undefined} aria-current={index === activeIndex ? "step" : undefined} onClick={() => { go(index); setShowContents(false); }}>
          <span>{String(index + 1).padStart(2, "0")}</span>{side && <SideMark side={side} />}{slideName(slide)}
        </button>;
      })}</div>}
      <div ref={stageRef} className={`flow-recap-stage${swipe.settling ? " is-settling" : ""}`} role="group" tabIndex={0} aria-label="카드를 눌러 넘겨요. 왼쪽 3분의 1은 이전, 나머지는 다음이에요."
        onTouchStart={event => { touchStart.current = !locked && event.touches.length === 1 ? { x: event.touches[0].clientX, y: event.touches[0].clientY } : undefined; }}
        onTouchMove={moveSwipe} onTouchEnd={finishSwipe} onTouchCancel={() => { touchStart.current = undefined; setSwipe({ x: 0, neighbor: null, settling: false }); }}
        onPointerDown={() => { press.current = { at: clock(), long: false }; setHolding(true); }}
        onPointerUp={() => { press.current.long = clock() - press.current.at >= LONG_PRESS_MS; setHolding(false); }}
        onPointerCancel={() => setHolding(false)} onPointerLeave={() => setHolding(false)}
        onClickCapture={event => { if (swipe.settling || Math.abs(swipe.x) > 8) { event.preventDefault(); event.stopPropagation(); } }}
        onClick={tapCard} onKeyDown={keyCard}>
        <div className="flow-recap-track"><div className="flow-recap-slide" style={{ transform: `translate3d(${swipe.x}px, 0, 0)` }}>
          {activeSlide && <article key={activeKey} className={`${slideClass(activeSlide)}${staged ? " is-staged" : ""}`} aria-roledescription="카드" aria-label={`${position(activeIndex)}, ${slideName(activeSlide)}`} aria-busy={activeSlide.type === "writing" ? true : undefined}>
            {renderSlide(activeSlide, staged)}
          </article>}
        </div>
        {swipe.neighbor !== null && <div aria-hidden="true" className={`flow-recap-slide is-neighbor ${swipe.neighbor > activeIndex ? "is-next" : "is-previous"}`} style={{ transform: `translate3d(${swipe.x}px, 0, 0)` }}>
          <article className={slideClass(slides[swipe.neighbor])}>{renderSlide(slides[swipe.neighbor], false)}</article>
        </div>}</div>
      </div>
      <div className="flow-recap-nav"><button type="button" disabled={locked || activeIndex === 0} onClick={() => go(activeIndex - 1)}>← 이전</button><span>{slideName(activeSlide)}</span><button type="button" disabled={locked || atEnd} onClick={() => go(activeIndex + 1)}>다음 →</button></div>
      {atEnd && slideCount > 1 && activeSlide?.type !== "writing" && <button type="button" className="flow-recap-replay" disabled={locked} onClick={() => go(0)}>처음부터 다시 보기 <span aria-hidden="true">↺</span></button>}
      {canShare && <div id="recap-share-actions" className="flow-recap-tools">
        {activeSlide?.type === "judgment" && isShareCard(activeSlide.card) && <div className="flow-recap-toggles" role="group" aria-label="공유 카드 설정">
          <button type="button" aria-pressed={shareOptions.maskNames} onClick={() => setShareOptions(value => ({ ...value, maskNames: !value.maskNames }))}>이름 가리기</button>
          <button type="button" aria-pressed={shareOptions.hideQuotes} onClick={() => setShareOptions(value => ({ ...value, hideQuotes: !value.hideQuotes }))}>인용문 숨기기</button>
        </div>}
        <div className="flow-extra-actions"><button disabled={busy} aria-label={`${slideName(activeSlide)} 카드 공유`} onClick={() => exportActiveCard(true)}>이 카드 공유 <span aria-hidden="true">↗</span></button><button disabled={busy} aria-label={`${slideName(activeSlide)} 카드 저장`} onClick={() => exportActiveCard(false)}>이 카드 저장</button></div>
        <div className="flow-extra-actions flow-recap-save-all"><button disabled={busy} onClick={() => void exportAll()}>전체 {deckCards.length}장 개별 저장 <span aria-hidden="true">↓</span></button></div></div>}
      <ResultLinkShare key={recap.assessment_id} ranked={ranked || recap.rank != null} />
      <p className="flow-extra-share-text">{recap.share_text}</p>
      {/* Everything that explains the deck sits folded below it, in the order of recap deck design §7. */}
      <details className="flow-recap-context"><summary>분석 범위와 기준 확인 <span aria-hidden="true">＋</span></summary><div>
        {recap.scope && <ScopeNotice scope={recap.scope} />}
        {recap.definitions && <ScoreDefinitions definitions={recap.definitions} />}
        <DeliveryNotice />
        {timingLine(recap.timing) && <p className="flow-recap-timing">생성 시간 {timingLine(recap.timing)}</p>}
        <p className="flow-recap-snapshot">점수와 판정은 생성 시점에 고정돼요. 선물 순서는 다른 참가자 결과에 따라 바뀔 수 있어요.</p>
      </div></details>
    </section>}
    {exportPreview && <div className="flow-recap-export" aria-hidden="true" style={{ width: exportPreview.width }}>
      {exportPreview.type === "judgment" ? <article ref={exportRef} className={judgmentCardClass(exportPreview.card)}>
        <JudgmentFace card={exportPreview.card} tone={exportPreview.tone} options={isShareCard(exportPreview.card) ? exportPreview.options : NO_SHARE_OPTIONS} deck={recap?.judgment_cards} />
      </article> : <article ref={exportRef} className={recapCardClass(exportPreview.card, exportPreview.skin)}>
        <RecapFace card={exportPreview.card} deckRank={exportPreview.deckRank} skin={exportPreview.skin} pending={false} gift={exportPreview.gift} />
      </article>}
    </div>}
    {error && <p className="flow-error" role="alert">새 결과 카드를 불러오지 못했어요. {error}</p>}
    {message && <p role="status">{message}</p>}
    {busy && <p role="status">{exportProgress || "이미지를 만들고 있어요."}</p>}
  </>;
}

function GiftVerdict({ recap }: { recap: RecapResponse }) {
  const judgment = recap.judgment_cards?.find(card => card.kind === "JUDGMENT");
  const giftEligible = recap.gift_eligible ?? (judgment?.kind === "JUDGMENT" ? judgment.gift_eligible : null) ?? recap.skin === "GIFT";
  const giftOrder = giftEligible ? recap.delivery_sequence : null;
  const giftSentence = recap.judgment_cards?.find(card => card.kind === "GIFT_SENTENCE");
  const deliveryLabel = giftSentence?.kind === "GIFT_SENTENCE" ? giftSentence.delivery_label : null;
  const legacyDelivery = deckDelivery(recap.cards);
  const arrival = deliveryLabel || (legacyDelivery?.kind === "scheduled" ? `${legacyDelivery.date} ${legacyDelivery.time}` : null);
  return <section className={`flow-gift-verdict ${giftEligible ? "is-gift" : "is-coal"}`} aria-label="산타 판정">
    <div className="flow-gift-verdict-top"><p className="flow-gift-verdict-eyebrow">2026 산타컷 판정</p><span className="flow-gift-verdict-score">{recap.score_text}<small>점</small></span></div>
    <div className="flow-gift-verdict-hero"><h2>{giftEligible ? "착한 아이" : "나쁜 아이"}</h2><div className="flow-gift-verdict-mascot" aria-hidden="true"><StuckSanta freed={giftEligible} /></div></div>
    <div className="flow-gift-verdict-details">
      <div><span>선물 판정</span><strong>{giftEligible ? "선물 받을 수 있어요" : "올해 선물은 없어요"}</strong></div>
      <div><span>선물 순서</span><strong>{giftEligible ? giftOrder != null ? `${giftOrder.toLocaleString("ko-KR")}번째로 받아요` : "순서를 정하고 있어요" : "해당 없음"}</strong></div>
      {giftEligible && arrival && <div className="flow-gift-verdict-delivery"><span>선물 도착 예정</span><strong>{arrival}</strong></div>}
    </div>
    <p className="flow-gift-verdict-foot">{giftEligible ? "산타의 배송 명단에 올랐어요." : "다음 크리스마스에는 다시 도전해 봐요."}</p>
    {!recap.recap_pending && <a className="flow-recap-cover-share" href="#recap-share-actions">결론 카드 공유하기 <span aria-hidden="true">↗</span></a>}
  </section>;
}

/** Lines the writing slot steps through so the wait reads as work in progress (owner report 2026-12-15 "장부 왤케 느림"). */
export const WRITING_STEPS = ["착한 짓 장부를 넘기는 중", "나쁜 짓 장부를 넘기는 중", "판정문에 도장 찍는 중"] as const;
export const WRITING_STEP_MS = 2_500;

/**
 * Slot at the end of the deck while the card writer is still going; the written cards take its place when they land.
 * It shows how many cards are already in and steps through WRITING_STEPS (held on the first under reduced motion). Auto-advance stops here.
 */
function WritingCard({ recap, animate }: { recap: RecapResponse; animate: boolean }) {
  const [step, setStep] = useState(0);
  useEffect(() => {
    if (!animate) return;
    const timer = setInterval(() => setStep(value => (value + 1) % WRITING_STEPS.length), WRITING_STEP_MS);
    return () => clearInterval(timer);
  }, [animate]);
  const shown = animate ? step : 0;
  return <>
    <div className="flow-recap-card-top"><span>산타컷</span><RankText label={deckRankLabel(recap.cards)} pending={recap.ranking_pending} /></div>
    <p className="flow-recap-kicker">다음 카드</p>
    <div className="flow-recap-copy">
      <p className="flow-recap-writing-title">산타가 착한 짓·나쁜 짓 장부를 정리하는 중</p>
      <p className="flow-recap-writing-count">벌써 카드 {recap.cards.length}장 도착 · 남은 카드는 이 자리에 바로 나타나요</p>
      <ol className="flow-recap-writing-steps" aria-label="장부 정리 순서">
        {WRITING_STEPS.map((label, index) => <li key={label} className={index < shown ? "is-done" : index === shown ? "is-active" : undefined} aria-current={index === shown ? "step" : undefined}>{label}</li>)}
      </ol>
      <span className="flow-recap-placeholder" aria-hidden="true" />
      <span className="flow-recap-placeholder is-short" aria-hidden="true" />
    </div>
    <p className="flow-recap-card-bottom">SANTA CUT · CHRISTMAS 2026</p>
  </>;
}

async function renderCard(node: HTMLElement) {
  let loadedFonts: FontFace[][];
  try {
    loadedFonts = await Promise.all([
      document.fonts.load('400 16px "Santa Export Sans"', node.textContent ?? ""),
      document.fonts.load('700 16px "Santa Export Sans"', node.textContent ?? ""),
      document.fonts.load('700 16px "Santa Headline"'),
      document.fonts.load('400 16px "Santa Pen"'),
    ]);
  } catch {
    throw new Error(FONT_ERROR_MESSAGE);
  }
  if (loadedFonts.some(faces => faces.length === 0 || faces.some(face => face.status !== "loaded"))) {
    throw new Error(FONT_ERROR_MESSAGE);
  }
  await document.fonts.ready;
  // WebKit can report loaded fonts one frame before their metrics reach the export node.
  await new Promise<void>(resolve => requestAnimationFrame(() => requestAnimationFrame(() => resolve())));
  await Promise.all(Array.from(node.querySelectorAll("img")).map(image => image.decode()));
  const { default: html2canvas } = await import("html2canvas-pro");
  const canvas = await html2canvas(node, {
    backgroundColor: getComputedStyle(node).backgroundColor,
    scale: 1080 / node.getBoundingClientRect().width,
    useCORS: true,
    logging: false,
  });
  const output = document.createElement("canvas");
  output.width = 1080;
  output.height = 1920;
  const context = output.getContext("2d");
  if (!context) throw new Error("이미지를 만들지 못했어요.");
  context.drawImage(canvas, 0, 0, output.width, output.height);
  const blob = await new Promise<Blob | null>(resolve => output.toBlob(resolve, "image/png"));
  if (!blob) throw new Error("이미지를 만들지 못했어요.");
  return blob;
}

function downloadFile(file: Blob, name: string) {
  const url = URL.createObjectURL(file);
  const anchor = document.createElement("a");
  anchor.href = url;
  anchor.download = name;
  anchor.click();
  window.setTimeout(() => URL.revokeObjectURL(url), 60_000);
}
