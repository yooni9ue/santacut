import Link from "next/link";
import { SITE_PAGES } from "@/lib/site";

/** Footer links to the text and policy pages. Styled by the surrounding footer (toon-footer nav, flow-site-links). */
export function SiteLinks({ className }: { className?: string }) {
  return <nav className={className} aria-label="산타컷 안내">
    {SITE_PAGES.map(page => <Link key={page.href} href={page.href}>{page.href === "/privacy" ? <strong>{page.label}</strong> : page.label}</Link>)}
  </nav>;
}
