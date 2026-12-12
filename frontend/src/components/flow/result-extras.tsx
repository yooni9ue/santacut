"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { flushSync } from "react-dom";
import { useRef, useState } from "react";
import { getMyRecap, RECAP_STREAM_SAFETY_POLL_MS, recapRefetchInterval, resultError, scopeLine, timingLine, type RecapCard } from "@/lib/results";

import { deckDelivery, deckRankLabel, RecapFace, recapCardClass, type DeliveryReveal } from "./recap-cards";
import { RecapReportSkeleton, RecapReportView, reportFromCards } from "./recap-report";
import { ResultLinkShare } from "./result-link-share";
import { PhraseRecord, ScopeNotice, ScoreDefinitions } from "./result-disclosure";

// Saved PNGs are drawn from a static 9:16 copy at this width, then scaled to 1080 x 1920.
const EXPORT_WIDTH = 340;
const FONT_ERROR_MESSAGE = "공유 이미지 글꼴을 불러오지 못했어요. 다시 시도해 주세요.";
const exportError = (failure: unknown) => failure instanceof Error && failure.message === FONT_ERROR_MESSAGE ? FONT_ERROR_MESSAGE : resultError(failure);

export function ResultExtras({ recapAvailable, ranked = false, streaming = false }: { recapAvailable?: boolean; ranked?: boolean; streaming?: boolean }) {
  const recapQuery = useQuery({
    queryKey: ["me", "recap"],
    queryFn: ({ signal }) => getMyRecap(signal),
    enabled: Boolean(recapAvailable),
    staleTime: 0,
    placeholderData: keepPreviousData,
    // Keep asking while the latest result waits for its rank; stop on errors or after the poll cap.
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
  const error = recapQuery.isError ? resultError(recapQuery.error) : "";
  const delivery = recap ? deckDelivery(recap.cards) : null;
  // The result is always a report page: the whole server report once it is done, one writing skeleton while any of it is pending
  // (no half-written report is shown), and a page built from the card text when no report will come. Sharing still uses the cards, led by the conclusion card.
  const writing = Boolean(recap && (recap.report_pending || (!recap.report && recap.recap_pending)));
  const report = recap && !writing ? recap.report ?? reportFromCards(recap.cards) : null;
  const shareIndex = recap ? Math.max(0, recap.cards.findIndex(card => card.kind === "CONCLUSION")) : 0;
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

  return <>
    {recap && <section className="flow-recap" aria-label="팩폭 산타 카드">
      {report ? <RecapReportView report={report} cards={recap.cards} skin={recap.skin} pending={recap.ranking_pending} canShare={Boolean(!recap.recap_pending && shareCard)} scopeLabel={recap.scope ? scopeLine(recap.scope) : null} />
        : <RecapReportSkeleton cards={recap.cards} skin={recap.skin} pending={recap.ranking_pending} />}
      {!recap.recap_pending && !writing && shareCard && <div id="recap-share-actions" className="flow-recap-tools"><div className="flow-recap-tools-heading"><div><p>KEEP & SHARE</p><h2>이 판결, 친구에게 보여줄래요?</h2></div><span aria-hidden="true">↗</span></div><div className="flow-extra-actions"><button disabled={busy} onClick={() => exportRecapCard(true)}>결론 카드 공유 <span aria-hidden="true">↗</span></button><button disabled={busy} onClick={() => exportRecapCard(false)}>결론 카드 저장</button></div>
        <div className="flow-extra-actions flow-recap-save-all"><button disabled={busy} onClick={() => void exportAll()}>전체 {recap.cards.length}장 개별 저장 <span aria-hidden="true">↓</span></button></div></div>}
      <ResultLinkShare key={recap.assessment_id} ranked={ranked || recap.rank != null} />
      <p className="flow-extra-share-text">{recap.share_text}</p>
      <details className="flow-recap-context"><summary>분석 범위와 기록 확인 <span aria-hidden="true">＋</span></summary><div>
        {recap.scope && <ScopeNotice scope={recap.scope} />}
        <PhraseRecord facts={recap.phrase_facts} />
        {timingLine(recap.timing, recap.report_pending) && <p className="flow-recap-timing">생성 시간 {timingLine(recap.timing, recap.report_pending)}</p>}
        <p className="flow-recap-snapshot">리포트 본문(총점·카운트·컷)은 생성 시점에 고정돼 새로고침해도 바뀌지 않아요. 순위는 다른 참가자 결과에 따라 실시간으로 갱신돼요.</p>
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
