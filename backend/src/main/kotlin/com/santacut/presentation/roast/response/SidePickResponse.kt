package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapSidePick
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "요약 카드의 착한 짓·나쁜 짓 칸. 덱의 첫 착한 짓(또는 나쁜 짓) 카드 값을 그대로 옮긴 것입니다. quote와 chip_text 가운데 하나는 늘 있습니다.")
data class SidePickResponse(
    @field:Schema(description = "상 이름(8자 이하). 그 카드의 label과 같습니다.", example = "감사장인상")
    val label: String,
    @field:Schema(description = "본인 말풍선(이름 가림, 20자 이하). 통계 카드면 null이고, 그때는 chip_text를 크게 씁니다.", nullable = true, example = "고마워 진짜 덕분이야")
    val quote: String?,
    @field:JsonProperty("chip_text")
    @field:Schema(description = "서버 칩 글자. 칩이 빠진 카드면 null입니다.", nullable = true, example = "'고마워' 55번")
    val chipText: String?,
) {
    companion object {
        fun from(pick: RecapSidePick): SidePickResponse = SidePickResponse(pick.label, pick.quote, pick.chipText)
    }
}
