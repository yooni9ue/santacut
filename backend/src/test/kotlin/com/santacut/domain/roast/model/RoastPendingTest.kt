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
        private val SAVED_AT: Instant = Instant.parse("2026-12-07T00:00:00Z")
        private const val WRITTEN_VERSION = 21
        private val FALLBACK = RoastDraft("{\"fallback\":true}", null, "")
        private val WRITTEN = RoastDraft("{\"ai\":true}", WRITTEN_VERSION, "gemini")
    }
}
