package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapSceneLine
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "올해의 장면 대화 한 줄(실제 말풍선, 이름 가림)")
data class SceneLineResponse(
    @field:Schema(description = "화자 표시(본인, 상대1 꼴)", example = "상대1")
    val speaker: String,
    @field:Schema(description = "말풍선 표시")
    val text: String,
    @field:JsonProperty("sent_at")
    @field:Schema(description = "보낸 한국 시각(yyyy-MM-dd HH:mm)", example = "2026-03-14 21:07")
    val sentAt: String,
) {
    companion object {
        fun from(value: RecapSceneLine): SceneLineResponse = SceneLineResponse(value.speaker, value.text, value.sentAt)
    }
}
