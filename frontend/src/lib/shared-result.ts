import { cache } from "react";
import { formatDeliveryTime } from "./delivery-time";

/**
 * One card of a shared deck as GET /v1/public/shares/{token} sends it: the snapshot frozen when the link was made, in the same
 * snake_case names as GET /v1/me/recap cards. Judgment-deck cards keep their stored title / verdict / line / details plus the
 * structured values saved from card revision 21 (items, titles, lines, months, hours, rows …). The server already dropped what
 * others must not see: no partner words, delivery only as a date (delivery_label "12월 25일", never delivery_eta).
 */
export type SharedCard = { index: number; kind: string; score_text: string; rank?: number | null; top_percent?: number | null; rank_label?: string | null } & Record<string, unknown>;

/** Public result of a share link (GET /v1/public/shares/{token}), frozen when the link was made. */
export interface PublicShare {
  nickname: string;
  score_text: string;
  rank: number;
  tied: boolean;
  verdict: string;
  comment: string;
  /** Seoul date "YYYY-MM-DD"; the exact time is never sent to others. */
  eta_date: string;
  /** Exact simulated delivery time, frozen when the link was created. Older links may omit it. */
  eta?: string | null;
  participant_count?: number | null;
  stage: "PREVIEW" | "FINAL";
  archetype_name: string | null;
  top_percent: number | null;
  /** Only when the owner chose to include their line (include_quote). */
  quote: string | null;
  shared_at: string;
  /** Null with cards when the link has no deck the screen can draw (older links, results without roast text). */
  skin: "GIFT" | "COAL" | null;
  cards: SharedCard[] | null;
  url: string;
  image_url: string;
}

const SHARE_TOKEN = /^[A-Za-z0-9_-]{43}$/;

/** Server-side backend origin, the same variable next.config.ts proxies /v1 to. */
const backendOrigin = () => process.env.BACKEND_ORIGIN ?? "http://127.0.0.1:8080";

/**
 * Reads a share link on the server (page and metadata share one request through React cache). Null when the link is
 * malformed, revoked or missing; other failures throw so the page can say it could not load.
 */
export const getPublicShare = cache(async (token: string): Promise<PublicShare | null> => {
  if (!SHARE_TOKEN.test(token)) return null;
  const response = await fetch(`${backendOrigin()}/v1/public/shares/${token}`, { headers: { Accept: "application/json" } });
  if (response.status === 404) return null;
  if (!response.ok) throw new Error(`공유 결과를 불러오지 못했어요 (${response.status})`);
  return (await response.json()) as PublicShare;
});

/** "2026-12-25" → "2026년 12월 25일", as the backend share page and image print it. */
export function shareEtaLabel(date: string) {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(date);
  return match ? `${match[1]}년 ${Number(match[2])}월 ${Number(match[3])}일` : date;
}

/** Older links may carry the frozen population only in a card's rank label. */
export function publicRankLabel(share: PublicShare) {
  const saved = share.participant_count ?? Number(/참가자 ([\d,]+)명/.exec(share.cards?.[0]?.rank_label ?? "")?.[1]?.replaceAll(",", ""));
  const population = Number.isFinite(saved) && saved > 0 ? `참가자 ${saved.toLocaleString("ko-KR")}명 중 ` : "";
  return `${population}${share.tied ? "공동 " : ""}${share.rank}위`;
}

/** Link-preview title and description, the same text the backend share page puts in its Open Graph tags. */
export function shareMetaText(share: PublicShare) {
  const title = [`${share.nickname} · 산타컷 ${share.score_text}점`, share.archetype_name].filter(Boolean).join(" · ");
  const rank = publicRankLabel(share);
  return { title, description: `${rank} · 선물 도착 예정 ${share.eta ? formatDeliveryTime(share.eta) : shareEtaLabel(share.eta_date)} · ${share.verdict}` };
}
