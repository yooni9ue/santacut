package com.santacut.domain.analysis.model

/**
 * 평가 하나의 총점을 낸 공식과 공식을 바꾼 전후 값.
 *
 * @property version 총점 공식 판
 * @property hundredths 총점(100분의 1점). 순위와 선물 판정에 쓰는 값이다.
 * @property hundredthsBefore 옛 공식(모든 항목 가중 합)으로 낸 합계. [ScoreFormulaVersion.EXCLUDE_LOW_CONFIDENCE]일 때만 있다.
 * @property excluded 총점에서 뺀 근거 부족 항목. 옛 공식이면 비었다.
 */
data class ScoreFormula(
    val version: ScoreFormulaVersion,
    val hundredths: Int,
    val hundredthsBefore: Int?,
    val excluded: LowConfidenceDimensions,
) {
    companion object {
        /**
         * 저장한 총점 [hundredths], 옛 공식 합계 [hundredthsBefore](없으면 옛 공식으로 낸 평가), 근거 부족 항목 [lowConfidence]로 공식을 읽는다.
         */
        fun of(hundredths: Int, hundredthsBefore: Int?, lowConfidence: LowConfidenceDimensions): ScoreFormula =
            if (hundredthsBefore == null) ScoreFormula(ScoreFormulaVersion.ALL_DIMENSIONS, hundredths, null, LowConfidenceDimensions.NONE)
            else ScoreFormula(ScoreFormulaVersion.EXCLUDE_LOW_CONFIDENCE, hundredths, hundredthsBefore, lowConfidence)
    }
}
