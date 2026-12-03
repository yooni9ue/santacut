package com.santacut.domain.analysis.model

import java.time.Duration
import java.time.Instant

/**
 * 화면에 보여 줄 진행 단계를 최소 노출 시간만큼 늦춘다. 같은 대화를 다시 올리면 지난 결과를 다시 써서 1~2초 만에 끝나는데,
 * 그러면 산타 춤(진행 화면)이 번쩍 지나가 버린다. 실제 작업은 그대로 두고, 공개 상태만 작업을 만든 뒤 [minVisible]이 지나기 전에는
 * 준비된 단계(RANKING_PENDING, SUCCEEDED)를 숨기고 시간에 맞춘 진행 단계(VALIDATING → ANALYZING → RECAP)를 보여 준다.
 * 실패(FAILED)와 아직 진행 중인 실제 단계는 그대로 보여 준다. [minVisible]이 0이면 아무것도 늦추지 않는다.
 *
 * @property minVisible 작업 생성 시각부터 준비된 단계를 보여 주기까지 기다리는 최소 시간
 */
class AnalysisPacing(private val minVisible: Duration) {
    /** [now]에 보여 줄 진행 단계. [real]은 작업의 실제 진행 단계다. */
    fun pace(createdAt: Instant, now: Instant, real: AnalysisProgress): AnalysisProgress {
        if (!isHeld(createdAt, now, real)) return real
        val elapsed = Duration.between(createdAt, now)
        return when {
            elapsed < VALIDATING_SPAN -> AnalysisProgress.VALIDATING
            elapsed < analyzingUntil() -> AnalysisProgress.ANALYZING
            else -> AnalysisProgress.RECAP
        }
    }

    /**
     * 실제 단계가 그대로일 때 보여 줄 단계가 다음에 바뀌는 시각. 늦추고 있지 않으면 null이다.
     * 진행 상황 스트림은 이 시각에 상태를 다시 읽어 보낸다.
     */
    fun nextChangeAt(createdAt: Instant, now: Instant, real: AnalysisProgress): Instant? {
        if (!isHeld(createdAt, now, real)) return null
        return listOf(VALIDATING_SPAN, analyzingUntil(), minVisible)
            .map { offset -> createdAt.plus(offset) }
            .sorted()
            .first { boundary -> boundary.isAfter(now) }
    }

    private fun isHeld(createdAt: Instant, now: Instant, real: AnalysisProgress): Boolean =
        real in READY && now.isBefore(createdAt.plus(minVisible))

    private fun analyzingUntil(): Duration = minVisible.multipliedBy(ANALYZING_PERCENT).dividedBy(100)

    companion object {
        /** 준비된 단계. 화면은 이 단계를 보면 결과로 넘어간다. */
        private val READY = setOf(AnalysisProgress.RANKING_PENDING, AnalysisProgress.SUCCEEDED)
        private val VALIDATING_SPAN: Duration = Duration.ofSeconds(2)

        /** 최소 노출 시간 가운데 ANALYZING으로 보여 주는 끝 지점(%). 나머지는 RECAP이다. */
        private const val ANALYZING_PERCENT = 60L
    }
}
