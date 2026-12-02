package com.santacut.domain.analysis.model

import com.santacut.domain.analysis.model.AnalysisProgress.ANALYZING
import com.santacut.domain.analysis.model.AnalysisProgress.FAILED
import com.santacut.domain.analysis.model.AnalysisProgress.QUEUED
import com.santacut.domain.analysis.model.AnalysisProgress.RANKING_PENDING
import com.santacut.domain.analysis.model.AnalysisProgress.RECAP
import com.santacut.domain.analysis.model.AnalysisProgress.SUCCEEDED
import com.santacut.domain.analysis.model.AnalysisProgress.VALIDATING
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * 최소 노출 시간이 지나기 전에는 준비된 단계를 시간에 맞춘 진행 단계로 바꿔 보여 주고, 실패와 진행 중인 실제 단계는 그대로 두는지 확인한다.
 */
class AnalysisPacingTest {
    private val pacing = AnalysisPacing(Duration.ofSeconds(12))
    private val createdAt = Instant.parse("2026-12-02T00:00:00Z")

    @Test
    fun `준비된 단계는 최소 노출 시간 동안 VALIDATING, ANALYZING, RECAP 순으로 보여 준다`() {
        assertEquals(VALIDATING, pace(0, SUCCEEDED))
        assertEquals(VALIDATING, pace(1_999, SUCCEEDED))
        assertEquals(ANALYZING, pace(2_000, SUCCEEDED))
        assertEquals(ANALYZING, pace(7_199, RANKING_PENDING))
        assertEquals(RECAP, pace(7_200, RANKING_PENDING))
        assertEquals(RECAP, pace(11_999, SUCCEEDED))
    }

    @Test
    fun `최소 노출 시간이 지나면 실제 단계를 보여 준다`() {
        assertEquals(SUCCEEDED, pace(12_000, SUCCEEDED))
        assertEquals(RANKING_PENDING, pace(30_000, RANKING_PENDING))
    }

    @Test
    fun `실패는 기다리지 않고 바로 보여 준다`() {
        assertEquals(FAILED, pace(500, FAILED))
        assertNull(nextChangeAt(500, FAILED))
    }

    @Test
    fun `진행 중인 실제 단계는 바꾸지 않는다`() {
        assertEquals(QUEUED, pace(9_000, QUEUED))
        assertEquals(ANALYZING, pace(500, ANALYZING))
        assertNull(nextChangeAt(500, ANALYZING))
    }

    @Test
    fun `최소 노출 시간이 0이면 늦추지 않는다`() {
        val off = AnalysisPacing(Duration.ZERO)

        assertEquals(SUCCEEDED, off.pace(createdAt, createdAt, SUCCEEDED))
        assertNull(off.nextChangeAt(createdAt, createdAt, SUCCEEDED))
    }

    @Test
    fun `늦춰 보여 주는 동안 다음 단계가 바뀌는 시각을 알려 준다`() {
        assertEquals(at(2_000), nextChangeAt(500, SUCCEEDED))
        assertEquals(at(7_200), nextChangeAt(2_000, SUCCEEDED))
        assertEquals(at(12_000), nextChangeAt(8_000, RANKING_PENDING))
        assertNull(nextChangeAt(12_000, SUCCEEDED))
    }

    @Test
    fun `최소 노출 시간이 짧아도 다음 시각은 앞으로만 간다`() {
        val short = AnalysisPacing(Duration.ofSeconds(1))

        assertEquals(VALIDATING, short.pace(createdAt, at(700), SUCCEEDED))
        assertEquals(at(1_000), short.nextChangeAt(createdAt, at(700), SUCCEEDED))
        assertEquals(SUCCEEDED, short.pace(createdAt, at(1_000), SUCCEEDED))
    }

    private fun pace(elapsedMs: Long, real: AnalysisProgress): AnalysisProgress = pacing.pace(createdAt, at(elapsedMs), real)

    private fun nextChangeAt(elapsedMs: Long, real: AnalysisProgress): Instant? = pacing.nextChangeAt(createdAt, at(elapsedMs), real)

    private fun at(elapsedMs: Long): Instant = createdAt.plusMillis(elapsedMs)
}
