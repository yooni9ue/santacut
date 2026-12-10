package com.santacut.application.ranking.result

import com.santacut.domain.analysis.model.ScoreFormula

/**
 * 총점을 낸 공식과 공식을 바꾼 전후 값.
 *
 * @property version 공식 판 이름(ALL_DIMENSIONS, EXCLUDE_LOW_CONFIDENCE)
 * @property totalHundredths 총점(100분의 1점). 순위와 선물 판정에 쓰는 값이다.
 * @property totalBeforeHundredths 옛 공식(모든 항목 가중 합)으로 낸 합계. 근거 부족 항목을 빼는 공식일 때만 있다.
 * @property excludedDimensions 총점에서 뺀 근거 부족 항목 키
 */
data class ScoreFormulaResult(
    val version: String,
    val totalHundredths: Int,
    val totalBeforeHundredths: Int?,
    val excludedDimensions: List<String>,
) {
    companion object {
        fun from(formula: ScoreFormula): ScoreFormulaResult =
            ScoreFormulaResult(formula.version.name, formula.hundredths, formula.hundredthsBefore, formula.excluded.toKeys())
    }
}
