package com.santacut.domain.roast.model

import com.santacut.domain.analysis.model.Assessment
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 작가 문장을 기다리는 팩폭 결과: 대기 시간 안에서만 대기 중이고, 작가 결과는 한 번만 반영한다. */
class RoastPendingTest {
    @Test
    fun `대체 문장으로 먼저 저장한 결과는 대기 시간 안에서만 작가 문장을 기다리는 중이다`() {
        val roast = Roast.pending(assessment(), FALLBACK, SAVED_AT)

        assertTrue(roast.isPendingAt(SAVED_AT.plus(Roast.RECAP_WAIT).minusSeconds(1)))
        assertFalse(roast.isPendingAt(SAVED_AT.plus(Roast.RECAP_WAIT)))
    }

    @Test
    fun `작가 결과를 반영하면 문장을 바꾸고 대기 표시를 지우며 두 번째 반영은 하지 않는다`() {
        val roast = Roast.pending(assessment(), FALLBACK, SAVED_AT)

        assertTrue(roast.complete(WRITTEN, SAVED_AT))
        assertFalse(roast.complete(RoastDraft("{\"later\":true}", WRITTEN_VERSION, "model"), SAVED_AT))

        assertEquals(WRITTEN.contentJson, roast.contentJson)
        assertEquals(WRITTEN_VERSION, roast.promptVersion)
        assertNull(roast.pendingSince)
        assertFalse(roast.isPendingAt(SAVED_AT))
    }

    @Test
    fun `장문 보고서 대기는 카드 대기와 따로 세어 작가 문장을 반영하면 카드는 끝나고 보고서는 한 번만 반영한다`() {
        val roast = Roast.pending(assessment(), FALLBACK, SAVED_AT, reportPlanned = true)

        assertTrue(roast.isPendingAt(SAVED_AT))
        assertTrue(roast.complete(WRITTEN, SAVED_AT))
        assertFalse(roast.isPendingAt(SAVED_AT), "보고서만 남으면 다 쓴 카드를 숨기지 않는다")
        assertTrue(roast.isReportPendingAt(SAVED_AT))
        assertTrue(roast.completeReport(REPORT_JSON, SAVED_AT))
        assertFalse(roast.completeReport("{\"later\":true}", SAVED_AT))

        assertEquals(REPORT_JSON, roast.reportJson)
        assertNull(roast.reportPendingSince)
        assertFalse(roast.isReportPendingAt(SAVED_AT))
    }

    @Test
    fun `장문 보고서가 떨어지면 보고서 없이 대기만 끝내고, 대기 시간이 지나면 보고서를 기다리지 않는다`() {
        val failed = Roast.pending(assessment(), FALLBACK, SAVED_AT, reportPlanned = true)
        val slow = Roast.pending(assessment(), FALLBACK, SAVED_AT, reportPlanned = true)
        failed.complete(WRITTEN, SAVED_AT)
        slow.complete(WRITTEN, SAVED_AT)

        assertTrue(failed.completeReport(null, SAVED_AT))
        assertNull(failed.reportJson)
        assertFalse(failed.isReportPendingAt(SAVED_AT))
        assertTrue(slow.isReportPendingAt(SAVED_AT.plus(Roast.RECAP_WAIT).minusSeconds(1)))
        assertFalse(slow.isReportPendingAt(SAVED_AT.plus(Roast.RECAP_WAIT)))
    }

    @Test
    fun `보고서를 부르지 않은 결과는 보고서를 반영하지 않고, 같은 입력 재사용은 저장한 보고서를 옮겨 적는다`() {
        val roast = Roast.pending(assessment(), FALLBACK, SAVED_AT, reportPlanned = true)
        roast.completeReport(REPORT_JSON, SAVED_AT)

        assertFalse(Roast.pending(assessment(), FALLBACK, SAVED_AT).completeReport(REPORT_JSON, SAVED_AT))
        assertEquals(REPORT_JSON, roast.copyFor(assessment(), SAVED_AT).reportJson)
        assertEquals(REPORT_JSON, Roast.record(assessment(), WRITTEN, SAVED_AT, REPORT_JSON).reportJson, "작가를 새로 부른 재사용도 지난 보고서를 옮겨 적는다")
    }

    @Test
    fun `지난 보고서가 없어 같은 입력 재사용 때 보고서를 새로 쓰면 옮겨 적은 결과가 보고서를 기다리고 반영된다`() {
        val copied = Roast.record(assessment(), WRITTEN, SAVED_AT).copyFor(assessment(), SAVED_AT, reportPlanned = true)
        val rewritten = Roast.record(assessment(), WRITTEN, SAVED_AT, reportPlanned = true)

        assertTrue(copied.isReportPendingAt(SAVED_AT))
        assertTrue(rewritten.isReportPendingAt(SAVED_AT))
        assertTrue(copied.completeReport(REPORT_JSON, SAVED_AT))
        assertEquals(REPORT_JSON, copied.reportJson)
        assertFalse(copied.isReportPendingAt(SAVED_AT))
    }

    @Test
    fun `대기 시간이 지나 완성본으로 보인 뒤에 온 작가 문장과 보고서는 반영하지 않아 리캡이 바뀌지 않는다`() {
        val roast = Roast.pending(assessment(), FALLBACK, SAVED_AT, reportPlanned = true)
        val late = SAVED_AT.plus(Roast.RECAP_WAIT)

        assertFalse(roast.complete(WRITTEN, late))
        assertFalse(roast.applyReportPart(ReportSectionGroup.RULING.keys(), REPORT_JSON, late))
        assertFalse(roast.completeReport(REPORT_JSON, late))
        assertFalse(roast.finishReport(late))

        assertEquals(FALLBACK.contentJson, roast.contentJson)
        assertNull(roast.reportJson)
        assertNull(roast.settledAt, "대기 시간이 지나 끝난 리캡은 완성 시각이 없다")
    }

    @Test
    fun `카드 문장과 보고서를 모두 반영한 시각을 리캡 완성 시각으로 남긴다`() {
        val roast = Roast.pending(assessment(), FALLBACK, SAVED_AT, reportPlanned = true)
        val written = SAVED_AT.plusSeconds(30)
        val reported = SAVED_AT.plusSeconds(45)

        roast.complete(WRITTEN, written)
        assertNull(roast.settledAt, "보고서가 남았으면 아직 완성이 아니다")
        roast.completeReport(REPORT_JSON, reported)

        assertEquals(reported, roast.settledAt)
        assertEquals(SAVED_AT, Roast.record(assessment(), WRITTEN, SAVED_AT).settledAt, "기다릴 것 없이 저장한 결과는 저장 시각이 완성 시각이다")
    }

    @Test
    fun `카드 문장을 아직 기다려도 보고서를 반영한 시각을 보고서 완성 시각으로 따로 남긴다`() {
        val roast = Roast.pending(assessment(), FALLBACK, SAVED_AT, reportPlanned = true)
        val reported = SAVED_AT.plusSeconds(8)

        assertNull(roast.reportSettledAt)
        assertTrue(roast.completeReport(REPORT_JSON, reported))

        assertEquals(reported, roast.reportSettledAt)
        assertNull(roast.settledAt, "카드 문장이 남았으면 리캡 완성은 아니다")
        assertTrue(roast.isPendingAt(reported))
    }

    @Test
    fun `보고서를 부르지 않은 결과는 저장 시각이 보고서 완성 시각이고 부르면 반영 전까지 없다`() {
        assertEquals(SAVED_AT, Roast.pending(assessment(), FALLBACK, SAVED_AT).reportSettledAt)
        assertEquals(SAVED_AT, Roast.record(assessment(), WRITTEN, SAVED_AT).reportSettledAt)
        assertEquals(SAVED_AT, Roast.record(assessment(), WRITTEN, SAVED_AT).copyFor(assessment(), SAVED_AT).reportSettledAt)
        assertNull(Roast.record(assessment(), WRITTEN, SAVED_AT, reportPlanned = true).reportSettledAt)
        assertNull(Roast.record(assessment(), WRITTEN, SAVED_AT).copyFor(assessment(), SAVED_AT, reportPlanned = true).reportSettledAt)
    }

    @Test
    fun `보고서 대기 시간이 지나 끝나면 보고서 완성 시각이 없다`() {
        val roast = Roast.pending(assessment(), FALLBACK, SAVED_AT, reportPlanned = true)

        assertFalse(roast.completeReport(REPORT_JSON, SAVED_AT.plus(Roast.RECAP_WAIT)))
        assertNull(roast.reportSettledAt)
    }

    @Test
    fun `바로 저장한 결과는 작가 문장을 기다리지 않는다`() {
        val roast = Roast.record(assessment(), WRITTEN, SAVED_AT)

        assertFalse(roast.isPendingAt(SAVED_AT))
        assertFalse(roast.isReportPendingAt(SAVED_AT))
        assertFalse(roast.complete(FALLBACK, SAVED_AT))
    }

    private fun assessment(): Assessment = mock(Assessment::class.java).also { assessment ->
        given(assessment.id).willReturn("assessment-1")
        given(assessment.userId).willReturn("user-1")
    }

    companion object {
        private const val REPORT_JSON = "{\"title\":\"보고서\"}"
        private val SAVED_AT: Instant = Instant.parse("2026-12-07T00:00:00Z")
        private const val WRITTEN_VERSION = 21
        private val FALLBACK = RoastDraft("{\"fallback\":true}", null, "")
        private val WRITTEN = RoastDraft("{\"ai\":true}", WRITTEN_VERSION, "gemini")
    }
}
