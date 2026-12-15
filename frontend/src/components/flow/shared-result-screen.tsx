"use client";

import { FlowFrame, InfoNote, NextLink } from "./frame";
import { SharedDeck, sharedDeckOf } from "./shared-deck";
import type { PublicShare } from "@/lib/shared-result";
import { formatDeliveryTime } from "@/lib/delivery-time";

/** "2026-12-25" → "12월 25일", the arrival as the result page prints it but without the time (others only see the date). */
function etaShort(date: string) {
  const match = /^\d{4}-(\d{2})-(\d{2})$/.exec(date);
  return match ? `${Number(match[1])}월 ${Number(match[2])}일` : date;
}

const sharedAtLabel = (value: string) => {
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? null : new Intl.DateTimeFormat("ko-KR", { timeZone: "Asia/Seoul", year: "numeric", month: "long", day: "numeric" }).format(date);
};

/** The result page's score card (점수·유형 자세히 보기), filled from the frozen share: rank and arrival date as they were when shared. */
function SharedResultCard({ share }: { share: PublicShare }) {
  const rank = `${share.participant_count ? `참가자 ${share.participant_count.toLocaleString("ko-KR")}명 중 ` : ""}${share.tied ? "공동 " : ""}${share.rank}위`;
  const arrival = share.eta ? formatDeliveryTime(share.eta) : etaShort(share.eta_date);
  return <div className="flow-result-card"><span className="flow-status-pill">{share.stage === "FINAL" ? "시즌 확정" : "공유 당시 결과"}</span><span className="flow-result-face" aria-hidden="true">◉‿◉</span>
    <h2>{share.archetype_name || "산타의 판정"}</h2><p className="flow-score">{share.score_text}<span>점</span></p><p className="flow-verdict">“{share.comment || share.verdict}”</p>
    <div className="flow-result-stats"><div><small>통합 순위</small><b>{rank}</b></div><div><small>선물 도착 예정</small><b className="flow-eta">{arrival}</b></div></div>
    {share.quote && <p className="flow-fine-print">{share.nickname} 님의 한마디 · “{share.quote}”</p>}
  </div>;
}

/**
 * Public share page (/s/{token}): the friend sees the owner's result page as it was when the link was made — the same frame,
 * the same card story and the same score card — read-only. Owner tools (tone, save, share, link management, re-upload) are not here.
 */
export function SharedResultScreen({ share }: { share: PublicShare }) {
  const deck = share.cards?.length ? sharedDeckOf(share.cards) : null;
  const hasDeck = Boolean(deck && (deck.cards.length > 0 || deck.judgment.length > 0));
  const sharedAt = sharedAtLabel(share.shared_at);
  const rankLabel = `${share.participant_count ? `참가자 ${share.participant_count.toLocaleString("ko-KR")}명 중 ` : ""}${share.tied ? "공동 " : ""}${share.rank}위`;
  const arrival = share.eta ? formatDeliveryTime(share.eta) : etaShort(share.eta_date);
  return <FlowFrame back="/" live holiday={hasDeck} title={hasDeck ? `${share.nickname}의 산타컷` : <>산타의 판정이<br />도착했습니다.</>} description={hasDeck ? undefined : `${share.nickname} 님이 받은 산타의 판정이에요.`} action={hasDeck ? undefined : <NextLink href="/start">나도 산타컷 받아보기</NextLink>}>
    {hasDeck && deck && <SharedDeck skin={share.skin ?? "GIFT"} cards={deck.cards} judgment={deck.judgment} scoreText={share.score_text} etaLabel={arrival} rankLabel={rankLabel} />}
    <InfoNote>실제 선물은 배송되지 않아요. 점수와 배송 시각은 재미용 시뮬레이션이에요.</InfoNote>
    <details className="flow-legacy-result" open={!hasDeck}><summary>점수·유형 자세히 보기 <span>↗</span></summary><SharedResultCard share={share} /></details>
    {hasDeck && <NextLink href="/start" secondary>나도 산타컷 받아보기</NextLink>}
    <p className="flow-fine-print">{sharedAt ? `${sharedAt} 공유 · ` : ""}공유 당시 결과라 지금 순위와 도착 예정일은 다를 수 있어요.</p>
  </FlowFrame>;
}

/** Revoked, missing or malformed link: the backend inactive page's message in the result page's frame. */
export function SharedResultMissing() {
  return <FlowFrame back="/" title={<>더 이상 볼 수 없는<br />결과예요.</>} description="공유 링크가 비활성화되었거나 존재하지 않아요." action={<NextLink href="/start">내 산타 점수 알아보기</NextLink>}><span /></FlowFrame>;
}

/** The backend could not be reached; the link itself may still be fine. */
export function SharedResultUnavailable() {
  return <FlowFrame back="/" title={<>결과를<br />불러오지 못했어요.</>} description="잠시 뒤 이 링크를 다시 열어 주세요." action={<NextLink href="/start">내 산타 점수 알아보기</NextLink>}><span /></FlowFrame>;
}
