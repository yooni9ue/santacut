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

/**
 * 묶음으로 나눠 쓰는 장문 보고서의 저장: 끝난 묶음의 절을 대기에서 빼고, 판결 묶음이 끝나야 보고서가 보이며, 남은 묶음 없이 끝내면 판결 묶음이 있을 때만 보고서를 남긴다.
 */
class RoastReportPartsTest {
    private val roast = Roast.pending(assessment(), FALLBACK, SAVED_AT, reportPlanned = true)

    @Test
    fun `아무 묶음도 끝나지 않았으면 모든 절을 쓰는 중이고 보고서는 보이지 않는다`() {
        assertEquals(ReportSectionKind.keys(), roast.pendingReportSectionsAt(SAVED_AT))
        assertNull(roast.visibleReportJson())
        assertFalse(roast.hasReportAt(SAVED_AT))
    }

    @Test
    fun `판결 묶음 전에 끝난 묶음은 저장하되 보이지 않고 판결 묶음이 끝나면 보이며 마지막 묶음에서 대기가 끝난다`() {
        assertTrue(roast.applyReportPart(ReportSectionGroup.DEEDS.keys(), DEEDS_JSON, SAVED_AT))
        assertNull(roast.visibleReportJson())
        assertEquals(ReportSectionKind.keys() - ReportSectionGroup.DEEDS.keys().toSet(), roast.pendingReportSectionsAt(SAVED_AT))

        assertTrue(roast.applyReportPart(ReportSectionGroup.LEAD.keys(), MERGED_JSON, SAVED_AT))
        assertEquals(MERGED_JSON, roast.visibleReportJson())
        assertEquals(ReportSectionGroup.EVIDENCE.keys(), roast.pendingReportSectionsAt(SAVED_AT))
        assertTrue(roast.isReportPendingAt(SAVED_AT))
        assertFalse(roast.hasReportAt(SAVED_AT), "아직 쓰는 중이면 같은 입력 재사용이 옮기지 않는다")

        assertFalse(roast.applyReportPart(ReportSectionGroup.LEAD.keys(), "{}", SAVED_AT), "끝난 묶음은 다시 반영하지 않는다")
        assertTrue(roast.applyReportPart(ReportSectionGroup.EVIDENCE.keys(), MERGED_JSON, SAVED_AT))
        assertFalse(roast.isReportPendingAt(SAVED_AT))
        assertTrue(roast.pendingReportSectionsAt(SAVED_AT).isEmpty())
        assertNull(roast.reportSectionsPending)
        assertTrue(roast.hasReportAt(SAVED_AT))
    }

    @Test
    fun `절마다 나눠 쓰면 판결 절이 끝나는 순간 보이고 채점 절을 기다리지 않는다`() {
        assertTrue(roast.applyReportPart(ReportSectionGroup.SCORES.keys(), DEEDS_JSON, SAVED_AT))
        assertNull(roast.visibleReportJson(), "판결 절 전에는 보이지 않는다")

        assertTrue(roast.applyReportPart(ReportSectionGroup.RULING.keys(), MERGED_JSON, SAVED_AT))
        assertEquals(MERGED_JSON, roast.visibleReportJson())
        assertEquals(listOf("nice", "naughty", "scenes", "advice"), roast.pendingReportSectionsAt(SAVED_AT))
        assertTrue(ReportPart(ReportSectionGroup.RULING, null).dropsReport())
        assertFalse(ReportPart(ReportSectionGroup.SCORES, null).dropsReport())
    }

    @Test
    fun `남은 묶음 없이 끝내면 판결 묶음이 끝났을 때만 합친 보고서를 남긴다`() {
        roast.applyReportPart(ReportSectionGroup.LEAD.keys(), MERGED_JSON, SAVED_AT)
        assertTrue(roast.finishReport(SAVED_AT))
        assertEquals(MERGED_JSON, roast.reportJson)
        assertNull(roast.reportPendingSince)

        val withoutLead = Roast.pending(assessment(), FALLBACK, SAVED_AT, reportPlanned = true)
        withoutLead.applyReportPart(ReportSectionGroup.DEEDS.keys(), DEEDS_JSON, SAVED_AT)
        assertTrue(withoutLead.finishReport(SAVED_AT))
        assertNull(withoutLead.reportJson)
        assertFalse(withoutLead.finishReport(SAVED_AT))
    }

    @Test
    fun `마지막 묶음이 끝나야 보고서 완성 시각을 남기고 카드 문장이 남았으면 리캡 완성 시각은 없다`() {
        val partDone = SAVED_AT.plusSeconds(5)
        val lastDone = SAVED_AT.plusSeconds(9)

        roast.applyReportPart(ReportSectionGroup.LEAD.keys(), MERGED_JSON, partDone)
        assertNull(roast.reportSettledAt, "남은 묶음이 있으면 아직이다")
        roast.applyReportPart(ReportSectionGroup.DEEDS.keys(), MERGED_JSON, lastDone)
        roast.applyReportPart(ReportSectionGroup.EVIDENCE.keys(), MERGED_JSON, lastDone)

        assertFalse(roast.isReportPendingAt(lastDone))
        assertEquals(lastDone, roast.reportSettledAt)
        assertNull(roast.settledAt)
    }

    @Test
    fun `남은 묶음 없이 끝내도 보고서 완성 시각을 남긴다`() {
        val finished = SAVED_AT.plusSeconds(20)

        assertTrue(roast.finishReport(finished))

        assertEquals(finished, roast.reportSettledAt)
    }

    @Test
    fun `판결 묶음이 실패하면 보고서 없이 대기를 끝내고 뒤에 온 묶음은 반영하지 않는다`() {
        assertTrue(ReportPart(ReportSectionGroup.LEAD, null).dropsReport())
        assertFalse(ReportPart(ReportSectionGroup.DEEDS, null).dropsReport())
        assertTrue(roast.completeReport(null, SAVED_AT))

        assertFalse(roast.applyReportPart(ReportSectionGroup.DEEDS.keys(), DEEDS_JSON, SAVED_AT))
        assertNull(roast.reportJson)
        assertNull(roast.reportSectionsPending)
    }

    @Test
    fun `쓰는 중인 결과를 옮겨 적으면서 보고서를 새로 쓰면 합치던 보고서는 옮기지 않는다`() {
        roast.applyReportPart(ReportSectionGroup.LEAD.keys(), MERGED_JSON, SAVED_AT)

        val copied = roast.copyFor(assessment(), SAVED_AT, reportPlanned = true)

        assertNull(copied.reportJson)
        assertEquals(ReportSectionKind.keys(), copied.pendingReportSectionsAt(SAVED_AT))
    }

    private fun assessment(): Assessment = mock(Assessment::class.java).also { assessment ->
        given(assessment.id).willReturn("assessment-1")
        given(assessment.userId).willReturn("user-1")
    }

    companion object {
        private val SAVED_AT: Instant = Instant.parse("2026-12-07T00:00:00Z")
        private val FALLBACK = RoastDraft("{\"fallback\":true}", null, "")
        private const val DEEDS_JSON = "{\"title\":\"\",\"sections\":[{\"key\":\"nice\"}]}"
        private const val MERGED_JSON = "{\"title\":\"판결문\",\"sections\":[{\"key\":\"ruling\"}]}"
    }
}
