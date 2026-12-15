import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, render, screen } from "@testing-library/react";
import { afterEach, expect, test, vi } from "vitest";
import { PreviewProvider } from "./preview-context";
import { AnalysisScreen, WRITING_SKIP_MS } from "./screens";

vi.mock("next/navigation", () => ({ useRouter: () => ({ push: vi.fn(), replace: vi.fn() }), usePathname: () => "/analysis", useSearchParams: () => new URLSearchParams() }));
vi.mock("@/lib/analyses", async importOriginal => ({
  ...await importOriginal<typeof import("@/lib/analyses")>(),
  getLatestAnalysis: async () => ({ id: "job-1", status: "SUCCEEDED", error_code: null, assessment_id: "a1", created_at: "2026-12-15T00:00:00Z", finished_at: null }),
}));
// The card writer never finishes in this test, so the wait screen keeps waiting on card text.
vi.mock("./santa-dance", () => ({ SantaDance: () => null }));
vi.mock("@/lib/results", async importOriginal => ({ ...await importOriginal<typeof import("@/lib/results")>(), waitForSettledRecap: () => () => {} }));

afterEach(() => { vi.useRealTimers(); });

test("while cards are still being written, the wait screen offers the result page after 25 seconds", async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><PreviewProvider><AnalysisScreen /></PreviewProvider></QueryClientProvider>);
  expect(await screen.findByRole("heading", { name: "산타가 카드를 쓰는 중." })).toBeInTheDocument();
  expect(screen.queryByRole("link", { name: /먼저 결과 보기/ })).toBeNull();
  await act(() => vi.advanceTimersByTimeAsync(WRITING_SKIP_MS - 1_000));
  expect(screen.queryByRole("link", { name: /먼저 결과 보기/ })).toBeNull();
  await act(() => vi.advanceTimersByTimeAsync(1_000));
  expect(screen.getByRole("link", { name: /먼저 결과 보기/ })).toHaveAttribute("href", "/result");
});
