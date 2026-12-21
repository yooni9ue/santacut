"use client";

import Script from "next/script";
import { usePathname } from "next/navigation";
import { useEffect, useRef, useSyncExternalStore } from "react";
import { ADS_COHORT_EVENT, adsenseClient, adsenseSlot, readAdsCohort } from "@/lib/adsense";
import "./adsense-slot.css";

declare global {
  interface Window { adsbygoogle?: Record<string, unknown>[] }
}

/** Only use on the three text pages and the live ranking list. */
export function AdsenseSlot() {
  const pathname = usePathname();
  const enabled = useSyncExternalStore(subscribe, adsEnabled, () => false);

  if (!enabled || !adsenseClient || !adsenseSlot) return null;
  return <AdUnit key={pathname} client={adsenseClient} slot={adsenseSlot} />;
}

function subscribe(onChange: () => void) {
  window.addEventListener(ADS_COHORT_EVENT, onChange);
  window.addEventListener("storage", onChange);
  return () => {
    window.removeEventListener(ADS_COHORT_EVENT, onChange);
    window.removeEventListener("storage", onChange);
  };
}
function adsEnabled() { return Boolean(adsenseClient && adsenseSlot && readAdsCohort() === "ads_on"); }

function AdUnit({ client, slot }: { client: string; slot: string }) {
  const pushed = useRef(false);

  useEffect(() => {
    if (pushed.current) return;
    pushed.current = true;
    (window.adsbygoogle = window.adsbygoogle || []).push({});
  }, []);

  return <aside className="adsense-slot" aria-label="광고">
    <span className="adsense-label">광고</span>
    <ins className="adsbygoogle" style={{ display: "block" }} data-ad-client={client} data-ad-slot={slot} data-ad-format="auto" data-full-width-responsive="true" />
    <Script id="adsense-loader" src={`https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js?client=${client}`} strategy="lazyOnload" crossOrigin="anonymous" />
  </aside>;
}
