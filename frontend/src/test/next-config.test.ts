import { afterEach, expect, test, vi } from "vitest";
import nextConfig from "../../next.config";

afterEach(() => vi.unstubAllEnvs());

function configure(vercel: boolean, origin?: string) {
  vi.stubEnv("VERCEL", vercel ? "1" : undefined);
  vi.stubEnv("BACKEND_ORIGIN", origin);
}

type Rewrite = { source: string; destination: string };
type Phased = { beforeFiles: Rewrite[]; afterFiles: Rewrite[]; fallback: Rewrite[] };
const rewrites = async () => (await nextConfig.rewrites!()) as Phased;

test("local preview proxies to the local backend by default", async () => {
  configure(false);
  expect((await rewrites()).afterFiles).toContainEqual({
    source: "/v1/:path*", destination: "http://127.0.0.1:8080/v1/:path*",
  });
});

test("Vercel proxies API and shares to the configured AWS HTTPS origin", async () => {
  configure(true, "https://api.example.com/");
  const { afterFiles, fallback } = await rewrites();
  expect(afterFiles).toContainEqual({ source: "/v1/:path*", destination: "https://api.example.com/v1/:path*" });
  expect(fallback).toEqual([{ source: "/s/:path*", destination: "https://api.example.com/s/:path*" }]);
});

test("the share page /s/{token} is the frontend route; only paths without a page (image.png, fonts) fall back to the backend", async () => {
  configure(false);
  const { beforeFiles, afterFiles } = await rewrites();
  expect([...beforeFiles, ...afterFiles].some(rewrite => rewrite.source.startsWith("/s/"))).toBe(false);
});

test("Vercel cannot silently fall back to localhost", async () => {
  configure(true);
  await expect(nextConfig.rewrites!()).rejects.toThrow("BACKEND_ORIGIN");
});

test.each([
  "http://api.example.com",
  "https://api.example.com/v1",
  "https://user:password@api.example.com",
  "https://api.example.com?token=example",
])("Vercel rejects an invalid backend origin: %s", async (origin) => {
  configure(true, origin);
  await expect(nextConfig.rewrites!()).rejects.toThrow();
});
