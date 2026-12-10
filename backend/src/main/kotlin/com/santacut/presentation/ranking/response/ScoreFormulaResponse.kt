package com.santacut.presentation.ranking.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.ranking.result.ScoreFormulaResult
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Schema

data class ScoreFormulaResponse(
    @field:Schema(
        description = "총점 공식 판. ALL_DIMENSIONS는 네 항목을 모두 가중 합산한 옛 공식(2026-12-10 전 결과 포함), " +
            "EXCLUDE_LOW_CONFIDENCE는 근거 부족 항목을 총점에서 빼고 남은 가중치로 다시 나눈 공식입니다.",
        allowableValues = ["ALL_DIMENSIONS", "EXCLUDE_LOW_CONFIDENCE"],
    )
    val version: String,
    @field:JsonProperty("total_hundredths")
    @field:Schema(description = "총점(100분의 1점). 순위와 선물 판정(컷 65점)에 쓰는 값으로 score_hundredths와 같습니다.", example = "7124")
    val totalHundredths: Int,
    @field:JsonProperty("total_before_hundredths")
    @field:Schema(
        description = "옛 공식(근거 부족 항목도 넣어 네 항목을 모두 가중 합산)으로 낸 합계(100분의 1점). EXCLUDE_LOW_CONFIDENCE일 때만 있고 ALL_DIMENSIONS면 null입니다. " +
            "뺀 항목이 없으면 total_hundredths와 같습니다.",
        nullable = true,
        example = "6980",
    )
    val totalBeforeHundredths: Int?,
    @field:JsonProperty("excluded_dimensions")
    @field:ArraySchema(
        arraySchema = Schema(description = "근거 부족으로 총점에서 뺀 항목 키. 옛 공식이거나 뺀 항목이 없으면 빈 배열입니다."),
        schema = Schema(allowableValues = ["care_empathy", "positivity_support", "respectful_communication", "cooperation_sharing"]),
    )
    val excludedDimensions: List<String>,
) {
    companion object {
        fun from(result: ScoreFormulaResult): ScoreFormulaResponse =
            ScoreFormulaResponse(result.version, result.totalHundredths, result.totalBeforeHundredths, result.excludedDimensions)
    }
}
