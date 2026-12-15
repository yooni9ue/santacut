package com.santacut.presentation.roast.response

import com.santacut.application.roast.result.RecapHourCount
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "시간대별 본인 말풍선 수")
data class HourCountResponse(
    @field:Schema(description = "시(0~23)", example = "22")
    val hour: Int,
    @field:Schema(description = "말풍선 수", example = "41")
    val count: Int,
) {
    companion object {
        fun from(value: RecapHourCount): HourCountResponse = HourCountResponse(value.hour, value.count)
    }
}
