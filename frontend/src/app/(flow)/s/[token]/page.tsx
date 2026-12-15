import type { Metadata } from "next";
import { Suspense } from "react";
import { FlowFrame } from "@/components/flow/frame";
import { SharedResultMissing, SharedResultScreen, SharedResultUnavailable } from "@/components/flow/shared-result-screen";
import { getPublicShare, shareMetaText } from "@/lib/shared-result";

type Props = { params: Promise<{ token: string }> };

/**
 * Link previews (KakaoTalk, iMessage, X …) read these tags: the same title, description and 1200×630 image (/s/{token}/image.png,
 * still drawn by the backend) as the backend share page. Shared results are not indexed.
 */
export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { token } = await params;
  const share = await getPublicShare(token).catch(() => null);
  if (!share) return { title: "더 이상 볼 수 없는 결과 · 산타컷", robots: { index: false, follow: false } };
  const { title, description } = shareMetaText(share);
  return {
    title,
    description,
    robots: { index: false, follow: false },
    openGraph: { type: "website", title, description, url: share.url, images: [{ url: share.image_url, width: 1200, height: 630 }] },
    twitter: { card: "summary_large_image", title, description, images: [share.image_url] },
  };
}

async function SharedResult({ params }: Props) {
  const { token } = await params;
  // undefined: the backend could not be reached; null: the link is revoked, missing or malformed.
  const share = await getPublicShare(token).catch(() => undefined);
  if (share === undefined) return <SharedResultUnavailable />;
  return share ? <SharedResultScreen share={share} /> : <SharedResultMissing />;
}

/** Public share page: a friend's frozen result drawn with the result page's own components. */
export default function Page({ params }: Props) {
  return <Suspense fallback={<FlowFrame back="/" live title={<>결과를<br />여는 중.</>} description="친구가 공유한 산타의 판정을 불러오고 있어요."><span /></FlowFrame>}>
    <SharedResult params={params} />
  </Suspense>;
}
