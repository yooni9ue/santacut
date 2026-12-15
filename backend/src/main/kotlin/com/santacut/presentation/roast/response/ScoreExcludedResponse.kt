package com.santacut.presentation.roast.response

import com.santacut.application.roast.result.RecapScoreExcluded
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "점수 내역에서 뺀 항목")
data class ScoreExcludedResponse(
    @field:Schema(description = "항목 이름", example = "협력")
    val name: String,
    @field:Schema(description = "뺀 이유")
    val reason: String,
) {
    companion object {
        fun from(value: RecapScoreExcluded): ScoreExcludedResponse = ScoreExcludedResponse(value.name, value.reason)
    }
}
