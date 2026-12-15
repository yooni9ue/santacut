"use client";

import { excludedDimensionLabels, formatScore, phraseFactLine, scopeDetails, scopeYear, speakerCountLine, type AnalysisScope, type PhraseFact, type RecapDefinitions, type ScoreFormula } from "@/lib/results";

/** Top-of-page notice: which year was analysed, how much of the file, and what was left out (owner report 2026-12-10). */
export function ScopeNotice({ scope }: { scope: AnalysisScope }) {
  return <section className="flow-scope-notice" aria-label="분석 범위">
    <b>{scopeYear(scope)}년 대화만 분석했어요</b>
    <p>{scopeDetails(scope).join(" · ")}</p>
    {speakerCountLine(scope) && <p>화자별 메시지: {speakerCountLine(scope)}</p>}
  </section>;
}

/** "입버릇 기록" (#226): server-counted phrases with their first use, so the user can check them against the file; nothing when the server sent none. */
export function PhraseRecord({ facts }: { facts: PhraseFact[] | null | undefined }) {
  if (!facts?.length) return null;
  return <section className="flow-scope-notice flow-phrase-record" aria-label="입버릇 기록">
    <b>입버릇 기록</b>
    <ul>{facts.map(fact => <li key={fact.phrase}>{phraseFactLine(fact)}</li>)}</ul>
    <p>{"내 말풍선 전부에서 나온 자리를 모두 셌어요. 'ㅇㅋㅇㅋ'는 'ㅇㅋ' 2번으로도 세요."}</p>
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

/** "점수와 지표 기준" inside the folded notes under the deck: server-written definitions (weights, formula, cut, burst, room average, ranks, comparisons, delivery). */
export function ScoreDefinitions({ definitions }: { definitions: RecapDefinitions }) {
  if (definitions.items.length === 0) return null;
  return <section className="flow-scope-notice flow-definitions" aria-label="점수와 지표 기준">
    <b>점수와 지표 기준</b>
    <LowConfidenceNote formula={definitions.score_formula} />
    <dl>{definitions.items.map(item => <div key={item.key}><dt>{item.title}</dt><dd>{item.text}</dd></div>)}</dl>
  </section>;
}

/** The arrival on the verdict card is a game made from the rank; no real gift is sent (owner report 2026-12-10). */
export function DeliveryNotice() {
  return <section className="flow-scope-notice" aria-label="배송 시뮬레이션 안내">
    <b>배송 시뮬레이션 안내</b>
    <p>판정 카드의 도착 표시는 순위로 만든 재미용 값이에요. 실제 선물은 보내지 않아요.</p>
  </section>;
}
