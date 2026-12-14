package com.santacut.application.roast.result

import com.santacut.domain.roast.model.RecapTiming

/**
 * 서버가 잰 리캡 생성 시간(분석 작업을 받은 때부터 센 밀리초).
 *
 * @property scoredMillis 점수가 나올 때까지
 * @property reportMillis 장문 보고서를 다 쓸 때까지. 아직이거나 보고서 대기 시간이 지나 끝났거나 보고서가 없으면(꺼짐·실패) null이다.
 */
data class RecapTimingResult(
    val scoredMillis: Long,
    val reportMillis: Long?,
) {
    companion object {
        fun from(timing: RecapTiming): RecapTimingResult = RecapTimingResult(timing.scoredMillis, timing.reportMillis)
    }
}
