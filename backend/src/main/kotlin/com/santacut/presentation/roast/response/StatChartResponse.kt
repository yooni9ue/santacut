package com.santacut.presentation.roast.response

import com.santacut.application.roast.result.RecapStatChartResult
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "기록 카드의 막대 그래프. bar24는 0~23시 24칸, bar12는 1~12월 12칸이고 highlight 칸을 밝혀 그립니다.")
data class StatChartResponse(
    @field:Schema(description = "그래프 종류", allowableValues = ["bar24", "bar12"], example = "bar24")
    val type: String,
    @field:Schema(description = "칸마다의 말풍선 수. bar24는 0시부터, bar12는 1월부터입니다.", example = "[3, 1, 0, 0, 0, 0, 0, 2, 5, 9, 12, 8, 10, 7, 6, 9, 11, 14, 20, 25, 31, 40, 55, 30]")
    val values: List<Int>,
    @field:Schema(description = "밝힐 칸 번호(0부터). bar24는 시, bar12는 달-1입니다.", example = "22")
    val highlight: Int,
) {
    companion object {
        fun from(chart: RecapStatChartResult): StatChartResponse = StatChartResponse(chart.type, chart.values, chart.highlight)
    }
}
