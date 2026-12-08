package com.santacut.presentation.roast.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "리캡 보고서 인용 블록 하나. 본인 말풍선(이름 가림)을 서버가 채웁니다.")
data class ReportQuoteResponse(
    @field:Schema(description = "말풍선 글(이름 가림, 근거 카드 quote와 같은 규칙)", example = "빨리 와 ㅋㅋ")
    val text: String,
    @field:Schema(description = "인용 아래 짧은 설명(40자 이하). 없으면 null입니다.", nullable = true, example = "3월, 모임 날짜를 정하던 중")
    val note: String?,
)
