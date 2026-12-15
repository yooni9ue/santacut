import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import { PreviewProvider } from "./preview-context";
import { AnalysisScreen } from "./screens";

const { replace, getMyRecap } = vi.hoisted(() => ({ replace: vi.fn(), getMyRecap: vi.fn() }));
vi.mock("next/navigation", () => ({ useRouter: () => ({ push: vi.fn(), replace }), usePathname: () => "/analysis", useSearchParams: () => new URLSearchParams() }));
vi.mock("@/lib/analyses", async importOriginal => ({
  ...await importOriginal<typeof import("@/lib/analyses")>(),
  getLatestAnalysis: async () => ({ id: "job-1", status: "SUCCEEDED", error_code: null, assessment_id: "a1", created_at: "2026-12-15T00:00:00Z", finished_at: null }),
}));
vi.mock("./santa-dance", () => ({ SantaDance: () => null }));
// The card writer is still going (recap_pending) in this test; the wait screen must not wait for it.
vi.mock("@/lib/results", async importOriginal => ({ ...await importOriginal<typeof import("@/lib/results")>(), getMyRecap }));

test("the wait screen goes to the result page as soon as the deck is saved, without waiting for card text (2026-12-15)", async () => {
  getMyRecap.mockResolvedValue({ recap_pending: true });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><PreviewProvider><AnalysisScreen /></PreviewProvider></QueryClientProvider>);
  await waitFor(() => expect(replace).toHaveBeenCalledWith("/result"));
  expect(getMyRecap).not.toHaveBeenCalled();
  expect(screen.queryByText("산타가 카드를 쓰는 중.")).toBeNull();
  expect(screen.queryByRole("link", { name: /먼저 결과 보기/ })).toBeNull();
  expect(screen.getByRole("link", { name: /내 결과 보기/ })).toHaveAttribute("href", "/result");
});
