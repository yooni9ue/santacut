import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import { type AxiosAdapter } from "axios";
import { afterEach, expect, test, vi } from "vitest";
import { api } from "@/lib/api";
import { PreviewProvider } from "./preview-context";
import { RegistrationScreen } from "./registration-screen";

vi.mock("next/navigation", () => ({ useRouter: () => ({ push: vi.fn() }) }));

const original = api.defaults.adapter;
afterEach(() => { api.defaults.adapter = original; });

test("a registered participant reads why the nickname is fixed and how to run the analysis again (#231)", async () => {
  api.defaults.adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {},
    data: config.url === "/me" ? { nickname: "루돌프인턴", regionCode: "11" } : [{ code: "11", name: "서울", selectable: true }] }));
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><PreviewProvider><RegistrationScreen /></PreviewProvider></QueryClientProvider>);
  const note = (await screen.findByText(/닉네임은 랭킹에서/)).textContent;
  expect(note).toContain("한 사람이 여러 이름으로 중복 등록되지 않도록 등록 후 바꿀 수 없어요");
  expect(note).toContain("“이 정보로 계속”을 눌러 같은 닉네임으로 파일을 다시 올리면 돼요");
  expect(note).toContain("총점은 닉네임과 관계없이 파일 내용으로만 정해져서 같은 파일이면 같은 점수가 나와요");
});
