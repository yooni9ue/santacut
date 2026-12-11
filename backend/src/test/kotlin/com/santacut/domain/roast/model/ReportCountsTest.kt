package com.santacut.domain.roast.model

import com.santacut.TestDossiers
import com.santacut.TestDossiers.selves
import com.santacut.domain.analysis.model.AnalysisScope
import com.santacut.domain.analysis.model.SpeakerCounts
import org.junit.jupiter.api.Test
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 이슈 #217 보고서 작가에게 주는 분석 기간 전체 숫자(count_facts). */
class ReportCountsTest {
    @Test
    fun `메시지 수·화자별 수·물음표·한 번 이상 쓴 입버릇 횟수를 전체 기간으로 싣고 셈 규칙을 함께 준다`() {
        val stats = TestDossiers.tally(selves(listOf("밥 ㄱ?", "ㄱㄱ", "ㅇㅋㅇㅋ", "사진")), TestDossiers.readReal()).stats.copy(scope = SCOPE)

        val counts = assertNotNull(ReportCounts.of(stats))

        val expected = listOf(
            "분석 기간 전체 말풍선 7개", "본인 말풍선 4개(사진·이모티콘 포함)", "본인 글 말풍선 3개(사진·이모티콘 제외)", "물음표 든 본인 말풍선 1개 · 25.0%",
            "본인 말풍선 4개", "상대 말풍선 3개",
        )
        assertEquals(expected, counts.facts.take(expected.size))
        assertTrue("'ㅇㅋ' 2번" in counts.facts, counts.facts.toString())
        assertTrue("'ㅇㅋㅇㅋ' 1번" in counts.facts, counts.facts.toString())
        assertTrue("'ㄱ?' 1번" in counts.facts, counts.facts.toString())
        assertTrue(counts.rule.contains("transcript와 contexts는 일부만 뽑은 말풍선이라"))
    }

    @Test
    fun `조서 집계가 없으면 싣지 않는다`() {
        assertNull(ReportCounts.of(null))
    }

    companion object {
        private val SCOPE = AnalysisScope(
            7, LocalDate.of(2026, 1, 16), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 7),
            7, 4, false, 7, 4, SpeakerCounts.of(listOf(null, null, null, null, "상대", "상대", "상대")),
        )
    }
}
