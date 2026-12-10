package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "리캡 보고서 인용 블록 하나. 본인 말풍선(이름 가림)을 서버가 채웁니다.")
data class ReportQuoteResponse(
    @field:Schema(description = "말풍선 글(이름 가림, 근거 카드 quote와 같은 규칙). 2026-12-11(#231)부터 근거 카드처럼 20자에서 자르지 않고 80자까지 싣습니다.", example = "빨리 와 ㅋㅋ")
    val text: String,
    @field:Schema(description = "인용 아래 짧은 설명(40자 이하). 없으면 null입니다.", nullable = true, example = "3월, 모임 날짜를 정하던 중")
    val note: String?,
    @field:Schema(description = "이름을 ○○로 가린 인용인지. 참이면 화면이 '이름은 가렸어요'를 붙입니다. 가림 규칙은 참여자 이름과 이름 줄기+호칭('민지님')만 가립니다.", example = "false")
    val masked: Boolean,
    @field:Schema(
        description = "말한 사람(2026-12-11 #231 추가). 보고서 인용은 본인 줄만 고르므로 '본인'입니다. 개인정보 보호로 참여자 이름은 싣지 않습니다. 이 값이 생기기 전 보고서면 null입니다.",
        nullable = true,
        example = "본인",
    )
    val speaker: String?,
    @field:JsonProperty("sent_at")
    @field:Schema(
        description = "그 말풍선을 보낸 한국 시각 yyyy-MM-dd HH:mm(2026-12-11 #231 추가). 모르거나 이 값이 생기기 전 보고서면 null입니다.",
        nullable = true,
        example = "2026-03-14 21:05",
    )
    val sentAt: String?,
)
