"use client";

import { excludedDimensionLabels, formatScore, scopeDetails, scopeYear, speakerCountLine, type AnalysisScope, type RecapDefinitions, type ScoreFormula } from "@/lib/results";

/** Top-of-page notice: which year was analysed, how much of the file, and what was left out (owner report 2026-12-10). */
export function ScopeNotice({ scope }: { scope: AnalysisScope }) {
  return <section className="flow-scope-notice" aria-label="분석 범위">
    <b>{scopeYear(scope)}년 대화만 분석했어요</b>
    <p>{scopeDetails(scope).join(" · ")}</p>
    {speakerCountLine(scope) && <p>화자별 메시지: {speakerCountLine(scope)}</p>}
  </section>;
}

/** "근거 부족으로 총점에서 뺀 항목: 존중" with the before/after totals; nothing for the old formula or when nothing was left out. */
export function LowConfidenceNote({ formula }: { formula: ScoreFormula | null | undefined }) {
  const labels = excludedDimensionLabels(formula);
  if (!formula || labels.length === 0) return null;
  const before = formula.total_before_hundredths;
  return <p className="flow-low-confidence-note">
    근거 부족으로 총점에서 뺀 항목: {labels.join(", ")}
    {before != null && <span> · 바꾸기 전 {formatScore(before)}점 → 지금 {formatScore(formula.total_hundredths)}점</span>}
  </p>;
}

/** Collapsible "점수와 지표 기준": server-written definitions (weights, formula, cut, burst, room average, ranks, comparisons, delivery). */
export function ScoreDefinitions({ definitions }: { definitions: RecapDefinitions }) {
  if (definitions.items.length === 0) return null;
  return <details className="flow-breakdown flow-definitions">
    <summary>점수와 지표 기준 <span>＋</span></summary>
    <LowConfidenceNote formula={definitions.score_formula} />
    <dl>{definitions.items.map(item => <div key={item.key}><dt>{item.title}</dt><dd>{item.text}</dd></div>)}</dl>
  </details>;
}
