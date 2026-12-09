import { AxiosError, AxiosHeaders, type AxiosAdapter } from "axios";
import { afterEach, expect, test, vi } from "vitest";
import { api } from "./api";
import { getMyRecap, isRecapSettled, isReportSettled, RECAP_POLL_LIMIT, RECAP_POLL_MS, RECAP_REPORT_POLL_MS, RECAP_WAIT_CAP_MS, RECAP_WAIT_POLL_MS, recapRefetchInterval, waitForSettledRecap, type RecapResponse } from "./results";

const original = api.defaults.adapter;
afterEach(() => { api.defaults.adapter = original; });

const top = { width: 1080, height: 1920, score_text: "72.40", rank: null, top_percent: null };
const recap: RecapResponse = {
  assessment_id: "a", skin: "GIFT", score: 72.4, score_text: "72.40", share_text: "공유 문구", rank: null, top_percent: null, ranking_pending: true,
  cards: [{ ...top, index: 0, kind: "REASON", ordinal: 1, quote: null, chip_text: "'ㄱ?' 19번", label: "약속발사상", line: "판은 늘 여기서 열렸다.", dim_tag: null }],
};

test("recap skips unknown card kinds and keeps the rest of the deck", async () => {
  const cards = [{ ...top, index: 0, kind: "NUMBERS" }, { ...top, index: 1, kind: "STAT" }, ...recap.cards, { ...top, index: 3, kind: "FUTURE_CARD" }, { ...top, index: 4, kind: "PERSONA" }];
  api.defaults.adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: { ...recap, cards } }));
  expect((await getMyRecap())?.cards.map(card => card.kind)).toEqual(["NUMBERS", "STAT", "REASON", "PERSONA"]);
});

test("a deck with no drawable cards counts as no recap", async () => {
  api.defaults.adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: { ...recap, cards: [{ ...top, index: 0, kind: "FUTURE_CARD" }] } }));
  expect(await getMyRecap()).toBeNull();
  api.defaults.adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: { ...recap, cards: [] } }));
  expect(await getMyRecap()).toBeNull();
});

test("recap treats 404 as no deck, but does not swallow other failures", async () => {
  const config = { headers: new AxiosHeaders() };
  const fail = (status: number) => new AxiosError("failed", undefined, config, undefined, { status, statusText: "", headers: {}, data: {}, config });
  api.defaults.adapter = vi.fn<AxiosAdapter>().mockRejectedValue(fail(404));
  expect(await getMyRecap()).toBeNull();
  api.defaults.adapter = vi.fn<AxiosAdapter>().mockRejectedValue(fail(401));
  await expect(getMyRecap()).rejects.toThrow();
});

test("recap polls only while ranking is pending", () => {
  const state = (data: RecapResponse | null | undefined, dataUpdateCount = 1) => ({ status: "success" as const, data, dataUpdateCount });
  expect(recapRefetchInterval(state(recap))).toBe(RECAP_POLL_MS);
  expect(recapRefetchInterval(state({ ...recap, ranking_pending: false, rank: 3, top_percent: 1 }))).toBe(false);
  expect(recapRefetchInterval(state(null))).toBe(false);
  expect(recapRefetchInterval({ status: "pending", data: undefined, dataUpdateCount: 0 })).toBe(false);
});

test("the dance waits for the report: polls until the recap settles, then hands over the final recap", async () => {
  vi.useFakeTimers();
  try {
    const report = { title: "보고서", lead: "요약", sections: [] };
    const responses = [{ ...recap, report_pending: true }, { ...recap, report_pending: true }, { ...recap, report_pending: false, report }];
    const adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: responses.shift() }));
    api.defaults.adapter = adapter;
    const onDone = vi.fn();
    waitForSettledRecap(onDone);
    await vi.advanceTimersByTimeAsync(0);
    expect(adapter).toHaveBeenCalledTimes(1);
    expect(onDone).not.toHaveBeenCalled();
    await vi.advanceTimersByTimeAsync(RECAP_WAIT_POLL_MS);
    expect(onDone).not.toHaveBeenCalled();
    await vi.advanceTimersByTimeAsync(RECAP_WAIT_POLL_MS);
    expect(adapter).toHaveBeenCalledTimes(3);
    expect(onDone).toHaveBeenCalledTimes(1);
    expect(onDone.mock.calls[0][0]).toMatchObject({ report_pending: false, report });
    await vi.advanceTimersByTimeAsync(RECAP_WAIT_CAP_MS);
    expect(adapter).toHaveBeenCalledTimes(3);
    expect(onDone).toHaveBeenCalledTimes(1);
  } finally { vi.useRealTimers(); }
});

test("the dance gives up at the cap even when the report never lands or the recap keeps failing", async () => {
  vi.useFakeTimers();
  try {
    api.defaults.adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: { ...recap, recap_pending: true, report_pending: true } }));
    const pending = vi.fn();
    waitForSettledRecap(pending);
    await vi.advanceTimersByTimeAsync(RECAP_WAIT_CAP_MS - 1);
    expect(pending).not.toHaveBeenCalled();
    await vi.advanceTimersByTimeAsync(1);
    expect(pending).toHaveBeenCalledTimes(1);
    expect(pending.mock.calls[0][0]).toMatchObject({ recap_pending: true });

    const config = { headers: new AxiosHeaders() };
    api.defaults.adapter = vi.fn<AxiosAdapter>().mockRejectedValue(new AxiosError("failed", undefined, config, undefined, { status: 503, statusText: "", headers: {}, data: {}, config }));
    const failing = vi.fn();
    waitForSettledRecap(failing);
    await vi.advanceTimersByTimeAsync(RECAP_WAIT_CAP_MS - 1);
    expect(failing).not.toHaveBeenCalled();
    await vi.advanceTimersByTimeAsync(1);
    expect(failing).toHaveBeenCalledWith(undefined);
  } finally { vi.useRealTimers(); }
});

test("no recap at all counts as settled, so the dance does not wait for nothing", async () => {
  const config = { headers: new AxiosHeaders() };
  api.defaults.adapter = vi.fn<AxiosAdapter>().mockRejectedValue(new AxiosError("failed", undefined, config, undefined, { status: 404, statusText: "", headers: {}, data: {}, config }));
  const onDone = vi.fn();
  waitForSettledRecap(onDone);
  await vi.waitFor(() => expect(onDone).toHaveBeenCalledWith(null));
  expect(isRecapSettled({ ...recap, report_pending: true })).toBe(false);
  expect(isRecapSettled({ ...recap, ranking_pending: true })).toBe(true);
});

test("the dance keeps waiting while the report's lead part is visible but later sections are pending, and leaves once it is done", async () => {
  vi.useFakeTimers();
  try {
    const lead = { title: "보고서", lead: "요약", sections: [{ key: "ruling", heading: "1. 산타의 판결", paragraphs: ["판결"], quotes: [] }] };
    const report = { ...lead, sections: [...lead.sections, { key: "nice", heading: "2. 착한 짓 장부", paragraphs: ["장부"], quotes: [] }] };
    const responses = [
      { ...recap, report_pending: true, report: null },
      { ...recap, report_pending: true, report: lead, report_sections_pending: ["nice"] },
      { ...recap, report_pending: false, report, report_sections_pending: [] },
    ];
    const adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: responses.shift() }));
    api.defaults.adapter = adapter;
    const onDone = vi.fn();
    waitForSettledRecap(onDone);
    await vi.advanceTimersByTimeAsync(0);
    await vi.advanceTimersByTimeAsync(RECAP_WAIT_POLL_MS);
    expect(adapter).toHaveBeenCalledTimes(2);
    expect(onDone).not.toHaveBeenCalled();
    await vi.advanceTimersByTimeAsync(RECAP_WAIT_POLL_MS);
    expect(adapter).toHaveBeenCalledTimes(3);
    expect(onDone).toHaveBeenCalledTimes(1);
    expect(onDone.mock.calls[0][0]).toMatchObject({ report_pending: false, report });
  } finally { vi.useRealTimers(); }
});

test("the result page opens only once the card text and the whole report are written or will not come", () => {
  const report = { title: "보고서", lead: "", sections: [] };
  expect(isRecapSettled(null)).toBe(true);
  expect(isRecapSettled({ ...recap, report_pending: true, report: null })).toBe(false);
  expect(isRecapSettled({ ...recap, report_pending: true, report })).toBe(false);
  expect(isRecapSettled({ ...recap, recap_pending: true, report_pending: true, report })).toBe(false);
  expect(isRecapSettled({ ...recap, recap_pending: true, report_pending: false, report })).toBe(false);
  expect(isRecapSettled({ ...recap, report_pending: false, report })).toBe(true);
  expect(isRecapSettled({ ...recap, report_pending: false, report: null })).toBe(true);
});

class Stream extends EventTarget {
  static instance: Stream;
  close = vi.fn();
  constructor(public url: string, public options: EventSourceInit) { super(); Stream.instance = this; }
}
const sendRecap = (data: unknown) => Stream.instance.dispatchEvent(new MessageEvent("recap", { data: JSON.stringify(data) }));

test("the dance listens to the recap stream and leaves only on the event that settles the recap, without polling", async () => {
  vi.stubGlobal("EventSource", Stream);
  try {
    const adapter = vi.fn<AxiosAdapter>();
    api.defaults.adapter = adapter;
    const onDone = vi.fn();
    waitForSettledRecap(onDone);
    expect(Stream.instance.url).toBe("/v1/me/recap/events");
    sendRecap({ ...recap, recap_pending: true, report_pending: true, report: null });
    expect(onDone).not.toHaveBeenCalled();
    const report = { title: "보고서", lead: "요약", sections: [] };
    sendRecap({ ...recap, recap_pending: true, report_pending: true, report });
    sendRecap({ ...recap, recap_pending: false, report_pending: true, report });
    expect(onDone).not.toHaveBeenCalled();
    expect(Stream.instance.close).not.toHaveBeenCalled();
    sendRecap({ ...recap, recap_pending: false, report_pending: false, report });
    expect(onDone).toHaveBeenCalledTimes(1);
    expect(onDone.mock.calls[0][0]).toMatchObject({ recap_pending: false, report_pending: false, report });
    expect(Stream.instance.close).toHaveBeenCalledTimes(1);
    expect(adapter).not.toHaveBeenCalled();
  } finally { vi.unstubAllGlobals(); }
});

test("the dance falls back to polling when the recap stream drops", async () => {
  vi.stubGlobal("EventSource", Stream);
  try {
    const adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: { ...recap, report_pending: false } }));
    api.defaults.adapter = adapter;
    const onDone = vi.fn();
    waitForSettledRecap(onDone);
    Stream.instance.dispatchEvent(new Event("error"));
    await vi.waitFor(() => expect(onDone).toHaveBeenCalledTimes(1));
    expect(adapter).toHaveBeenCalledTimes(1);
  } finally { vi.unstubAllGlobals(); }
});

test("recap polls faster while the report is being written", () => {
  expect(recapRefetchInterval({ status: "success", data: { ...recap, report_pending: true }, dataUpdateCount: 1 })).toBe(RECAP_REPORT_POLL_MS);
  expect(RECAP_REPORT_POLL_MS).toBeLessThan(RECAP_POLL_MS);
});

test("recap polling stops on errors even with stale pending data, and after the poll cap", () => {
  expect(recapRefetchInterval({ status: "error", data: recap, dataUpdateCount: 2 })).toBe(false);
  expect(recapRefetchInterval({ status: "success", data: recap, dataUpdateCount: RECAP_POLL_LIMIT - 1 })).toBe(RECAP_POLL_MS);
  expect(recapRefetchInterval({ status: "success", data: recap, dataUpdateCount: RECAP_POLL_LIMIT })).toBe(false);
});

test("the dance leaves once the whole report is written even if the card text is still being written", async () => {
  vi.useFakeTimers();
  try {
    const report = { title: "보고서", lead: "요약", sections: [] };
    const responses = [{ ...recap, recap_pending: true, report_pending: true, report: null }, { ...recap, recap_pending: true, report_pending: false, report }];
    const adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: responses.shift() }));
    api.defaults.adapter = adapter;
    const onDone = vi.fn();
    waitForSettledRecap(onDone);
    await vi.advanceTimersByTimeAsync(0);
    expect(onDone).not.toHaveBeenCalled();
    await vi.advanceTimersByTimeAsync(RECAP_WAIT_POLL_MS);
    expect(onDone).toHaveBeenCalledTimes(1);
    expect(onDone.mock.calls[0][0]).toMatchObject({ recap_pending: true, report_pending: false, report });
    expect(isReportSettled(null)).toBe(true);
    expect(isReportSettled({ ...recap, recap_pending: true, report_pending: true })).toBe(false);
    expect(isReportSettled({ ...recap, recap_pending: true, report_pending: false })).toBe(true);
  } finally { vi.useRealTimers(); }
});
