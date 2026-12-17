/** Public site facts shared by the policy pages, robots.txt and sitemap.xml. */
export const SITE_URL = "https://santacut.me";

/** Service contact address shown on /privacy, /terms and /faq. Replace before release. */
export const SITE_CONTACT_EMAIL = "__CONTACT_EMAIL__";

/** Text pages linked from every footer and listed in sitemap.xml. */
export const SITE_PAGES = [
  { href: "/about", label: "산타컷 소개" },
  { href: "/guide", label: "사용 안내" },
  { href: "/faq", label: "자주 묻는 질문" },
  { href: "/terms", label: "이용약관" },
  { href: "/privacy", label: "개인정보 처리방침" },
] as const;

/** Design-sample routes kept out of search engines. */
export const HIDDEN_ROUTES = ["/classic", "/original", "/post-office"] as const;
