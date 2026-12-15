package com.santacut.presentation.roast.response

import com.santacut.application.roast.result.RecapMonthCount
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "달별 본인 말풍선 수")
data class MonthCountResponse(
    @field:Schema(description = "달(1~12)", example = "3")
    val month: Int,
    @field:Schema(description = "말풍선 수", example = "132")
    val count: Int,
) {
    companion object {
        fun from(value: RecapMonthCount): MonthCountResponse = MonthCountResponse(value.month, value.count)
    }
}
