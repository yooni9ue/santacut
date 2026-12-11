import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, within } from "@testing-library/react";
import { type AxiosAdapter } from "axios";
import { afterEach, expect, test, vi } from "vitest";
import { api } from "@/lib/api";
import { PreviewProvider } from "./preview-context";
import { RankingScreen } from "./screens";

vi.mock("next/navigation", () => ({ useRouter: () => ({ push: vi.fn() }), usePathname: () => "/ranking", useSearchParams: () => new URLSearchParams() }));

const original = api.defaults.adapter;
afterEach(() => { api.defaults.adapter = original; });

const responses: Record<string, unknown> = {
  "/me": { id: "p1", nickname: "현시기1", regionCode: "11" },
  "/me/result": { score_hundredths: 7063, verdict: "착한 아이", comment: "", rank: 2, tied: false, eta: null, delivery_sequence: null, computed_at: null, ranking_pending: false },
  "/rankings": { rows: [{ rank: 1, tied: false, nickname: "seohee", score_hundredths: 8583 }, { rank: 2, tied: false, nickname: "현시기1", score_hundredths: 7063 }], next_cursor: null, participant_count: 2, computed_at: null },
};

test("my rank card shows the server nickname even when this tab never stored one (#232)", async () => {
  api.defaults.adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: responses[config.url ?? ""] }));
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><PreviewProvider><RankingScreen /></PreviewProvider></QueryClientProvider>);
  const mine = await screen.findByRole("region", { name: "나의 순위" });
  expect(await within(mine).findByText("현시기1")).toBeInTheDocument();
  expect(mine.textContent).not.toContain("참가자");
});
