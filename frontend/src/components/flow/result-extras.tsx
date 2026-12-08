"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { flushSync } from "react-dom";
import { useEffect, useRef, useState } from "react";
import { getMyRecap, recapRefetchInterval, resultError, type RecapCard } from "@/lib/results";

import { deckDelivery, deckRankLabel, RecapFace, recapCardClass, recapListName, STAGED_KINDS, type DeliveryReveal } from "./recap-cards";
import { RecapReportView } from "./recap-report";
import { ResultLinkShare } from "./result-link-share";

const FONT_ERROR_MESSAGE = "공유 이미지 글꼴을 불러오지 못했어요. 다시 시도해 주세요.";
const exportError = (failure: unknown) => failure instanceof Error && failure.message === FONT_ERROR_MESSAGE ? FONT_ERROR_MESSAGE : resultError(failure);

export function ResultExtras({ recapAvailable, ranked = false }: { recapAvailable?: boolean; ranked?: boolean }) {
  const recapQuery = useQuery({
    queryKey: ["me", "recap"],
    queryFn: ({ signal }) => getMyRecap(signal),
    enabled: Boolean(recapAvailable),
    staleTime: 0,
    placeholderData: keepPreviousData,
    // Keep asking while the latest result waits for its rank; stop on errors or after the poll cap.
    refetchInterval: query => recapRefetchInterval(query.state),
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
  const cardRefs = useRef<Record<string, HTMLElement | null>>({});

  useEffect(() => () => { if (swipeTimer.current) clearTimeout(swipeTimer.current); }, []);

  // A new assessment starts from the first card; rank refreshes keep the current card.
  if (recap && recap.assessment_id !== assessmentId) {
    setAssessmentId(recap.assessment_id);
    setActiveIndex(0);
  } else if (recap && recap.cards.length > 0 && activeIndex > recap.cards.length - 1) {
    setActiveIndex(recap.cards.length - 1);
  }

  const error = recapQuery.isError ? resultError(recapQuery.error) : "";
  const activeCard = recap?.cards[activeIndex];
  const delivery = recap ? deckDelivery(recap.cards) : null;
  // The report replaces the carousel once it lands; sharing still uses the cards, led by the conclusion card.
  const report = recap?.report ?? null;
  const shareIndex = report && recap ? Math.max(0, recap.cards.findIndex(card => card.kind === "CONCLUSION")) : activeIndex;
  const shareCard = recap?.cards[shareIndex];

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

  // The live card may still be mid-reveal, so saved PNGs always come from a static final-state copy.
  function exportRecapCard(share: boolean) {
    if (!recap || !shareCard) return;
    const card = shareCard;
    const width = (report ? undefined : cardRefs.current.recap?.getBoundingClientRect().width) || 340;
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
    const width = (report ? undefined : cardRefs.current.recap?.getBoundingClientRect().width) || 340;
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
    const canMove = neighbor >= 0 && neighbor < recap.cards.length;
    const width = stageRef.current?.querySelector<HTMLElement>(".flow-recap-slide")?.getBoundingClientRect().width || 340;
    setSwipe({ x: Math.sign(dx) * Math.min(canMove ? Math.abs(dx) : Math.abs(dx) * .18, canMove ? width : 28), neighbor: canMove ? neighbor : null, settling: false });
  }

  function finishSwipe(event: React.TouchEvent<HTMLElement>) {
    const start = touchStart.current;
    touchStart.current = undefined;
    if (!start || !recap || busy || swipe.settling) return;
    const dx = event.changedTouches[0].clientX - start.x;
    const dy = event.changedTouches[0].clientY - start.y;
    const neighbor = activeIndex + (dx < 0 ? 1 : -1);
    const advance = Math.abs(dx) > 50 && Math.abs(dx) > Math.abs(dy) && neighbor >= 0 && neighbor < recap.cards.length;
    if (!swipe.x && !advance) return;
    const width = stageRef.current?.querySelector<HTMLElement>(".flow-recap-slide")?.getBoundingClientRect().width || 340;
    setSwipe({ x: advance ? Math.sign(dx) * (width + 12) : 0, neighbor: advance ? neighbor : swipe.neighbor, settling: true });
    const duration = window.matchMedia?.("(prefers-reduced-motion: reduce)").matches ? 0 : 280;
    swipeTimer.current = setTimeout(() => {
      if (advance) setActiveIndex(neighbor);
      setSwipe({ x: 0, neighbor: null, settling: false });
      swipeTimer.current = undefined;
    }, duration);
  }
  return <>
    {recap && <section className="flow-recap" aria-label="팩폭 산타 카드">
      <div className="flow-recap-heading"><div><p>YOUR SANTA CUT</p><h2>{report ? "나의 리캡 보고서" : "나의 리캡 카드"}</h2></div><span>{report ? `${report.sections.length}개 항목의 판정` : `${recap.cards.length}장의 판정`}</span></div>
      {!report && recap.report_pending && <p className="flow-status-pill flow-recap-report-pending" role="status">산타 감사팀이 보고서를 쓰는 중이에요</p>}
      {report ? <>
        <RecapReportView report={report} cards={recap.cards} skin={recap.skin} pending={recap.ranking_pending} />
        {shareCard && <div className="flow-recap-tools"><div className="flow-recap-tools-heading"><div><p>KEEP & SHARE</p><h2>결론 카드로 남겨요</h2></div><span aria-hidden="true">↗</span></div><div className="flow-extra-actions"><button disabled={busy} onClick={() => exportRecapCard(true)}>결론 카드 공유 <span aria-hidden="true">↗</span></button><button disabled={busy} onClick={() => exportRecapCard(false)}>결론 카드 저장</button></div>
          <div className="flow-extra-actions flow-recap-save-all"><button disabled={busy} onClick={() => void exportAll()}>전체 {recap.cards.length}장 개별 저장 <span aria-hidden="true">↓</span></button></div></div>}
      </> : <>
      <div className="flow-recap-top"><strong aria-live="polite"><span>지금 카드</span> {String(activeIndex + 1).padStart(2, "0")} <i>/</i> {String(recap.cards.length).padStart(2, "0")}</strong><button type="button" disabled={busy || swipe.settling} aria-expanded={showContents} onClick={() => setShowContents(value => !value)}>전체 카드 보기 <span aria-hidden="true">⌄</span></button></div>
      <div className="flow-recap-progress" aria-label="카드 선택">{recap.cards.map((card, index) =>
        <button key={card.index} type="button" disabled={busy || swipe.settling} className={index === activeIndex ? "is-active" : ""} aria-label={`${index + 1}번째 카드 ${recapListName(card)}`} aria-current={index === activeIndex ? "step" : undefined} onClick={() => setActiveIndex(index)} />
      )}</div>
      {showContents && <div className="flow-recap-contents" aria-label="전체 카드 목록">{recap.cards.map((card, index) => <button key={card.index} type="button" disabled={busy || swipe.settling} aria-current={index === activeIndex ? "step" : undefined} onClick={() => { setActiveIndex(index); setShowContents(false); }}><span>{String(index + 1).padStart(2, "0")}</span>{recapListName(card)}</button>)}</div>}
      {activeCard && <>
        <div ref={stageRef} className={`flow-recap-stage${swipe.settling ? " is-settling" : ""}`}
          onTouchStart={event => { touchStart.current = !busy && !swipe.settling && event.touches.length === 1 ? { x: event.touches[0].clientX, y: event.touches[0].clientY } : undefined; }}
          onTouchMove={moveSwipe} onTouchEnd={finishSwipe} onTouchCancel={() => { touchStart.current = undefined; setSwipe({ x: 0, neighbor: null, settling: false }); }}
          onClickCapture={event => { if (swipe.settling || Math.abs(swipe.x) > 8) { event.preventDefault(); event.stopPropagation(); } }}>
          <div className="flow-recap-track"><div className="flow-recap-slide" style={{ transform: `translate3d(${swipe.x}px, 0, 0)` }}><LiveRecapCard key={`${recap.assessment_id}-${activeIndex}`} card={activeCard} skin={recap.skin} pending={recap.ranking_pending} deckRank={deckRankLabel(recap.cards)} delivery={delivery}
            active fresh={!seenCards.has(`${recap.assessment_id}-${activeIndex}`)}
            onSeen={() => setSeenCards(seen => seen.has(`${recap.assessment_id}-${activeIndex}`) ? seen : new Set(seen).add(`${recap.assessment_id}-${activeIndex}`))}
            nodeRef={node => { cardRefs.current.recap = node; }} /></div>
          {swipe.neighbor !== null && <div aria-hidden="true" className={`flow-recap-slide is-neighbor ${swipe.neighbor > activeIndex ? "is-next" : "is-previous"}`} style={{ transform: `translate3d(${swipe.x}px, 0, 0)` }}>
            <article className={recapCardClass(recap.cards[swipe.neighbor], recap.skin)}><RecapFace card={recap.cards[swipe.neighbor]} deckRank={deckRankLabel(recap.cards)} skin={recap.skin} pending={recap.ranking_pending} delivery={delivery} /></article>
          </div>}</div>
        </div>
        <div className="flow-recap-nav"><button type="button" disabled={busy || swipe.settling || activeIndex === 0} onClick={() => setActiveIndex(index => index - 1)}>← 이전</button><span>{recapListName(activeCard)}</span><button type="button" disabled={busy || swipe.settling || activeIndex === recap.cards.length - 1} onClick={() => setActiveIndex(index => index + 1)}>다음 →</button></div>
        <div className="flow-recap-tools"><div className="flow-recap-tools-heading"><div><p>KEEP & SHARE</p><h2>마음에 드는 장면을 남겨요</h2></div><span aria-hidden="true">↗</span></div><div className="flow-extra-actions"><button disabled={busy} onClick={() => exportRecapCard(true)}>이 카드 공유 <span aria-hidden="true">↗</span></button><button disabled={busy} onClick={() => exportRecapCard(false)}>현재 카드 저장</button></div>
        <div className="flow-extra-actions flow-recap-save-all"><button disabled={busy} onClick={() => void exportAll()}>전체 {recap.cards.length}장 개별 저장 <span aria-hidden="true">↓</span></button></div></div>
      </>}
      </>}
      <ResultLinkShare key={recap.assessment_id} ranked={ranked || recap.rank != null} />
      <p className="flow-extra-share-text">{recap.share_text}</p>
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

/**
 * On-screen card. A staged card plays its reveal only while it is the visible card and only on its first visit;
 * a tap, Enter or Space skips straight to the final state.
 */
function LiveRecapCard({ card, skin, pending, deckRank, delivery, active, fresh, onSeen, nodeRef }: {
  card: RecapCard; skin: string; pending: boolean; deckRank: string | null; delivery: DeliveryReveal | null; active: boolean; fresh: boolean; onSeen: () => void;
  nodeRef: (node: HTMLElement | null) => void;
}) {
  // Remember the first-visit flag for this mount so marking the card as seen does not cut its reveal short.
  const [firstVisit] = useState(fresh);
  const [skipped, setSkipped] = useState(false);
  useEffect(() => { if (active) onSeen(); }, [active, onSeen]);
  const staged = active && firstVisit && STAGED_KINDS.has(card.kind) && (card.kind !== "CONCLUSION" || !!delivery) && !skipped;
  return <article className={`${recapCardClass(card, skin)} ${staged ? "is-staged" : ""}`} ref={nodeRef}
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
