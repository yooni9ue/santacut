import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, renderHook } from "@testing-library/react";
import type { ReactNode } from "react";
import { afterEach, expect, test, vi } from "vitest";
import type { RecapResponse } from "./results";
import { useRecapStream } from "./use-recap-stream";

class Stream extends EventTarget {
  static instances: Stream[] = [];
  close = vi.fn();
  constructor(public url: string, public options: EventSourceInit) { super(); Stream.instances.push(this); }
}
afterEach(() => { vi.unstubAllGlobals(); Stream.instances = []; });

const card = { index: 0, score_text: "72.40", width: 1080, height: 1920, rank: null, kind: "REASON", ordinal: 1, quote: null, chip_text: "칩", label: "상", line: "줄", dim_tag: null };
// Wire-shaped events: the stream may carry card kinds this build does not know.
const recap = (fields: Record<string, unknown>) => ({ assessment_id: "a", skin: "GIFT", score: 72.4, score_text: "72.40", share_text: "공유", rank: null, top_percent: null, ranking_pending: true, cards: [card], ...fields });

function renderStream(enabled = true) {
  const client = new QueryClient();
  const wrapper = ({ children }: { children: ReactNode }) => <QueryClientProvider client={client}>{children}</QueryClientProvider>;
  return { client, ...renderHook(() => useRecapStream(enabled), { wrapper }) };
}
const send = (stream: Stream, data: unknown) => act(() => { stream.dispatchEvent(new MessageEvent("recap", { data: JSON.stringify(data) })); });

test("each recap event lands in the recap cache, and the stream closes itself once the recap is settled", () => {
  vi.stubGlobal("EventSource", Stream);
  const { client, result } = renderStream();
  const [stream] = Stream.instances;
  expect(stream.url).toBe("/v1/me/recap/events");
  expect(stream.options).toEqual({ withCredentials: true });
  expect(result.current).toBe(true);

  send(stream, recap({ recap_pending: true, report_pending: true }));
  expect(client.getQueryData<RecapResponse>(["me", "recap"])).toMatchObject({ recap_pending: true });
  expect(result.current).toBe(true);

  // A partly written report keeps the stream open: the page waits for the whole report.
  send(stream, recap({ recap_pending: false, report_pending: true, report: { title: "보고서", lead: "", sections: [] }, report_sections_pending: ["nice"] }));
  expect(client.getQueryData<RecapResponse>(["me", "recap"])).toMatchObject({ report_pending: true });
  expect(stream.close).not.toHaveBeenCalled();
  expect(result.current).toBe(true);

  send(stream, recap({ recap_pending: false, report_pending: false, cards: [card, { ...card, index: 1, kind: "FUTURE_CARD" }] }));
  expect(client.getQueryData<RecapResponse>(["me", "recap"])).toMatchObject({ recap_pending: false, report_pending: false });
  expect(client.getQueryData<RecapResponse>(["me", "recap"])?.cards).toHaveLength(1);
  expect(stream.close).toHaveBeenCalledTimes(1);
  expect(result.current).toBe(false);
});

test("a dropped stream or no EventSource hands over to polling", () => {
  vi.stubGlobal("EventSource", Stream);
  const dropped = renderStream();
  act(() => { Stream.instances[0].dispatchEvent(new Event("error")); });
  expect(Stream.instances[0].close).toHaveBeenCalledTimes(1);
  expect(dropped.result.current).toBe(false);

  vi.stubGlobal("EventSource", undefined);
  expect(renderStream().result.current).toBe(false);
});

test("a disabled stream does not connect and reports no live stream", () => {
  vi.stubGlobal("EventSource", Stream);
  expect(renderStream(false).result.current).toBe(false);
  expect(Stream.instances).toHaveLength(0);
});
