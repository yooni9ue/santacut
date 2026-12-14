"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { flushSync } from "react-dom";
import { useEffect, useRef, useState } from "react";
import { getMyRecap, RECAP_STREAM_SAFETY_POLL_MS, recapRefetchInterval, resultError, timingLine, type RecapCard, type RecapResponse } from "@/lib/results";

import { deckDelivery, deckRankLabel, RankText, RecapFace, recapCardClass, recapListName, STAGED_KINDS, type DeliveryReveal } from "./recap-cards";
import { ResultLinkShare } from "./result-link-share";
import { PhraseRecord, ScopeNotice, ScoreDefinitions } from "./result-disclosure";

// Saved PNGs are drawn from a static 9:16 copy at this width, then scaled to 1080 x 1920.
const EXPORT_WIDTH = 340;
const FONT_ERROR_MESSAGE = "공유 이미지 글꼴을 불러오지 못했어요. 다시 시도해 주세요.";
const exportError = (failure: unknown) => failure instanceof Error && failure.message === FONT_ERROR_MESSAGE ? FONT_ERROR_MESSAGE : resultError(failure);
/** Name of the trailing slot that stands in for the cards the writer has not finished yet. */
const WRITING_NAME = "산타가 쓰는 중인 카드";

/**
 * Result page: the verdict and score up top, then the recap card carousel (swipe, prev/next, contents list, a reveal on each card's first view).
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
  const [exportPreview, setExportPreview] = useState<{ card: RecapCard; skin: string; width: number; deckRank: string | null; delivery: DeliveryReveal | null }>();
  const [exportProgress, setExportProgress] = useState("");
  const [activeIndex, setActiveIndex] = useState(0);
  const [showContents, setShowContents] = useState(false);
  const [assessmentId, setAssessmentId] = useState<string>();
  // Cards already shown in this visit; coming back to one skips its reveal.
  const [seenCards, setSeenCards] = useState<ReadonlySet<string>>(() => new Set());
  const touchStart = useRef<{ x: number; y: number } | undefined>(undefined);
  const swipeTimer = useRef<ReturnType<typeof setTimeout> | undefined>(undefined);
  const stageRef = useRef<HTMLDivElement | null>(null);
  const [swipe, setSwipe] = useState<{ x: number; neighbor: number | null; settling: boolean }>({ x: 0, neighbor: null, settling: false });

  useEffect(() => () => { if (swipeTimer.current) clearTimeout(swipeTimer.current); }, []);

  // Written cards, plus one writing slot at the end while the card writer is still going.
  const slideCount = recap ? recap.cards.length + (recap.recap_pending ? 1 : 0) : 0;
  // A new assessment starts from the first card; rank refreshes and newly written cards keep the current one.
  if (recap && recap.assessment_id !== assessmentId) {
    setAssessmentId(recap.assessment_id);
    setActiveIndex(0);
  } else if (recap && slideCount > 0 && activeIndex > slideCount - 1) {
    setActiveIndex(slideCount - 1);
  }

  const error = recapQuery.isError ? resultError(recapQuery.error) : "";
  const activeCard = recap?.cards[activeIndex];
  const delivery = recap ? deckDelivery(recap.cards) : null;
  // Sharing uses the conclusion card, and only once the whole deck is written.
  const shareIndex = recap ? Math.max(0, recap.cards.findIndex(card => card.kind === "CONCLUSION")) : 0;
  const shareCard = recap?.cards[shareIndex];
  const canShare = Boolean(recap && !recap.recap_pending && shareCard);
  const slideName = (index: number) => recap?.cards[index] ? recapListName(recap.cards[index]) : WRITING_NAME;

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

  // Saved PNGs always come from a static final-state copy of the card.
  function exportRecapCard(share: boolean) {
    if (!recap || !shareCard) return;
    const card = shareCard;
    const width = EXPORT_WIDTH;
    void exportCard(() => {
      flushSync(() => setExportPreview({ card, skin: recap.skin, width, deckRank: deckRankLabel(recap.cards), delivery }));
      return exportRef.current;
    }, `santacut-recap-${String(shareIndex + 1).padStart(2, "0")}.png`, share ? recap.share_text : "", share);
  }

  async function exportAll() {
    if (!recap?.cards.length || exportLock.current) return;
    exportLock.current = true;
    setBusy(true);
    setMessage("");
    const snapshot = recap;
    const width = EXPORT_WIDTH;
    try {
      const images: Blob[] = [];
      for (const [index, card] of snapshot.cards.entries()) {
        flushSync(() => {
          setExportPreview({ card, skin: snapshot.skin, width, deckRank: deckRankLabel(snapshot.cards), delivery: deckDelivery(snapshot.cards) });
          setExportProgress(`전체 카드 저장 준비 중 · ${index + 1} / ${snapshot.cards.length}`);
        });
        if (!exportRef.current) throw new Error("카드를 준비하지 못했어요. 다시 시도해 주세요.");
        const blob = await renderCard(exportRef.current);
        images.push(blob);
      }
      images.forEach((blob, index) => {
        window.setTimeout(() => downloadFile(blob, `santacut-recap-${String(index + 1).padStart(2, "0")}.png`), index * 350);
      });
      setMessage(`카드 ${snapshot.cards.length}장을 각각 PNG로 저장했어요. 브라우저에서 여러 파일 다운로드를 허용해 주세요.`);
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
    const duration = window.matchMedia?.("(prefers-reduced-motion: reduce)").matches ? 0 : 280;
    swipeTimer.current = setTimeout(() => {
      if (advance) setActiveIndex(neighbor);
      setSwipe({ x: 0, neighbor: null, settling: false });
      swipeTimer.current = undefined;
    }, duration);
  }

  const locked = busy || swipe.settling;
  return <>
    {recap && <section className="flow-recap" aria-label="팩폭 산타 카드">
      <VerdictCover recap={recap} canShare={canShare} />
      {recap.recap_pending && <p className="flow-status-pill flow-recap-writing-note" role="status">산타가 남은 카드를 쓰는 중이에요</p>}
      <div className="flow-recap-top"><strong aria-live="polite"><span>지금 카드</span> {String(activeIndex + 1).padStart(2, "0")} <i>/</i> {String(slideCount).padStart(2, "0")}</strong><button type="button" disabled={locked} aria-expanded={showContents} onClick={() => setShowContents(value => !value)}>전체 카드 보기 <span aria-hidden="true">⌄</span></button></div>
      <div className="flow-recap-progress" aria-label="카드 선택">{Array.from({ length: slideCount }, (_, index) =>
        <button key={index} type="button" disabled={locked} className={index === activeIndex ? "is-active" : ""} aria-label={`${index + 1}번째 카드 ${slideName(index)}`} aria-current={index === activeIndex ? "step" : undefined} onClick={() => setActiveIndex(index)} />
      )}</div>
      {showContents && <div className="flow-recap-contents" aria-label="전체 카드 목록">{Array.from({ length: slideCount }, (_, index) => <button key={index} type="button" disabled={locked} aria-current={index === activeIndex ? "step" : undefined} onClick={() => { setActiveIndex(index); setShowContents(false); }}><span>{String(index + 1).padStart(2, "0")}</span>{slideName(index)}</button>)}</div>}
      <div ref={stageRef} className={`flow-recap-stage${swipe.settling ? " is-settling" : ""}`}
        onTouchStart={event => { touchStart.current = !locked && event.touches.length === 1 ? { x: event.touches[0].clientX, y: event.touches[0].clientY } : undefined; }}
        onTouchMove={moveSwipe} onTouchEnd={finishSwipe} onTouchCancel={() => { touchStart.current = undefined; setSwipe({ x: 0, neighbor: null, settling: false }); }}
        onClickCapture={event => { if (swipe.settling || Math.abs(swipe.x) > 8) { event.preventDefault(); event.stopPropagation(); } }}>
        <div className="flow-recap-track"><div className="flow-recap-slide" style={{ transform: `translate3d(${swipe.x}px, 0, 0)` }}>
          {activeCard ? <LiveRecapCard key={`${recap.assessment_id}-${activeIndex}`} card={activeCard} skin={recap.skin} pending={recap.ranking_pending} deckRank={deckRankLabel(recap.cards)} delivery={delivery}
            active fresh={!seenCards.has(`${recap.assessment_id}-${activeIndex}`)}
            onSeen={() => setSeenCards(seen => seen.has(`${recap.assessment_id}-${activeIndex}`) ? seen : new Set(seen).add(`${recap.assessment_id}-${activeIndex}`))} />
            : <WritingCard recap={recap} />}
        </div>
        {swipe.neighbor !== null && <div aria-hidden="true" className={`flow-recap-slide is-neighbor ${swipe.neighbor > activeIndex ? "is-next" : "is-previous"}`} style={{ transform: `translate3d(${swipe.x}px, 0, 0)` }}>
          {recap.cards[swipe.neighbor] ? <article className={recapCardClass(recap.cards[swipe.neighbor], recap.skin)}><RecapFace card={recap.cards[swipe.neighbor]} deckRank={deckRankLabel(recap.cards)} skin={recap.skin} pending={recap.ranking_pending} delivery={delivery} /></article>
            : <WritingCard recap={recap} />}
        </div>}</div>
      </div>
      <div className="flow-recap-nav"><button type="button" disabled={locked || activeIndex === 0} onClick={() => setActiveIndex(index => index - 1)}>← 이전</button><span>{slideName(activeIndex)}</span><button type="button" disabled={locked || activeIndex >= slideCount - 1} onClick={() => setActiveIndex(index => index + 1)}>다음 →</button></div>
      {canShare && <div id="recap-share-actions" className="flow-recap-tools"><div className="flow-recap-tools-heading"><div><p>KEEP & SHARE</p><h2>이 판결, 친구에게 보여줄래요?</h2></div><span aria-hidden="true">↗</span></div><div className="flow-extra-actions"><button disabled={busy} onClick={() => exportRecapCard(true)}>결론 카드 공유 <span aria-hidden="true">↗</span></button><button disabled={busy} onClick={() => exportRecapCard(false)}>결론 카드 저장</button></div>
        <div className="flow-extra-actions flow-recap-save-all"><button disabled={busy} onClick={() => void exportAll()}>전체 {recap.cards.length}장 개별 저장 <span aria-hidden="true">↓</span></button></div></div>}
      <ResultLinkShare key={recap.assessment_id} ranked={ranked || recap.rank != null} />
      <p className="flow-extra-share-text">{recap.share_text}</p>
      <details className="flow-recap-context"><summary>분석 범위와 기록 확인 <span aria-hidden="true">＋</span></summary><div>
        {recap.scope && <ScopeNotice scope={recap.scope} />}
        <PhraseRecord facts={recap.phrase_facts} />
        {timingLine(recap.timing) && <p className="flow-recap-timing">생성 시간 {timingLine(recap.timing)}</p>}
        <p className="flow-recap-snapshot">카드 내용(총점·카운트·컷)은 생성 시점에 고정돼 새로고침해도 바뀌지 않아요. 순위는 다른 참가자 결과에 따라 실시간으로 갱신돼요.</p>
      </div></details>
      {recap.definitions && <ScoreDefinitions definitions={recap.definitions} />}
    </section>}
    {exportPreview && <div className="flow-recap-export" aria-hidden="true" style={{ width: exportPreview.width }}>
      <article ref={exportRef} className={recapCardClass(exportPreview.card, exportPreview.skin)}>
        <RecapFace card={exportPreview.card} deckRank={exportPreview.deckRank} skin={exportPreview.skin} pending={false} delivery={exportPreview.delivery} />
      </article>
    </div>}
    {error && <p className="flow-error" role="alert">새 결과 카드를 불러오지 못했어요. {error}</p>}
    {message && <p role="status">{message}</p>}
    {busy && <p role="status">{exportProgress || "이미지를 만들고 있어요."}</p>}
  </>;
}

/** Verdict and score ahead of the deck (#241): the conclusion title, the total in large type, the grade and gift-cut distance once a ruling card is written. */
function VerdictCover({ recap, canShare }: { recap: RecapResponse; canShare: boolean }) {
  const verdict = recap.cards.find((card): card is Extract<RecapCard, { kind: "VERDICT" }> => card.kind === "VERDICT");
  const conclusion = recap.cards.find((card): card is Extract<RecapCard, { kind: "CONCLUSION" }> => card.kind === "CONCLUSION");
  const ruling = conclusion ?? verdict;
  return <section className={`flow-recap-ruling ${recap.skin === "COAL" ? "is-coal" : ""}`} aria-label="산타 판정">
    <p className="flow-recap-ruling-eyebrow">SANTA CUT <span>✳</span> MY VERDICT</p>
    <h2 className="flow-recap-ruling-title">{conclusion?.title || verdict?.verdict || "올해 대화, 산타가 읽는 중"}</h2>
    <div className="flow-recap-ruling-score" aria-label="산타 판정 점수">
      <p><strong>{recap.score_text}</strong><span>점</span></p>
      {ruling && <div><span>{ruling.grade}</span><span>선물 컷 {ruling.cut_distance}</span></div>}
    </div>
    {canShare && <a className="flow-recap-cover-share" href="#recap-share-actions">결론 카드 공유하기 <span aria-hidden="true">↗</span></a>}
  </section>;
}

/** Slot at the end of the deck while the card writer is still going; the written cards take its place when they land. */
function WritingCard({ recap }: { recap: RecapResponse }) {
  return <article className={`flow-recap-card is-writing ${recap.skin === "COAL" ? "is-coal" : ""}`} aria-label={WRITING_NAME} aria-busy="true">
    <div className="flow-recap-card-top"><span>산타컷</span><RankText label={deckRankLabel(recap.cards)} pending={recap.ranking_pending} /></div>
    <p className="flow-recap-kicker">다음 카드</p>
    <div className="flow-recap-copy">
      <p className="flow-recap-line">산타가 남은 카드를 쓰는 중이에요. 다 쓰면 이 자리에 바로 나타나요.</p>
      <span className="flow-recap-placeholder" aria-hidden="true" />
      <span className="flow-recap-placeholder is-short" aria-hidden="true" />
    </div>
    <p className="flow-recap-card-bottom">SANTA CUT · CHRISTMAS 2026</p>
  </article>;
}

/**
 * On-screen card. A staged card plays its reveal only while it is the visible card and only on its first visit;
 * a tap, Enter or Space skips straight to the final state.
 */
function LiveRecapCard({ card, skin, pending, deckRank, delivery, active, fresh, onSeen }: {
  card: RecapCard; skin: string; pending: boolean; deckRank: string | null; delivery: DeliveryReveal | null; active: boolean; fresh: boolean; onSeen: () => void;
}) {
  // Remember the first-visit flag for this mount so marking the card as seen does not cut its reveal short.
  const [firstVisit] = useState(fresh);
  const [skipped, setSkipped] = useState(false);
  useEffect(() => { if (active) onSeen(); }, [active, onSeen]);
  const staged = active && firstVisit && STAGED_KINDS.has(card.kind) && (card.kind !== "CONCLUSION" || !!delivery) && !skipped;
  return <article className={`${recapCardClass(card, skin)} ${staged ? "is-staged" : ""}`}
    tabIndex={staged ? 0 : undefined} aria-label={staged ? "누르면 바로 다 보여요" : undefined}
    onClick={() => setSkipped(true)}
    onKeyDown={event => { if (staged && (event.key === "Enter" || event.key === " ")) { event.preventDefault(); setSkipped(true); } }}>
    <RecapFace card={card} deckRank={deckRank} skin={skin} pending={pending} delivery={delivery} live={staged} />
  </article>;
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
