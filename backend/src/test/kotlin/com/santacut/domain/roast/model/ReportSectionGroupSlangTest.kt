package com.santacut.domain.roast.model

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 보고서 묶음([ReportSectionGroup])마다 나눈 유행어 몫(recap-report 9판 slang_pool). 한 나누기 안에서 묶음끼리 겹치지 않고 팔레트를 빠짐없이 나눴는지 본다. */
class ReportSectionGroupSlangTest {
    @Test
    fun `나누기마다 묶음의 유행어 몫은 서로 겹치지 않고 합치면 팔레트 전부다`() {
        ReportGrouping.entries.forEach { grouping ->
            val pools = grouping.groups.map(ReportSectionGroup::slangPool)
            val all = pools.flatten()

            assertEquals(all.size, all.toSet().size, "${grouping.name} 묶음끼리 겹친 유행어: ${all.groupingBy { it }.eachCount().filterValues { count -> count > 1 }.keys}")
            assertEquals(ReportSectionGroup.SLANG_PALETTE.toSet(), all.toSet(), grouping.name)
            pools.forEach { pool -> assertTrue(pool.size >= 2, "묶음마다 고를 말이 둘은 있다: $pool") }
        }
        assertEquals(ReportSectionGroup.SLANG_PALETTE.size, ReportSectionGroup.SLANG_PALETTE.toSet().size)
    }

    @Test
    fun `세 묶음 나누기는 판결 묶음은 판정 말, 장부 묶음은 짓 말, 증거 묶음은 장면과 감사 말을 받는다`() {
        assertEquals(listOf("반박불가", "줴줴이야", "현타", "예?", "Remember November"), ReportSectionGroup.LEAD.slangPool)
        assertEquals(listOf("야르", "아뇨아뇨아뇨", "밤티", "뇌절", "억텐"), ReportSectionGroup.DEEDS.slangPool)
        assertEquals(listOf("아우라 파밍", "엄…", "라우럴", "아자스"), ReportSectionGroup.EVIDENCE.slangPool)
    }

    @Test
    fun `절마다 나누면 판결 절은 판정 말, 나쁜 짓 절은 놀림 말, 채점 절은 점수 말을 받는다`() {
        assertEquals(listOf("반박불가", "예?", "Remember November"), ReportSectionGroup.RULING.slangPool)
        assertEquals(listOf("밤티", "뇌절", "억텐"), ReportSectionGroup.NAUGHTY.slangPool)
        assertEquals(listOf("줴줴이야", "현타"), ReportSectionGroup.SCORES.slangPool)
    }
}
