package com.santacut.domain.roast.model

import com.santacut.domain.analysis.model.Assessment
import java.time.Duration
import java.time.Instant

/**
 * 서버가 잰 리캡 생성 시간. 모두 분석 작업을 받은 시각([Assessment.acceptedAt])부터 센 밀리초다.
 *
 * @property scoredMillis 점수가 나올 때까지(평가 저장 시각까지)
 * @property reportMillis 장문 보고서를 다 쓸 때까지(이슈 #231). 결과 화면이 보고서만 기다리므로 카드 문장(작가)은 세지 않는다.
 *   아직 쓰는 중이거나 보고서 대기 시간이 지나 끝났거나, 보여 줄 보고서가 없으면(꺼짐·실패) null이다.
 */
data class RecapTiming(
    val scoredMillis: Long,
    val reportMillis: Long?,
) {
    companion object {
        /**
         * [assessment]와 보고서 완성 시각 [reportSettledAt]으로 잰다. 보고서 완성 시각이 생기기 전 결과면 리캡 완성 시각 [settledAt]으로 잰다.
         * 보여 줄 보고서가 없으면([reported]가 거짓) 보고서 시간은 null이다. 보고서를 부르지 않았을 때 저장 시각을 보고서 완성으로 잘못 보이지 않게 한다.
         * 받은 시각을 모르는 옛 평가면 null이다.
         */
        fun of(assessment: Assessment, settledAt: Instant?, reportSettledAt: Instant? = null, reported: Boolean = true): RecapTiming? {
            val acceptedAt = assessment.acceptedAt ?: return null
            return RecapTiming(
                Duration.between(acceptedAt, assessment.createdAt).toMillis(),
                (reportSettledAt ?: settledAt)?.takeIf { reported }?.let { settled -> Duration.between(acceptedAt, settled).toMillis() },
            )
        }
    }
}
