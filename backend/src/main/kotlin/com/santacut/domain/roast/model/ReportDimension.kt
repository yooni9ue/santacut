package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.domain.analysis.model.LowConfidenceDimensions
import com.santacut.domain.analysis.model.ScoreComponents
import com.santacut.domain.analysis.model.ScoreDimension

/**
 * 장문 보고서 입력의 항목 점수 하나(항목별 평가 절의 재료).
 *
 * @property label 항목 이름(공감, 응원, 존중, 협력)
 * @property score 항목 점수(0~100)
 * @property weight 총점에 들어가는 가중치(%)
 * @property lowConfidence 대화에 근거가 없어 사전값을 준 항목인지. 참일 때만 입력 JSON에 `low_confidence: true`로 싣는다.
 *   근거 부족 항목은 새 공식에서 총점에서 빠지므로 작가가 이 점수를 근거 있는 평가처럼 쓰지 않게 한다.
 */
data class ReportDimension(
    val key: String,
    val label: String,
    val score: String,
    val weight: Int,
    @field:JsonInclude(JsonInclude.Include.NON_DEFAULT)
    @JsonProperty("low_confidence")
    val lowConfidence: Boolean = false,
) {
    companion object {
        /** 항목 점수 [components]의 모든 항목. 근거 부족 항목 [lowConfidence]에는 표시를 단다. 점수가 없으면 빈 목록이다. */
        fun allOf(components: ScoreComponents?, lowConfidence: LowConfidenceDimensions = LowConfidenceDimensions.NONE): List<ReportDimension> =
            components?.let { scores ->
                ScoreDimension.entries.map { dimension ->
                    ReportDimension(
                        dimension.key, dimension.label, scores.scoreOf(dimension).stripTrailingZeros().toPlainString(), dimension.weight,
                        dimension in lowConfidence,
                    )
                }
            }.orEmpty()
    }
}
