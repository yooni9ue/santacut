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

        assertTrue(roast.complete(WRITTEN))
        assertFalse(roast.complete(RoastDraft("{\"later\":true}", WRITTEN_VERSION, "model")))

        assertEquals(WRITTEN.contentJson, roast.contentJson)
        assertEquals(WRITTEN_VERSION, roast.promptVersion)
        assertNull(roast.pendingSince)
        assertFalse(roast.isPendingAt(SAVED_AT))
    }

    @Test
    fun `장문 보고서도 부르면 작가 문장을 반영해도 보고서가 올 때까지 대기 중이고 보고서는 한 번만 반영한다`() {
        val roast = Roast.pending(assessment(), FALLBACK, SAVED_AT, reportPlanned = true)

        assertTrue(roast.complete(WRITTEN))
        assertTrue(roast.isPendingAt(SAVED_AT), "보고서를 기다리는 동안은 작가 문장이 와도 대기 중이다")
        assertTrue(roast.completeReport(REPORT_JSON))
        assertFalse(roast.completeReport("{\"later\":true}"))

        assertEquals(REPORT_JSON, roast.reportJson)
        assertNull(roast.reportPendingSince)
        assertFalse(roast.isPendingAt(SAVED_AT))
    }

    @Test
    fun `장문 보고서가 떨어지면 보고서 없이 대기만 끝내고, 대기 시간이 지나면 보고서를 기다리지 않는다`() {
        val failed = Roast.pending(assessment(), FALLBACK, SAVED_AT, reportPlanned = true)
        val slow = Roast.pending(assessment(), FALLBACK, SAVED_AT, reportPlanned = true)
        failed.complete(WRITTEN)
        slow.complete(WRITTEN)

        assertTrue(failed.completeReport(null))
        assertNull(failed.reportJson)
        assertFalse(failed.isPendingAt(SAVED_AT))
        assertFalse(slow.isPendingAt(SAVED_AT.plus(Roast.RECAP_WAIT)))
    }

    @Test
    fun `보고서를 부르지 않은 결과는 보고서를 반영하지 않고, 같은 입력 재사용은 저장한 보고서를 옮겨 적는다`() {
        val roast = Roast.pending(assessment(), FALLBACK, SAVED_AT, reportPlanned = true)
        roast.completeReport(REPORT_JSON)

        assertFalse(Roast.pending(assessment(), FALLBACK, SAVED_AT).completeReport(REPORT_JSON))
        assertEquals(REPORT_JSON, roast.copyFor(assessment(), SAVED_AT).reportJson)
    }

    @Test
    fun `바로 저장한 결과는 작가 문장을 기다리지 않는다`() {
        val roast = Roast.record(assessment(), WRITTEN, SAVED_AT)

        assertFalse(roast.isPendingAt(SAVED_AT))
        assertFalse(roast.complete(FALLBACK))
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
