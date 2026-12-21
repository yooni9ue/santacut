import { AxiosError, AxiosHeaders, type AxiosAdapter } from "axios";
import { afterEach, expect, test, vi } from "vitest";
import { api } from "./api";
import { getMyRecap, isRecapSettled, isRecapWaitOver, RECAP_POLL_LIMIT, RECAP_POLL_MS, RECAP_REPORT_POLL_MS, recapRefetchInterval, watchRecap, type RecapCard, type RecapResponse } from "./results";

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

test("TOP 3 lists on the summary card: the server's lists win, else the deck's first three deeds per side, else the summary slot", async () => {
  const conclusion = { ...top, index: 9, kind: "CONCLUSION", verdict: "착한 아이", passed: true, grade: "g", grade_code: "SCRAPED_THROUGH", band_tag: "t", band_position: 2, title: "t", archetype_code: "a", archetype_name: "a",
    type_percent: null, hero_quote: null, hero_chip_text: null, final_line: "f", cut_distance: "+1", friend_call: "c" } as RecapCard;
  // Eight deed cards (4 good, 4 naughty); KEEP is good and an explicit side wins over the kind.
  const deed = (index: number, kind: string, label: string, side?: string) => ({ ...top, index, kind, ordinal: index, quote: null, chip_text: `${label} 칩`, label, line: null, dim_tag: null, side }) as RecapCard;
  const deeds = [deed(0, "REASON", "착1"), deed(1, "KEEP", "착2"), deed(2, "CUT", "나1"), deed(3, "REASON", "착3"), deed(4, "CUT", "나2"), deed(5, "REASON", "착4"), deed(6, "CUT", "나3"), deed(7, "REASON", "나4", "NAUGHTY")];
  const load = async (cards: RecapCard[]) => {
    api.defaults.adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: { ...recap, cards } }));
    return (await getMyRecap())!.cards.find(card => card.kind === "CONCLUSION") as Extract<RecapCard, { kind: "CONCLUSION" }>;
  };
  const fromDeck = await load([...deeds, conclusion]);
  expect(fromDeck.top_nice?.map(slot => slot.label)).toEqual(["착1", "착2", "착3"]);
  expect(fromDeck.top_naughty?.map(slot => slot.label)).toEqual(["나1", "나2", "나3"]);
  expect(fromDeck.top_nice?.[0]).toEqual({ label: "착1", quote: null, chip_text: "착1 칩" });
  const server = { label: "서버", quote: "말", chip_text: null };
  const fromServer = await load([...deeds, { ...conclusion, top_nice: [server, server, server, server], top_naughty: [] } as RecapCard]);
  expect(fromServer.top_nice).toEqual([server, server, server]);
  expect(fromServer.top_naughty).toEqual([]);
  const slotOnly = await load([{ ...conclusion, best_nice: server, worst_naughty: null } as RecapCard]);
  expect(slotOnly.top_nice).toEqual([server]);
  expect(slotOnly.top_naughty).toEqual([]);
});

test("the wait screen waits for the deck text, but not past an error or the recap poll cap", () => {
  const pending = { recap_pending: true, ranking_pending: true } as RecapResponse;
  expect(isRecapWaitOver({ status: "pending", data: undefined, dataUpdateCount: 0 })).toBe(false);
  expect(isRecapWaitOver({ status: "success", data: pending, dataUpdateCount: 1 })).toBe(false);
  expect(isRecapWaitOver({ status: "success", data: pending, dataUpdateCount: RECAP_POLL_LIMIT - 1 })).toBe(false);
  expect(isRecapWaitOver({ status: "success", data: pending, dataUpdateCount: RECAP_POLL_LIMIT })).toBe(true);
  expect(isRecapWaitOver({ status: "success", data: { ...pending, recap_pending: false }, dataUpdateCount: 2 })).toBe(true);
  expect(isRecapWaitOver({ status: "success", data: null, dataUpdateCount: 1 })).toBe(true);
  expect(isRecapWaitOver({ status: "error", data: undefined, dataUpdateCount: 0 })).toBe(true);
});
