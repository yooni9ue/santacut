package com.santacut.domain.roast.model

import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.analysis.model.DataSource
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RecapTimingTest {
    @Test
    fun `작업을 받은 때부터 채점과 리캡 완성까지 걸린 밀리초를 잰다`() {
        val timing = RecapTiming.of(assessment(ACCEPTED_AT), ACCEPTED_AT.plusMillis(SETTLED_MILLIS))

        assertEquals(RecapTiming(SCORED_MILLIS, SETTLED_MILLIS), timing)
    }

    @Test
    fun `보고서 완성 시각이 있으면 카드 문장을 기다리지 않고 보고서까지 걸린 밀리초를 잰다`() {
        val timing = RecapTiming.of(assessment(ACCEPTED_AT), null, ACCEPTED_AT.plusMillis(REPORT_MILLIS))

        assertEquals(RecapTiming(SCORED_MILLIS, REPORT_MILLIS), timing)
        assertEquals(REPORT_MILLIS, RecapTiming.of(assessment(ACCEPTED_AT), ACCEPTED_AT.plusMillis(SETTLED_MILLIS), ACCEPTED_AT.plusMillis(REPORT_MILLIS))?.reportMillis)
    }

    @Test
    fun `리캡이 아직이면 완성 시간은 없고 받은 시각을 모르는 옛 평가는 재지 않는다`() {
        assertNull(RecapTiming.of(assessment(ACCEPTED_AT), null)?.reportMillis)
        assertNull(RecapTiming.of(assessment(null), ACCEPTED_AT))
    }

    @Test
    fun `보여 줄 보고서가 없으면 보고서 완성 시간을 싣지 않는다`() {
        val timing = RecapTiming.of(assessment(ACCEPTED_AT), ACCEPTED_AT.plusMillis(SETTLED_MILLIS), ACCEPTED_AT.plusMillis(REPORT_MILLIS), reported = false)

        assertEquals(RecapTiming(SCORED_MILLIS, null), timing)
    }

    private fun assessment(acceptedAt: Instant?): Assessment = Assessment(
        "assessment-1", "user-1", DataSource.KAKAO, SCORE, "판정", "한마디", "[]", ACCEPTED_AT.plusMillis(SCORED_MILLIS), acceptedAt = acceptedAt,
    )

    companion object {
        private val ACCEPTED_AT: Instant = Instant.parse("2026-12-10T00:00:00Z")
        private const val SCORED_MILLIS = 6_420L
        private const val SETTLED_MILLIS = 48_210L
        private const val REPORT_MILLIS = 9_870L
        private const val SCORE = 7063
    }
}
