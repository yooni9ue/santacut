package com.santacut.domain.roast.model

import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.LowConfidenceDimensions
import com.santacut.domain.analysis.model.ScoreComponents
import com.santacut.domain.analysis.model.ScoreDimension
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReportDimensionTest {
    private val components = ScoreComponents(listOf(BigDecimal("80"), BigDecimal("90"), BigDecimal("55"), BigDecimal("60")))

    @Test
    fun `근거 부족 항목에는 low_confidence 표시를 달아 보고서 작가 입력에 싣고 나머지는 싣지 않는다`() {
        val dimensions = ReportDimension.allOf(components, LowConfidenceDimensions(listOf(ScoreDimension.RESPECTFUL_COMMUNICATION)))

        assertEquals(listOf(false, false, true, false), dimensions.map(ReportDimension::lowConfidence))
        assertTrue(TestRoasts.mapper.writeValueAsString(dimensions[2]).contains("\"low_confidence\":true"))
        assertFalse(TestRoasts.mapper.writeValueAsString(dimensions[0]).contains("low_confidence"))
    }
}
