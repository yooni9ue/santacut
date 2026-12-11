"use client";

import { AxiosHeaders, isAxiosError } from "axios";
import { api, getApiErrorMessage } from "./api";
import type { Source } from "@/components/flow/preview-context";

// RECAP: scoring is done and the server is writing the recap deck. The job only reaches RANKING_PENDING/SUCCEEDED after the deck is saved.
export const analysisStates = ["VALIDATING", "QUEUED", "ANALYZING", "RECAP", "RANKING_PENDING", "SUCCEEDED", "FAILED"] as const;
export type AnalysisState = typeof analysisStates[number];
export interface AnalysisSubmission { id: string; status: AnalysisState }
export interface AnalysisStatus extends AnalysisSubmission {
  error_code: string | null;
  assessment_id: string | null;
  created_at: string;
  finished_at: string | null;
}
export const isFinished = (status?: AnalysisState) => status === "SUCCEEDED" || status === "FAILED";
/** The recap deck is saved, so GET /v1/me/recap returns the full deck. Ranking may still be pending. */
export const isRecapReady = (status?: AnalysisState) => status === "RANKING_PENDING" || status === "SUCCEEDED";
/** Nothing left to wait for on the loading screen: either the deck is ready or the job failed. */
export const isDone = (status?: AnalysisState) => isRecapReady(status) || status === "FAILED";
export const ANALYSIS_POLL_INTERVAL_MS = 3_000;
export const analysisKey = (id: string) => ["analysis", id] as const;

function uploadRetryDelay(error: unknown) {
  if (!isAxiosError(error)) return null;
  if (error.response?.status !== 503 || error.response.data?.code !== "UPLOAD_BUSY") return null;
  const headers = error.response.headers;
  const header = headers instanceof AxiosHeaders ? headers.get("Retry-After") : headers["Retry-After"] ?? headers["retry-after"];
  const seconds = Number(header);
  if (header != null && Number.isFinite(seconds) && seconds >= 0) return Math.min(seconds * 1_000, 60_000);
  const date = typeof header === "string" ? Date.parse(header) : NaN;
  return Number.isFinite(date) ? Math.max(0, Math.min(date - Date.now(), 60_000)) : 10_000;
}

function waitForUploadRetry(delay: number, signal?: AbortSignal) {
  return new Promise<void>((resolve, reject) => {
    if (signal?.aborted) { reject(signal.reason ?? new DOMException("Upload aborted", "AbortError")); return; }
    const timer = setTimeout(() => { signal?.removeEventListener("abort", abort); resolve(); }, delay);
    const abort = () => { clearTimeout(timer); reject(signal?.reason ?? new DOMException("Upload aborted", "AbortError")); };
    signal?.addEventListener("abort", abort, { once: true });
  });
}

export async function uploadAnalysis(input: { file: File; source: Source; speaker: string; key: string }, options?: { signal?: AbortSignal; onProgress?: (percent: number) => void }) {
  const body = new FormData();
  body.append("file", input.file);
  body.append("source", input.source);
  body.append("self_speaker", input.speaker);
  for (let attempt = 0; ; attempt++) {
    try {
      return (await api.post<AnalysisSubmission>("/analyses/files", body, {
        headers: { "Idempotency-Key": input.key }, signal: options?.signal, timeout: 120_000,
        onUploadProgress: progress => { if (progress.total) options?.onProgress?.(Math.min(100, Math.floor(progress.loaded / progress.total * 100))); },
      })).data;
    } catch (error) {
      const delay = uploadRetryDelay(error);
      if (delay === null || attempt >= 2) throw error;
      options?.onProgress?.(0);
      await waitForUploadRetry(delay, options?.signal);
    }
  }
}
export async function getAnalysis(id: string, signal?: AbortSignal) {
  return (await api.get<AnalysisStatus>(`/analyses/${encodeURIComponent(id)}`, { signal })).data;
}
export async function getLatestAnalysis(signal?: AbortSignal): Promise<AnalysisStatus | null> {
  try { return (await api.get<AnalysisStatus>("/me/analysis", { signal })).data; }
  catch (error) {
    if (isAxiosError(error) && error.response?.status === 404) return null;
    throw error;
  }
}

export function watchAnalysis(id: string, onStatus: (status: AnalysisStatus) => void, onDisconnect: () => void) {
  let source: EventSource;
  try { source = new EventSource(`/v1/analyses/${encodeURIComponent(id)}/events`, { withCredentials: true }); }
  catch { onDisconnect(); return () => {}; }
  let closed = false;
  function stop() { if (!closed) { closed = true; source.close(); } }
  function disconnect() { if (!closed) { stop(); onDisconnect(); } }
  source.addEventListener("status", event => {
    if (closed) return;
    try {
      const status: AnalysisStatus = JSON.parse((event as MessageEvent).data);
      // Unknown but well-formed stages (added by a newer server) mean "still working"; only a wrong job or a broken body drops the stream.
      if (status.id !== id || typeof status.status !== "string" || !status.status) { disconnect(); return; }
      onStatus(status);
      if (isFinished(status.status)) stop();
    } catch { disconnect(); }
  });
  source.addEventListener("error", disconnect);
  return stop;
}

/** The job (or the participant's latest job) does not exist. */
export const isAnalysisNotFound = (error: unknown) => isAxiosError(error) && error.response?.status === 404;
/** Errors worth retrying: no response (network, timeout), 408, 429 and 5xx. Other 4xx (401/403/404…) end the wait. */
export function isRetryableAnalysisError(error: unknown) {
  if (!isAxiosError(error)) return true;
  const status = error.response?.status;
  return status == null || status === 408 || status === 429 || status >= 500;
}
/** Delay before the next poll after [failures] consecutive retryable errors: 3s, 6s, 12s, then 30s. */
export const pollBackoffMs = (failures: number) => [3_000, 6_000, 12_000, 30_000][Math.min(Math.max(failures, 1), 4) - 1];

/**
 * Polling fallback for when SSE is unavailable or closes (the server closes streams after 5 minutes).
 * Asks every [intervalMs] until the deck is ready or the job failed. Retryable errors back off (3s → 6s → 12s → 30s, reset on success)
 * and are reported with fatal=false; any other error (401/403/404…) is reported with fatal=true and stops polling.
 * Ticks are skipped while the tab is hidden.
 */
export function pollAnalysis(id: string, onStatus: (status: AnalysisStatus) => void, onError: (error: unknown, fatal: boolean) => void, intervalMs = ANALYSIS_POLL_INTERVAL_MS) {
  let stopped = false;
  let failures = 0;
  let timer: ReturnType<typeof setTimeout> | undefined;
  const controller = new AbortController();
  const schedule = (delay: number) => { if (!stopped) timer = setTimeout(tick, delay); };
  async function tick() {
    if (typeof document !== "undefined" && document.hidden) { schedule(intervalMs); return; }
    try {
      const status = await getAnalysis(id, controller.signal);
      if (stopped) return;
      failures = 0;
      onStatus(status);
      if (!isDone(status.status)) schedule(intervalMs);
    } catch (error) {
      if (stopped) return;
      if (!isRetryableAnalysisError(error)) { stopped = true; onError(error, true); return; }
      failures++;
      onError(error, false);
      schedule(pollBackoffMs(failures));
    }
  }
  schedule(0);
  return () => { stopped = true; clearTimeout(timer); controller.abort(); };
}

const failures: Record<string, string> = {
  UNSUPPORTED_FILE_FORMAT: "지원하지 않는 파일 형식이에요. 원본 TXT 또는 message_1.json을 다시 선택해 주세요.",
  SPEAKER_NOT_IDENTIFIED: "고른 화자의 메시지를 찾지 못했어요. 파일과 본인 화자를 다시 확인해 주세요.",
  INSUFFICIENT_EVENTS: "올해 1월 1일부터의 본인 메시지가 20개 이상 있는 대화를 준비해 주세요.",
  INSUFFICIENT_EVIDENCE: "판정할 근거가 부족해요. 짧은 인사만 있는 대화 대신 내용이 충분한 기록을 준비해 주세요.",
  EXPIRED: "대기 시간이 지나 심사가 종료됐어요. 잠시 후 다른 요청으로 다시 시도해 주세요.",
  RETRY_EXHAUSTED: "서버에서 여러 번 확인했지만 처리하지 못했어요. 다른 파일을 준비해 주세요.",
  SEASON_FROZEN: "이번 시즌 심사가 마감됐어요. 새 분석을 시작할 수 없어요.",
  AI_NOT_CONFIGURED: "심사 서버를 준비 중이에요. 잠시 후 다시 시도해 주세요.",
  IDEMPOTENCY_CONFLICT: "이전 요청과 내용이 달라졌어요. 파일과 본인 화자를 다시 선택해 주세요.",
  ANALYSIS_FAILED: "심사를 완료하지 못했어요. 잠시 후 다른 파일로 다시 시도해 주세요.",
};
export const analysisFailure = (code: string | null) => failures[code ?? ""] ?? "심사를 완료하지 못했어요. 다른 파일로 다시 시도해 주세요.";
export function analysisError(error: unknown) {
  if (isAxiosError<{ code?: string }>(error)) {
    if (error.response?.status === 413) return "파일이 너무 커요. 20MB 이하 파일을 선택해 주세요. 전송 경로에서 더 작은 크기 제한을 적용할 수도 있어요.";
    const code = error.response?.data?.code;
    if (code === "UPLOAD_BUSY") return "업로드 요청이 몰려 파일을 받지 못했어요. 잠시 후 같은 파일로 다시 시도해 주세요.";
    if (code && failures[code]) return failures[code];
  }
  return getApiErrorMessage(error);
}
