"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { isAxiosError } from "axios";
import { flushSync } from "react-dom";
import { toBlob } from "html-to-image";
import { useEffect, useRef, useState } from "react";
import { getMyDossier, getMyRecap, recapRefetchInterval, resultError, type DossierResponse, type DossierScene, type RecapCard } from "@/lib/results";

import { deckRankLabel, RecapFace, recapCardClass, recapListName, STAGED_KINDS } from "./recap-cards";
import { ResultLinkShare } from "./result-link-share";

export function ResultExtras({ recapAvailable, dossierAvailable, refreshKey, ranked = false }: { recapAvailable?: boolean; dossierAvailable?: boolean; refreshKey?: string; ranked?: boolean }) {
  const recapQuery = useQuery({
    queryKey: ["me", "recap", refreshKey ?? ""],
    queryFn: ({ signal }) => getMyRecap(signal),
    enabled: Boolean(recapAvailable),
    staleTime: 0,
    placeholderData: keepPreviousData,
    // Keep asking while the latest result waits for its rank; stop on errors or after the poll cap.
    refetchInterval: query => recapRefetchInterval(query.state),
  });
  const recap = recapAvailable ? recapQuery.data ?? undefined : undefined;
  const [dossier, setDossier] = useState<DossierResponse>();
  const [dossierError, setDossierError] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);
  const exportLock = useRef(false);
  const exportRef = useRef<HTMLElement | null>(null);
  const [exportPreview, setExportPreview] = useState<{ card: RecapCard; skin: string; width: number; deckRank: string | null }>();
  const [exportProgress, setExportProgress] = useState("");
  const [activeIndex, setActiveIndex] = useState(0);
  const [showContents, setShowContents] = useState(false);
  const [assessmentId, setAssessmentId] = useState<string>();
  // Cards already shown in this visit; coming back to one skips its reveal.
  const [seenCards, setSeenCards] = useState<ReadonlySet<string>>(() => new Set());
  const touchStart = useRef<{ x: number; y: number } | undefined>(undefined);
  const cardRefs = useRef<Record<string, HTMLElement | null>>({});

  // A new assessment starts from the first card; rank refreshes keep the current card.
  if (recap && recap.assessment_id !== assessmentId) {
    setAssessmentId(recap.assessment_id);
    setActiveIndex(0);
  } else if (recap && recap.cards.length > 0 && activeIndex > recap.cards.length - 1) {
    setActiveIndex(recap.cards.length - 1);
  }

  useEffect(() => {
    if (!dossierAvailable) return;
    const controller = new AbortController();
    getMyDossier(controller.signal).then(setDossier).catch(failure => {
      if (controller.signal.aborted || (isAxiosError(failure) && failure.response?.status === 404)) return;
      setDossierError(resultError(failure));
    });
    return () => controller.abort();
  }, [dossierAvailable, refreshKey]);
  const error = dossierError || (recapQuery.isError ? resultError(recapQuery.error) : "");
  const activeCard = recap?.cards[activeIndex];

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
      setMessage(resultError(failure));
    } finally {
      setExportPreview(undefined);
      exportLock.current = false;
      setBusy(false);
    }
  }

  // The live card may still be mid-reveal, so saved PNGs always come from a static final-state copy.
  function exportRecapCard(share: boolean) {
    if (!recap || !activeCard) return;
    const card = activeCard;
    const width = cardRefs.current.recap?.getBoundingClientRect().width || 340;
    void exportCard(() => {
      flushSync(() => setExportPreview({ card, skin: recap.skin, width, deckRank: deckRankLabel(recap.cards) }));
      return exportRef.current;
    }, `santacut-recap-${String(activeIndex + 1).padStart(2, "0")}.png`, share ? recap.share_text : "", share);
  }

  async function exportAll() {
    if (!recap?.cards.length || exportLock.current) return;
    exportLock.current = true;
    setBusy(true);
    setMessage("");
    const snapshot = recap;
    const width = cardRefs.current.recap?.getBoundingClientRect().width || 340;
    try {
      const images: Blob[] = [];
      for (const [index, card] of snapshot.cards.entries()) {
        flushSync(() => {
          setExportPreview({ card, skin: snapshot.skin, width, deckRank: deckRankLabel(snapshot.cards) });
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
      setMessage(resultError(failure));
    } finally {
      setExportPreview(undefined);
      setExportProgress("");
      exportLock.current = false;
      setBusy(false);
    }
  }

  function finishSwipe(event: React.TouchEvent<HTMLElement>) {
    const start = touchStart.current;
    touchStart.current = undefined;
    if (!start || !recap || busy) return;
    const dx = event.changedTouches[0].clientX - start.x;
    const dy = event.changedTouches[0].clientY - start.y;
    if (Math.abs(dx) > 50 && Math.abs(dx) > Math.abs(dy)) {
      setActiveIndex(index => Math.max(0, Math.min(recap.cards.length - 1, index + (dx < 0 ? 1 : -1))));
    }
  }
  return <>
    {recap && <section className="flow-recap" aria-label="팩폭 산타 카드">
      <div className="flow-recap-top"><strong aria-live="polite">{activeIndex + 1} / {recap.cards.length}</strong><button type="button" disabled={busy} aria-expanded={showContents} onClick={() => setShowContents(value => !value)}>전체 카드 ⊞</button></div>
      <div className="flow-recap-progress" aria-label="카드 선택">{recap.cards.map((card, index) =>
        <button key={card.index} type="button" disabled={busy} className={index === activeIndex ? "is-active" : ""} aria-label={`${index + 1}번째 카드 ${recapListName(card)}`} aria-current={index === activeIndex ? "step" : undefined} onClick={() => setActiveIndex(index)} />
      )}</div>
      {showContents && <div className="flow-recap-contents" aria-label="전체 카드 목록">{recap.cards.map((card, index) => <button key={card.index} type="button" disabled={busy} aria-current={index === activeIndex ? "step" : undefined} onClick={() => { setActiveIndex(index); setShowContents(false); }}><span>{String(index + 1).padStart(2, "0")}</span>{recapListName(card)}</button>)}</div>}
      {activeCard && <>
        <LiveRecapCard key={`${recap.assessment_id}-${activeIndex}`} card={activeCard} skin={recap.skin} pending={recap.ranking_pending} deckRank={deckRankLabel(recap.cards)}
          active fresh={!seenCards.has(`${recap.assessment_id}-${activeIndex}`)}
          onSeen={() => setSeenCards(seen => seen.has(`${recap.assessment_id}-${activeIndex}`) ? seen : new Set(seen).add(`${recap.assessment_id}-${activeIndex}`))}
          nodeRef={node => { cardRefs.current.recap = node; }}
          onTouchStart={event => { touchStart.current = { x: event.touches[0].clientX, y: event.touches[0].clientY }; }}
          onTouchEnd={finishSwipe} />
        <div className="flow-recap-nav"><button type="button" disabled={busy || activeIndex === 0} onClick={() => setActiveIndex(index => index - 1)}>← 이전</button><span>{recapListName(activeCard)}</span><button type="button" disabled={busy || activeIndex === recap.cards.length - 1} onClick={() => setActiveIndex(index => index + 1)}>다음 →</button></div>
        <div className="flow-extra-actions"><button disabled={busy} onClick={() => exportRecapCard(true)}>이 카드 공유</button><button disabled={busy} onClick={() => exportRecapCard(false)}>현재 카드 저장</button></div>
        <div className="flow-extra-actions flow-recap-save-all"><button disabled={busy} onClick={() => void exportAll()}>전체 {recap.cards.length}장 개별 저장</button></div>
      </>}
      <ResultLinkShare key={recap.assessment_id} ranked={ranked || recap.rank != null} />
      <p className="flow-extra-share-text">{recap.share_text}</p>
    </section>}
    {dossier && <details className="flow-dossier" aria-label="산타 조서"><summary>산타 조서 더 보기 <span>↗</span></summary><section className="flow-extra">
      <div className="flow-extra-heading"><h2>산타 조서</h2><span>{dossier.title}</span></div>
      <div className="flow-extra-deck">{dossier.scenes.map(scene => <div key={scene.id} className="flow-extra-item">
        <article className="flow-extra-card" ref={node => { cardRefs.current[`dossier-${scene.id}`] = node; }}>
          <p className="flow-extra-kicker">SANTA CUT / {scene.speaker}</p><DossierContent scene={scene} />
        </article>
        {scene.shareable && <div className="flow-extra-actions"><button disabled={busy} onClick={() => void exportCard(() => cardRefs.current[`dossier-${scene.id}`], `santacut-dossier-${scene.id}.png`, "산타 조서", true)}>이미지 공유</button><button disabled={busy} onClick={() => void exportCard(() => cardRefs.current[`dossier-${scene.id}`], `santacut-dossier-${scene.id}.png`, "", false)}>이미지 저장</button></div>}
      </div>)}</div>
    </section></details>}
    {exportPreview && <div className="flow-recap-export" aria-hidden="true" style={{ width: exportPreview.width }}>
      <article ref={exportRef} className={recapCardClass(exportPreview.card, exportPreview.skin)}>
        <RecapFace card={exportPreview.card} deckRank={exportPreview.deckRank} skin={exportPreview.skin} pending={false} />
      </article>
    </div>}
    {error && <p className="flow-error" role="alert">새 결과 카드를 불러오지 못했어요. {error}</p>}
    {message && <p role="status">{message}</p>}
    {busy && <p role="status">{exportProgress || "이미지를 만들고 있어요."}</p>}
  </>;
}

function DossierContent({ scene }: { scene: DossierScene }) {
  return <>{scene.headline && <h3>{scene.headline}</h3>}{scene.big_value && <strong className="flow-extra-value">{scene.big_value}</strong>}{scene.lines.map(line => <p key={line.id} data-private={!line.shareable}>{line.text}</p>)}{scene.memo && <p>{scene.memo}</p>}{scene.chart && <div className="flow-extra-chart" aria-label={`${scene.chart.type} 그래프`}>{scene.chart.values.map((value, index) => <i key={index} style={{ height: `${Math.max(2, Math.min(100, value))}%` }} title={String(value)} />)}</div>}</>;
}

/**
 * On-screen card. A staged card plays its reveal only while it is the visible card and only on its first visit;
 * a tap, Enter or Space skips straight to the final state.
 */
function LiveRecapCard({ card, skin, pending, deckRank, active, fresh, onSeen, nodeRef, onTouchStart, onTouchEnd }: {
  card: RecapCard; skin: string; pending: boolean; deckRank: string | null; active: boolean; fresh: boolean; onSeen: () => void;
  nodeRef: (node: HTMLElement | null) => void;
  onTouchStart: (event: React.TouchEvent<HTMLElement>) => void; onTouchEnd: (event: React.TouchEvent<HTMLElement>) => void;
}) {
  // Remember the first-visit flag for this mount so marking the card as seen does not cut its reveal short.
  const [firstVisit] = useState(fresh);
  const [skipped, setSkipped] = useState(false);
  useEffect(() => { if (active) onSeen(); }, [active, onSeen]);
  const staged = active && firstVisit && STAGED_KINDS.has(card.kind) && !skipped;
  return <article className={`${recapCardClass(card, skin)} ${staged ? "is-staged" : ""}`} ref={nodeRef}
    tabIndex={staged ? 0 : undefined} aria-label={staged ? "누르면 바로 다 보여요" : undefined}
    onClick={() => setSkipped(true)}
    onKeyDown={event => { if (staged && (event.key === "Enter" || event.key === " ")) { event.preventDefault(); setSkipped(true); } }}
    onTouchStart={onTouchStart} onTouchEnd={onTouchEnd}>
    <RecapFace card={card} deckRank={deckRank} skin={skin} pending={pending} live={staged} />
  </article>;
}

async function renderCard(node: HTMLElement) {
  await document.fonts.ready;
  await Promise.all(Array.from(node.querySelectorAll("img")).map(image => image.decode()));
  const blob = await toBlob(node, {
    backgroundColor: getComputedStyle(node).backgroundColor,
    canvasWidth: 1080,
    canvasHeight: 1920,
    pixelRatio: 1,
    filter: element => !(element instanceof HTMLElement && element.dataset.private === "true"),
  });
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
