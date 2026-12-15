package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapGroupRow
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "단체 판정표 한 줄")
data class GroupRowResponse(
    @field:Schema(description = "화자 표시(본인, 상대1 꼴)", example = "본인")
    val speaker: String,
    @field:JsonProperty("verdict_word")
    @field:Schema(description = "착한 아이 또는 나쁜 아이", example = "착한 아이")
    val verdictWord: String,
    @field:JsonProperty("score_text")
    @field:Schema(description = "본인은 실제 총점, 다른 사람은 간이 점수 표시", example = "70.63")
    val scoreText: String,
    @field:JsonProperty("type_title")
    @field:Schema(description = "판정 유형", example = "총대 메는 애")
    val typeTitle: String,
    @field:JsonProperty("is_self")
    @field:Schema(description = "업로더 본인 줄이면 true")
    val isSelf: Boolean,
) {
    companion object {
        fun from(value: RecapGroupRow): GroupRowResponse = GroupRowResponse(value.speaker, value.verdictWord, value.scoreText, value.typeTitle, value.isSelf)
    }
}
