package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapRoomTitle
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "방 칭호 한 줄(방 안 순위)")
data class RoomTitleResponse(
    @field:Schema(description = "칭호", example = "수다왕")
    val title: String,
    @field:Schema(description = "방 안 순위(1부터)", example = "1")
    val rank: Int,
    @field:Schema(description = "견준 사람 수", example = "3")
    val of: Int,
    @field:JsonProperty("value_text")
    @field:Schema(description = "본인 값(서버가 센 수)", example = "452개")
    val valueText: String,
) {
    companion object {
        fun from(value: RecapRoomTitle): RoomTitleResponse = RoomTitleResponse(value.title, value.rank, value.of, value.valueText)
    }
}
