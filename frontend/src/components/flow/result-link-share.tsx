"use client";

import { useRef, useState } from "react";
import { createShare, resultError } from "@/lib/results";
import { trackEvent } from "@/lib/analytics";
import { formatDeliveryTime } from "@/lib/delivery-time";

export function ResultLinkShare({ ranked, rankLabel, eta }: { ranked: boolean; rankLabel?: string | null; eta?: string | null }) {
  const [url, setUrl] = useState("");
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const submitting = useRef(false);
  const input = useRef<HTMLInputElement>(null);

  async function shareLink() {
    if (!ranked || submitting.current) return;
    submitting.current = true;
    setPending(true);
    setMessage("");
    setError("");
    try {
      const link = url || (await createShare()).url;
      setUrl(link);
      const canShareNatively = typeof navigator.share === "function";
      trackEvent("share_link_created", { method: canShareNatively ? "native" : "copy" });
      if (canShareNatively) {
        try {
          await navigator.share({ title: "나의 산타컷 결과", url: link });
          return;
        } catch (failure) {
          if (failure instanceof DOMException && failure.name === "AbortError") return;
        }
      }
      try {
        await navigator.clipboard.writeText(link);
        setMessage("링크를 복사했어요. 원하는 곳에 붙여넣어 주세요.");
      } catch {
        setMessage("아래 링크를 길게 누르거나 선택해서 직접 복사해 주세요.");
      }
    } catch (failure) {
      setError(resultError(failure));
    } finally {
      submitting.current = false;
      setPending(false);
    }
  }

  return <div className="flow-recap-link-share">
    <h2>결과 링크 보내기</h2>
    <p>친구에게 산타의 판정을 보여줘요.</p>
    <div className="flow-link-result-facts"><p><span>전체 등수</span><strong>{rankLabel || "순위를 정하고 있어요"}</strong></p><p><span>선물 도착 예정</span><strong>{eta ? formatDeliveryTime(eta) : "순위 계산 중"}</strong></p></div>
    <button type="button" className="flow-secondary" disabled={!ranked || pending} onClick={() => void shareLink()}>
      {pending ? "링크 만드는 중…" : "링크 공유하기"}<span aria-hidden="true">↗</span>
    </button>
    <p className="flow-share-note">{ranked ? "링크를 받은 사람은 누구나 리캡 카드를 모두 볼 수 있어요." : "순위가 나오면 링크를 공유할 수 있어요."}</p>
    {url && <input ref={input} aria-label="공유할 결과 링크" value={url} readOnly onFocus={() => input.current?.select()} />}
    {message && <p className="flow-share-note" role="status">{message}</p>}
    {error && <p className="flow-error" role="alert">{error}</p>}
  </div>;
}
