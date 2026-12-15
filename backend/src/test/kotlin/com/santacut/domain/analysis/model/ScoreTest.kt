package com.santacut.domain.analysis.model

import com.santacut.domain.global.exception.ErrorCode
import com.santacut.domain.global.exception.SantaCutException
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ScoreTest {
    @Test
    fun `항목 점수에 30 25 25 20 가중치를 곱해 100분의 1점 단위 합계를 낸다`() {
        assertEquals(7600, Score.shrunk(scores("80", "90", "70", "60"), LowConfidenceDimensions.NONE, null).hundredths)
        assertEquals(10000, Score.shrunk(scores("100", "100", "100", "100"), LowConfidenceDimensions.NONE, null).hundredths)
        assertEquals(0, Score.shrunk(scores("0", "0", "0", "0"), LowConfidenceDimensions.NONE, null).hundredths)
    }

    @Test
    fun `항목 가중치 합은 100퍼센트라서 가중 합계가 100분의 1점 단위가 된다`() {
        assertEquals(ScoreDimension.TOTAL_WEIGHT, ScoreDimension.entries.sumOf { it.weight })
    }

    @Test
    fun `소수점 둘째 자리 점수도 합계에 그대로 반영한다`() {
        assertEquals(8245, Score.shrunk(scores("82.45", "82.45", "82.45", "82.45"), LowConfidenceDimensions.NONE, null).hundredths)
    }

    @Test
    fun `항목 점수가 0~100 범위를 벗어나면 점수 범위 오류다`() {
        assertScoreRejected(scores("100.01", "0", "0", "0"))
        assertScoreRejected(scores("-1", "0", "0", "0"))
    }

    @Test
    fun `합계 점수로 재미용 판정을 고른다`() {
        assertEquals(ScoreVerdict.GIFT_DEPARTED, Score.shrunk(scores("80", "90", "70", "60"), LowConfidenceDimensions.NONE, null).verdict())
    }

    @Test
    fun `근거 부족 항목을 빼는 공식이면 그 항목을 총점에서 빼고 남은 가중치로 다시 나누고 옛 공식 합계를 남긴다`() {
        val respectMissing = LowConfidenceDimensions(listOf(ScoreDimension.RESPECTFUL_COMMUNICATION))

        val score = Score.shrunk(scores("80", "90", "55", "60"), respectMissing, null, excludeLowConfidence = true)

        // 옛 공식: 80×30 + 90×25 + 55×25 + 60×20 = 7225, 새 공식: (80×30 + 90×25 + 60×20) × 100 ÷ 75 = 7800
        assertEquals(7800, score.hundredths)
        assertEquals(7225, score.hundredthsBefore)
    }

    @Test
    fun `근거 부족 항목이 없으면 새 공식 총점은 옛 공식 합계와 같다`() {
        val score = Score.shrunk(scores("80", "90", "70", "60"), LowConfidenceDimensions.NONE, null, excludeLowConfidence = true)

        assertEquals(7600, score.hundredths)
        assertEquals(7600, score.hundredthsBefore)
    }

    @Test
    fun `공식을 끄면 근거 부족 항목도 총점에 넣고 옛 공식 합계는 남기지 않는다`() {
        val respectMissing = LowConfidenceDimensions(listOf(ScoreDimension.RESPECTFUL_COMMUNICATION))

        val score = Score.shrunk(scores("80", "90", "55", "60"), respectMissing, null)

        assertEquals(7225, score.hundredths)
        assertNull(score.hundredthsBefore)
    }

    @Test
    fun `총점은 표시하는 소수 둘째 자리 항목 점수로 낸 가중 합이라 다시 계산하면 늘 같다`() {
        val random = Random(SEED)
        val respectMissing = LowConfidenceDimensions(listOf(ScoreDimension.RESPECTFUL_COMMUNICATION))
        repeat(SAMPLES) {
            val precise = List(ScoreDimension.entries.size) { BigDecimal(random.nextDouble(0.0, 100.0)) }
            val all = Score.shrunk(precise, LowConfidenceDimensions.NONE, null)
            val excluded = Score.shrunk(precise, respectMissing, null, excludeLowConfidence = true)

            assertEquals(all.components.weightedHundredths(), all.hundredths)
            assertEquals(excluded.components.weightedHundredthsWithout(respectMissing), excluded.hundredths)
            assertEquals(excluded.components.weightedHundredths(), excluded.hundredthsBefore)
        }
    }

    @Test
    fun `정밀 값의 가중 합이 반올림 경계를 넘어도 총점은 표시한 항목 점수의 가중 합이다`() {
        // 정밀 값 가중 합 5650.69, 표시 점수(70.00, 60.00, 50.00, 40.01) 가중 합 5650.2
        assertEquals(5650, Score.shrunk(scores("70.0049", "60.0049", "50.0049", "40.0149"), LowConfidenceDimensions.NONE, null).hundredths)
    }

    private fun assertScoreRejected(components: List<BigDecimal>) {
        val exception = assertFailsWith<SantaCutException> { Score.shrunk(components, LowConfidenceDimensions.NONE, null) }
        assertEquals(ErrorCode.AI_SCORE_OUT_OF_RANGE, exception.errorCode)
    }

    private fun scores(vararg values: String): List<BigDecimal> = values.map(::BigDecimal)

    companion object {
        private const val SEED = 20261215L
        private const val SAMPLES = 2_000
    }
}
