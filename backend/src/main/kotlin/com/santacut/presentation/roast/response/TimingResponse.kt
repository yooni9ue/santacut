package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapTimingResult
import io.swagger.v3.oas.annotations.media.Schema

data class TimingResponse(
    @field:JsonProperty("scored_ms")
    @field:Schema(description = "서버가 분석 작업을 받은 때(파일 업로드·제출 수락)부터 점수가 나올 때까지 걸린 시간(밀리초)", example = "6420")
    val scoredMs: Long,
    @field:JsonProperty("report_ms")
    @field:Schema(
        description = "서버가 분석 작업을 받은 때부터 리캡(카드 문장과 장문 보고서)을 다 쓸 때까지 걸린 시간(밀리초). 아직 쓰는 중이거나 대기 시간이 지나 끝났으면 null입니다.",
        example = "48210",
        nullable = true,
    )
    val reportMs: Long?,
) {
    companion object {
        fun from(result: RecapTimingResult): TimingResponse = TimingResponse(result.scoredMillis, result.reportMillis)
    }
}
