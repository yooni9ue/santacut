import type { MetadataRoute } from "next";
import { HIDDEN_ROUTES, SITE_URL } from "@/lib/site";

export default function robots(): MetadataRoute.Robots {
  return {
    rules: { userAgent: "*", allow: "/", disallow: [...HIDDEN_ROUTES] },
    sitemap: `${SITE_URL}/sitemap.xml`,
  };
}
