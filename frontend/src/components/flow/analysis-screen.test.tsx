import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { PreviewProvider } from "./preview-context";
import { AnalysisScreen } from "./screens";

const { replace, getMyRecap } = vi.hoisted(() => ({ replace: vi.fn(), getMyRecap: vi.fn() }));
vi.mock("next/navigation", () => ({ useRouter: () => ({ push: vi.fn(), replace }), usePathname: () => "/analysis", useSearchParams: () => new URLSearchParams() }));
vi.mock("@/lib/analyses", async importOriginal => ({
  ...await importOriginal<typeof import("@/lib/analyses")>(),
  getLatestAnalysis: async () => ({ id: "job-1", status: "SUCCEEDED", error_code: null, assessment_id: "a1", created_at: "2026-12-15T00:00:00Z", finished_at: null }),
}));
vi.mock("./santa-dance", () => ({ SantaDance: () => null }));
vi.mock("@/lib/results", async importOriginal => ({ ...await importOriginal<typeof import("@/lib/results")>(), getMyRecap }));
// No recap stream in jsdom tests: the screen takes the recap polling path.
vi.mock("@/lib/use-recap-stream", () => ({ useRecapStream: () => false }));

function renderScreen() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><PreviewProvider><AnalysisScreen /></PreviewProvider></QueryClientProvider>);
}

beforeEach(() => { replace.mockReset(); getMyRecap.mockReset(); });

test("the wait screen stays until Santa has written the deck, then goes to the result page (owner request 2026-12-18)", async () => {
  getMyRecap.mockResolvedValue({ recap_pending: true, ranking_pending: true });
  renderScreen();
  expect(await screen.findByRole("heading", { name: "산타가 착한 짓·나쁜 짓을 정리하는 중." })).toBeVisible();
  expect(getMyRecap).toHaveBeenCalled();
  expect(replace).not.toHaveBeenCalled();
  expect(screen.queryByRole("link", { name: /내 결과 보기/ })).toBeNull();
});

test("the wait screen goes to the result page once the deck is written", async () => {
  getMyRecap.mockResolvedValue({ recap_pending: false, ranking_pending: false });
  renderScreen();
  await waitFor(() => expect(replace).toHaveBeenCalledWith("/result"));
  expect(screen.getByRole("link", { name: /내 결과 보기/ })).toHaveAttribute("href", "/result");
});

test("a recap error does not trap the visitor on the wait screen", async () => {
  getMyRecap.mockRejectedValue(new Error("down"));
  renderScreen();
  await waitFor(() => expect(replace).toHaveBeenCalledWith("/result"));
});
