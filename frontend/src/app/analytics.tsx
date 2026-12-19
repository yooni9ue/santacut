"use client";

import Script from "next/script";
import { usePathname, useSearchParams } from "next/navigation";
import { useEffect } from "react";
import { getAdsCohort } from "@/lib/adsense";

declare global { interface Window { dataLayer: unknown[]; gtag?: (...args: unknown[]) => void } }

const measurementId = process.env.NEXT_PUBLIC_GA_MEASUREMENT_ID;

export function GoogleAnalytics() {
  const pathname = usePathname();
  const searchParams = useSearchParams();
  useEffect(() => {
    if (!measurementId || !window.gtag) return;
    window.gtag("config", measurementId, {
      page_path: `${pathname}${searchParams?.toString() ? `?${searchParams}` : ""}`,
      ads_cohort: getAdsCohort(),
    });
  }, [pathname, searchParams]);
  if (!measurementId) return null;
  return <><Script src={`https://www.googletagmanager.com/gtag/js?id=${measurementId}`} strategy="afterInteractive" /><Script id="google-analytics" strategy="afterInteractive">{`window.dataLayer=window.dataLayer||[];function gtag(){dataLayer.push(arguments);}window.gtag=gtag;gtag('js',new Date());gtag('config','${measurementId}',{send_page_view:false});`}</Script></>;
}
