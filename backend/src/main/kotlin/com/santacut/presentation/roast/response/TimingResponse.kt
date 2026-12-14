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
        description = "서버가 분석 작업을 받은 때부터 장문 보고서를 다 쓸 때까지 걸린 시간(밀리초). 2026-12-11(#231)부터 카드 문장(작가) 시간은 세지 않습니다. " +
            "아직 쓰는 중이거나 보고서 대기 시간이 지나 끝났거나, 보고서가 없으면(2026-12-14부터 보고서 호출 기본 꺼짐, 실패·검증 탈락 포함) null입니다.",
        example = "48210",
        nullable = true,
    )
    val reportMs: Long?,
) {
    companion object {
        fun from(result: RecapTimingResult): TimingResponse = TimingResponse(result.scoredMillis, result.reportMillis)
    }
}
