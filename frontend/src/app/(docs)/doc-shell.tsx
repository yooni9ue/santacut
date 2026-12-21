import Link from "next/link";
import { LogoStar } from "@/components/logo-star";
import { SiteLinks } from "@/components/site-footer";
import { AdsenseSlot } from "@/components/adsense-slot";

/** Server-rendered frame for the text pages: home-style header, readable body, footer links. */
export function DocShell({ kicker, title, intro, updated, adSlot = false, children }: {
  kicker: string;
  title: string;
  intro?: React.ReactNode;
  updated?: string;
  adSlot?: boolean;
  children: React.ReactNode;
}) {
  return <div className="toon-app doc-app">
    <header className="toon-header"><Link href="/" className="toon-logo" aria-label="산타컷 홈">산타<span>컷</span><i><LogoStar /></i></Link><span className="toon-season">CHRISTMAS, 2026</span><Link href="/start" className="toon-version">심사 시작 ↗</Link></header>
    <main className="doc-content">
      <p className="doc-kicker">{kicker}</p>
      <h1>{title}</h1>
      {intro && <p className="doc-intro">{intro}</p>}
      {updated && <p className="doc-updated">{updated}</p>}
      {children}
      {adSlot && <AdsenseSlot />}
    </main>
    <footer className="toon-footer"><strong>산타컷 <LogoStar /></strong><p>오락용 AI 해석과 배송 시뮬레이션입니다.<br />실제 선물은 배송되지 않습니다.</p><SiteLinks /><span>© 2026 SANTA CUT</span></footer>
  </div>;
}
