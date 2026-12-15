import { AxiosError, AxiosHeaders, type AxiosAdapter } from "axios";
import { afterEach, expect, test, vi } from "vitest";
import { api } from "./api";
import { getMyRecap, isRecapSettled, RECAP_POLL_LIMIT, RECAP_POLL_MS, RECAP_REPORT_POLL_MS, RECAP_WAIT_CAP_MS, RECAP_WAIT_POLL_MS, recapRefetchInterval, waitForSettledRecap, watchRecap, type RecapCard, type RecapResponse } from "./results";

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

test("the recap stream closes once the card text is written and no report is pending (report off by default since 2026-12-14)", () => {
  const report = { title: "보고서", lead: "", sections: [] };
  expect(isRecapSettled(null)).toBe(true);
  expect(isRecapSettled({ ...recap, recap_pending: true, report_pending: false, report: null })).toBe(false);
  expect(isRecapSettled({ ...recap, recap_pending: false, report_pending: false, report: null })).toBe(true);
  expect(isRecapSettled({ ...recap, ranking_pending: true })).toBe(true);
  // An older result written with the report switch on still waits for its report.
  expect(isRecapSettled({ ...recap, report_pending: true, report })).toBe(false);
});

class Stream extends EventTarget {
  static instance: Stream;
  close = vi.fn();
  constructor(public url: string, public options: EventSourceInit) { super(); Stream.instance = this; }
}
const sendRecap = (data: unknown) => Stream.instance.dispatchEvent(new MessageEvent("recap", { data: JSON.stringify(data) }));

test("the recap stream passes every recap on and closes itself on the one that settles the deck", () => {
  vi.stubGlobal("EventSource", Stream);
  try {
    const onRecap = vi.fn();
    const onDisconnect = vi.fn();
    watchRecap(onRecap, onDisconnect);
    expect(Stream.instance.url).toBe("/v1/me/recap/events");
    sendRecap({ ...recap, recap_pending: true, report_pending: false, report: null });
    expect(Stream.instance.close).not.toHaveBeenCalled();
    sendRecap({ ...recap, recap_pending: false, report_pending: false, report: null });
    expect(onRecap).toHaveBeenCalledTimes(2);
    expect(onRecap.mock.calls[1][0]).toMatchObject({ recap_pending: false, report_pending: false });
    expect(Stream.instance.close).toHaveBeenCalledTimes(1);
    expect(onDisconnect).not.toHaveBeenCalled();
  } finally { vi.unstubAllGlobals(); }
});

test("the recap stream reports a drop once so the caller can fall back to polling", () => {
  vi.stubGlobal("EventSource", Stream);
  try {
    const onDisconnect = vi.fn();
    watchRecap(vi.fn(), onDisconnect);
    Stream.instance.dispatchEvent(new Event("error"));
    Stream.instance.dispatchEvent(new Event("error"));
    expect(onDisconnect).toHaveBeenCalledTimes(1);
    expect(Stream.instance.close).toHaveBeenCalledTimes(1);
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

test("the dance waits until the card text is written, then hands over that recap once (recap deck design F8)", async () => {
  vi.useFakeTimers();
  try {
    const responses = [{ ...recap, recap_pending: true }, { ...recap, recap_pending: true }, { ...recap, recap_pending: false }];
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
    expect(onDone.mock.calls[0][0]).toMatchObject({ recap_pending: false });
    await vi.advanceTimersByTimeAsync(RECAP_WAIT_CAP_MS);
    expect(adapter).toHaveBeenCalledTimes(3);
  } finally { vi.useRealTimers(); }
});

test("the dance gives up at the cap when the cards never land or the recap keeps failing, and does not wait for no recap", async () => {
  vi.useFakeTimers();
  try {
    api.defaults.adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: { ...recap, recap_pending: true } }));
    const pending = vi.fn();
    waitForSettledRecap(pending);
    await vi.advanceTimersByTimeAsync(RECAP_WAIT_CAP_MS - 1);
    expect(pending).not.toHaveBeenCalled();
    await vi.advanceTimersByTimeAsync(1);
    expect(pending.mock.calls[0][0]).toMatchObject({ recap_pending: true });
    const config = { headers: new AxiosHeaders() };
    const fail = (status: number) => new AxiosError("failed", undefined, config, undefined, { status, statusText: "", headers: {}, data: {}, config });
    api.defaults.adapter = vi.fn<AxiosAdapter>().mockRejectedValue(fail(503));
    const failing = vi.fn();
    waitForSettledRecap(failing);
    await vi.advanceTimersByTimeAsync(RECAP_WAIT_CAP_MS);
    expect(failing).toHaveBeenCalledWith(undefined);
    api.defaults.adapter = vi.fn<AxiosAdapter>().mockRejectedValue(fail(404));
    const none = vi.fn();
    waitForSettledRecap(none);
    await vi.advanceTimersByTimeAsync(0);
    expect(none).toHaveBeenCalledWith(null);
  } finally { vi.useRealTimers(); }
});

test("a summary card saved before deed slots gets them from the deck's first good and naughty cards; null and present slots stay", async () => {
  const conclusion = { ...top, index: 2, kind: "CONCLUSION", verdict: "착한 아이", passed: true, grade: "g", grade_code: "SCRAPED_THROUGH", band_tag: "t", band_position: 2, title: "t", archetype_code: "a", archetype_name: "a",
    type_percent: null, hero_quote: null, hero_chip_text: null, final_line: "f", cut_distance: "+1", friend_call: "c" } as RecapCard;
  const cut = { ...top, index: 1, kind: "CUT", ordinal: 1, quote: "말", chip_text: "", label: "물음표장인상", line: null, dim_tag: null } as RecapCard;
  const load = async (cards: RecapCard[]) => {
    api.defaults.adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: { ...recap, cards } }));
    return (await getMyRecap())!.cards.find(card => card.kind === "CONCLUSION") as Extract<RecapCard, { kind: "CONCLUSION" }>;
  };
  const legacy = await load([recap.cards[0], cut, conclusion]);
  expect(legacy.best_nice).toEqual({ label: "약속발사상", quote: null, chip_text: "'ㄱ?' 19번" });
  expect(legacy.worst_naughty).toEqual({ label: "물음표장인상", quote: "말", chip_text: null });
  expect((await load([recap.cards[0], conclusion])).worst_naughty).toBeNull();
  const fromServer = await load([recap.cards[0], cut, { ...conclusion, best_nice: null, worst_naughty: { label: "서버", quote: null, chip_text: "3번" } } as RecapCard]);
  expect(fromServer.best_nice).toBeNull();
  expect(fromServer.worst_naughty).toEqual({ label: "서버", quote: null, chip_text: "3번" });
});
