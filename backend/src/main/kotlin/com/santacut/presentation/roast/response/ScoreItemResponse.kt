package com.santacut.presentation.roast.response

import com.santacut.application.roast.result.RecapScoreItem
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

@Schema(description = "점수 내역 항목 한 줄")
data class ScoreItemResponse(
    @field:Schema(description = "항목 이름", example = "공감")
    val name: String,
    @field:Schema(description = "항목 점수(소수 둘째 자리)", example = "82.00")
    val score: BigDecimal,
    @field:Schema(description = "공식 가중치(%)", example = "30")
    val weight: Int,
    @field:Schema(description = "총점에 보탠 점수(소수 둘째 자리)", example = "24.60")
    val contribution: BigDecimal,
) {
    companion object {
        fun from(value: RecapScoreItem): ScoreItemResponse = ScoreItemResponse(value.name, value.score, value.weight, value.contribution)
    }
}
