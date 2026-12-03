package com.santacut.presentation.roast.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "결론 카드 요약 칸 하나")
data class HighlightResponse(
    @field:Schema(description = "칸 이름", example = "출몰")
    val label: String,
    @field:Schema(description = "큰 값(서버가 센 숫자와 단위)", example = "밤 11시")
    val value: String,
)
