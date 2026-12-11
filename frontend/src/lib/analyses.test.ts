import { AxiosError, AxiosHeaders, type AxiosAdapter } from "axios";
import { afterEach, expect, test, vi } from "vitest";
import { api } from "./api";
import { analysisError, getLatestAnalysis, isDone, isFinished, isRecapReady, isRetryableAnalysisError, pollAnalysis, pollBackoffMs, uploadAnalysis, watchAnalysis } from "./analyses";
const original = api.defaults.adapter;
afterEach(() => { api.defaults.adapter = original; vi.unstubAllGlobals(); });

test("multipart upload preserves intent key and uses the CSRF response token", async () => {
  const adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: config.url === "/csrf" ? { headerName: "X-XSRF-TOKEN", token: "masked" } : { id: "job", status: "VALIDATING" } }));
  api.defaults.adapter = adapter;
  const input = { file: new File(["[나] [오전 9:00] 안녕"], "대화.txt"), source: "KAKAO" as const, speaker: "나", key: "same-key-for-retry" };
  await uploadAnalysis(input);
  await uploadAnalysis(input);
  const submissions = adapter.mock.calls.map(([config]) => config).filter(config => config.url === "/analyses/files");
  expect(submissions).toHaveLength(2);
  for (const config of submissions) {
    expect(config.headers.get("Idempotency-Key")).toBe(input.key);
    expect(config.headers.get("X-XSRF-TOKEN")).toBe("masked");
    const body = config.data as FormData;
    expect(body.get("source")).toBe("KAKAO");
    expect(body.get("self_speaker")).toBe("나");
    expect((body.get("file") as File).name).toBe("대화.txt");
  }
});
test("a busy upload retries after Retry-After with the same intent key", async () => {
  vi.useFakeTimers();
  try {
    let uploads = 0;
    const adapter = vi.fn<AxiosAdapter>(async config => {
      if (config.url === "/csrf") return { config, status: 200, statusText: "OK", headers: {}, data: { headerName: "X-XSRF-TOKEN", token: "masked" } };
      uploads++;
      if (uploads === 1) throw new AxiosError("busy", undefined, config, undefined, {
        config, status: 503, statusText: "Service Unavailable", headers: new AxiosHeaders({ "Retry-After": "10" }), data: { code: "UPLOAD_BUSY" },
      });
      return { config, status: 202, statusText: "Accepted", headers: {}, data: { id: "job", status: "VALIDATING" } };
    });
    api.defaults.adapter = adapter;
    const input = { file: new File(["chat"], "chat.txt"), source: "KAKAO" as const, speaker: "나", key: "one-intent" };
    const progress = vi.fn();
    const pending = uploadAnalysis(input, { onProgress: progress });
    await vi.advanceTimersByTimeAsync(0);
    expect(uploads).toBe(1);
    await vi.advanceTimersByTimeAsync(10_000);
    await expect(pending).resolves.toEqual({ id: "job", status: "VALIDATING" });
    const submissions = adapter.mock.calls.map(([config]) => config).filter(config => config.url === "/analyses/files");
    expect(submissions.map(config => config.headers.get("Idempotency-Key"))).toEqual([input.key, input.key]);
    expect(progress).toHaveBeenCalledWith(0);
  } finally { vi.useRealTimers(); }
});
test("a canceled upload does not retry while waiting for a free upload slot", async () => {
  vi.useFakeTimers();
  try {
    const adapter = vi.fn<AxiosAdapter>(async config => {
      if (config.url === "/csrf") return { config, status: 200, statusText: "OK", headers: {}, data: { headerName: "X-XSRF-TOKEN", token: "masked" } };
      throw new AxiosError("busy", undefined, config, undefined, {
        config, status: 503, statusText: "Service Unavailable", headers: new AxiosHeaders({ "Retry-After": "10" }), data: { code: "UPLOAD_BUSY" },
      });
    });
    api.defaults.adapter = adapter;
    const controller = new AbortController();
    const pending = uploadAnalysis({ file: new File(["chat"], "chat.txt"), source: "KAKAO", speaker: "나", key: "one-intent" }, { signal: controller.signal });
    await vi.advanceTimersByTimeAsync(0);
    controller.abort();
    await expect(pending).rejects.toMatchObject({ name: "AbortError" });
    await vi.advanceTimersByTimeAsync(10_000);
    expect(adapter.mock.calls.filter(([config]) => config.url === "/analyses/files")).toHaveLength(1);
  } finally { vi.useRealTimers(); }
});
test("latest analysis treats 404 as empty, but does not swallow missing sessions", async () => {
  const config = { headers: new AxiosHeaders() };
  const fail = (status: number) => new AxiosError("failed", undefined, config, undefined, { status, statusText: "", headers: {}, data: {}, config });
  api.defaults.adapter = vi.fn<AxiosAdapter>().mockRejectedValue(fail(404));
  expect(await getLatestAnalysis()).toBeNull();
  api.defaults.adapter = vi.fn<AxiosAdapter>().mockRejectedValue(fail(401));
  await expect(getLatestAnalysis()).rejects.toThrow();
});
class Stream extends EventTarget {
  static instance: Stream;
  close = vi.fn();
  constructor(public url: string, public options: EventSourceInit) { super(); Stream.instance = this; }
}
test("SSE sends credentials, accepts queue regressions, and closes on completion", () => {
  vi.stubGlobal("EventSource", Stream);
  const status = vi.fn(); const fallback = vi.fn();
  watchAnalysis("job", status, fallback);
  const stream = Stream.instance;
  expect(stream.options).toEqual({ withCredentials: true });
  for (const value of ["ANALYZING", "QUEUED", "SUCCEEDED", "FAILED"]) stream.dispatchEvent(new MessageEvent("status", { data: JSON.stringify({ id: "job", status: value }) }));
  expect(status.mock.calls.map(([event]) => event.status)).toEqual(["ANALYZING", "QUEUED", "SUCCEEDED"]);
  expect(stream.close).toHaveBeenCalledTimes(1);
  expect(fallback).not.toHaveBeenCalled();
  expect(isFinished("FAILED")).toBe(true);
});
test("broken SSE reports disconnection once and cleanup prevents later updates", () => {
  vi.stubGlobal("EventSource", Stream);
  const fallback = vi.fn(); const update = vi.fn();
  const stop = watchAnalysis("job", update, fallback);
  Stream.instance.dispatchEvent(new MessageEvent("status", { data: "bad JSON" }));
  Stream.instance.dispatchEvent(new Event("error"));
  expect(fallback).toHaveBeenCalledTimes(1);
  stop();
  Stream.instance.dispatchEvent(new MessageEvent("status", { data: JSON.stringify({ id: "job", status: "SUCCEEDED" }) }));
  expect(update).not.toHaveBeenCalled();
});
test("SSE passes the RECAP stage through and keeps the stream open", () => {
  vi.stubGlobal("EventSource", Stream);
  const status = vi.fn();
  watchAnalysis("job", status, vi.fn());
  Stream.instance.dispatchEvent(new MessageEvent("status", { data: JSON.stringify({ id: "job", status: "RECAP" }) }));
  expect(status.mock.calls.map(([event]) => event.status)).toEqual(["RECAP"]);
  expect(Stream.instance.close).not.toHaveBeenCalled();
});
test("the loading screen waits through RECAP; the deck is ready only once the job is RANKING_PENDING or SUCCEEDED", () => {
  for (const value of ["VALIDATING", "QUEUED", "ANALYZING", "RECAP"] as const) expect([isRecapReady(value), isDone(value)]).toEqual([false, false]);
  for (const value of ["RANKING_PENDING", "SUCCEEDED"] as const) expect([isRecapReady(value), isDone(value)]).toEqual([true, true]);
  expect([isRecapReady("FAILED"), isDone("FAILED")]).toEqual([false, true]);
});
test("polling keeps asking through errors and long RECAP waits, and stops once the deck is ready", async () => {
  vi.useFakeTimers();
  try {
    const answers = ["ANALYZING", "error", "RECAP", "RECAP", "RANKING_PENDING"];
    const adapter = vi.fn<AxiosAdapter>(async config => {
      const next = answers.shift();
      if (next === "error") throw new AxiosError("network", "ERR_NETWORK", config);
      return { config, status: 200, statusText: "OK", headers: {}, data: { id: "job", status: next } };
    });
    api.defaults.adapter = adapter;
    const seen: string[] = []; const errors = vi.fn();
    const stop = pollAnalysis("job", status => seen.push(status.status), errors, 3_000);
    await vi.advanceTimersByTimeAsync(0);
    await vi.advanceTimersByTimeAsync(3_000 * 6);
    expect(seen).toEqual(["ANALYZING", "RECAP", "RECAP", "RANKING_PENDING"]);
    expect(errors).toHaveBeenCalledTimes(1);
    expect(errors.mock.calls[0][1]).toBe(false);
    expect(adapter).toHaveBeenCalledTimes(5);
    stop();
  } finally { vi.useRealTimers(); }
});
const httpError = (status: number) => {
  const config = { headers: new AxiosHeaders() };
  return new AxiosError("failed", undefined, config, undefined, { status, statusText: "", headers: {}, data: {}, config });
};
test("SSE treats an unknown stage from a newer server as still working", () => {
  vi.stubGlobal("EventSource", Stream);
  const status = vi.fn(); const fallback = vi.fn();
  watchAnalysis("job", status, fallback);
  Stream.instance.dispatchEvent(new MessageEvent("status", { data: JSON.stringify({ id: "job", status: "POLISHING" }) }));
  expect(status.mock.calls.map(([event]) => event.status)).toEqual(["POLISHING"]);
  expect(fallback).not.toHaveBeenCalled();
  expect(Stream.instance.close).not.toHaveBeenCalled();
  Stream.instance.dispatchEvent(new MessageEvent("status", { data: JSON.stringify({ id: "other", status: "QUEUED" }) }));
  expect(fallback).toHaveBeenCalledTimes(1);
});
test("only network, timeout, 408, 429 and 5xx errors are retried", () => {
  expect(isRetryableAnalysisError(new AxiosError("network", "ERR_NETWORK"))).toBe(true);
  for (const status of [408, 429, 500, 503]) expect(isRetryableAnalysisError(httpError(status))).toBe(true);
  for (const status of [401, 403, 404]) expect(isRetryableAnalysisError(httpError(status))).toBe(false);
  expect([1, 2, 3, 4, 9].map(pollBackoffMs)).toEqual([3_000, 6_000, 12_000, 30_000, 30_000]);
});
test("polling backs off 3s, 6s, 12s, 30s on retryable errors and resets after a success", async () => {
  vi.useFakeTimers();
  try {
    const answers = ["error", "error", "error", "error", "RECAP", "error", "RANKING_PENDING"];
    const calls: number[] = [];
    api.defaults.adapter = vi.fn<AxiosAdapter>(async config => {
      calls.push(Date.now());
      const next = answers.shift();
      if (next === "error") throw httpError(503);
      return { config, status: 200, statusText: "OK", headers: {}, data: { id: "job", status: next } };
    });
    const start = Date.now();
    const stop = pollAnalysis("job", vi.fn(), vi.fn(), 3_000);
    await vi.advanceTimersByTimeAsync(120_000);
    expect(calls.map(at => at - start)).toEqual([0, 3_000, 9_000, 21_000, 51_000, 54_000, 57_000]);
    stop();
  } finally { vi.useRealTimers(); }
});
test("polling stops on 401/403/404 and reports the error as fatal", async () => {
  vi.useFakeTimers();
  try {
    for (const status of [401, 403, 404]) {
      const adapter = vi.fn<AxiosAdapter>().mockRejectedValue(httpError(status));
      api.defaults.adapter = adapter;
      const onError = vi.fn();
      pollAnalysis("job", vi.fn(), onError, 3_000);
      await vi.advanceTimersByTimeAsync(60_000);
      expect(adapter).toHaveBeenCalledTimes(1);
      expect(onError).toHaveBeenCalledTimes(1);
      expect(onError.mock.calls[0][1]).toBe(true);
    }
  } finally { vi.useRealTimers(); }
});
test("polling skips ticks while the tab is hidden", async () => {
  vi.useFakeTimers();
  const hidden = vi.spyOn(document, "hidden", "get").mockReturnValue(true);
  try {
    const adapter = vi.fn<AxiosAdapter>(async config => ({ config, status: 200, statusText: "OK", headers: {}, data: { id: "job", status: "RECAP" } }));
    api.defaults.adapter = adapter;
    const stop = pollAnalysis("job", vi.fn(), vi.fn(), 3_000);
    await vi.advanceTimersByTimeAsync(30_000);
    expect(adapter).not.toHaveBeenCalled();
    hidden.mockReturnValue(false);
    await vi.advanceTimersByTimeAsync(3_000);
    expect(adapter).toHaveBeenCalledTimes(1);
    stop();
  } finally { hidden.mockRestore(); vi.useRealTimers(); }
});
test("proxy 413 works even without an API error code", () => {
  const config = { headers: new AxiosHeaders() };
  expect(analysisError(new AxiosError("failed", undefined, config, undefined, { status: 413, statusText: "", headers: {}, data: {}, config }))).toContain("파일이 너무 커요");
});
test("a busy upload gives a specific message after automatic retries are exhausted", () => {
  const config = { headers: new AxiosHeaders() };
  const error = new AxiosError("busy", undefined, config, undefined, { status: 503, statusText: "", headers: {}, data: { code: "UPLOAD_BUSY" }, config });
  expect(analysisError(error)).toContain("업로드 요청이 몰려");
});
