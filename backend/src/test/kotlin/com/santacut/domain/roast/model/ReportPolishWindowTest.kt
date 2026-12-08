package com.santacut.domain.roast.model

import org.junit.jupiter.api.Test
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 장문 보고서 윤문 시간: 리캡 대기에서 지난 시간과 여유를 뺀 남은 시간이 최소 윤문 시간 이상일 때만 윤문하고, 그 남은 시간까지만 기다린다. */
class ReportPolishWindowTest {
    @Test
    fun `최소 윤문 시간만큼 남았으면 보고서가 오래 걸렸어도 남은 시간까지 윤문을 기다린다`() {
        val elapsed = Duration.ofSeconds(60)

        val window = ReportPolishWindow.of(elapsed, Duration.ofSeconds(55))

        assertEquals(Roast.RECAP_WAIT.minus(elapsed).minus(ReportPolishWindow.MARGIN), window)
    }

    @Test
    fun `남은 시간이 최소 윤문 시간보다 적으면 윤문을 건너뛴다`() {
        assertNull(ReportPolishWindow.of(Duration.ofSeconds(85), Duration.ofSeconds(40)))
        assertNull(ReportPolishWindow.of(Roast.RECAP_WAIT, Duration.ZERO))
    }
}
