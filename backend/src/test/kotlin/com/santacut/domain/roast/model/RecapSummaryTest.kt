package com.santacut.domain.roast.model

import com.santacut.TestRecapStats
import com.santacut.domain.dossier.model.DossierStats
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 캐릭터 특징과 결론 요약 칸. 덱의 기록 카드가 이미 보여 준 사실은 되도록 되풀이하지 않고, 숫자는 모두 집계 값 그대로다. */
class RecapSummaryTest {
    @Test
    fun `헤비 사용자는 기록 카드 셋이 말하지 않은 최장 연속과 덧붙는 사실로 특징과 요약 칸을 채운다`() {
        val summary = summaryOf(TestRecapStats.heavy, RecapNumbers(3_412, null, 23), shownLimit = 3)

        assertEquals(listOf("최장 23일 연속", "ㅋㅎ 4,210개", "최고 17연타"), summary.traits())
        assertEquals(
            listOf("말풍선" to "3,412개", "최장 연속" to "23일", "올해 ㅋㅎ" to "4,210개", "최고 연타" to "17연타"),
            summary.highlights().map { fact -> fact.label to fact.value },
        )
    }

    @Test
    fun `특징과 요약 칸은 덱에 실은 기록 카드의 사실과 날짜 카드가 덧붙여 말한 출석·요일을 되풀이하지 않는다`() {
        val builder = TestRecapStats.builderOf(TestRecapStats.heavy)
        val shown = builder.cards(true, SEED, 3)
        val summary = summaryOf(TestRecapStats.heavy, RecapNumbers(3_412, null, 23), shownLimit = 3)
        val covered = shown.coveredKeys()

        assertTrue(summary.highlights().none { fact -> fact.metricKey in covered })
        assertTrue(summary.traits().none { trait -> trait in shown.toList().map(RecapStat::trait) })
        assertTrue("active_days" in covered && RecapExtraFacts.TOP_WEEKDAY_KEY in covered)
    }

    @Test
    fun `자리가 모자라 싣지 못한 기록 카드를 특징에 먼저 쓴다`() {
        val summary = summaryOf(TestRecapStats.heavy, RecapNumbers(3_412, null, 23), shownLimit = 1)

        assertEquals(listOf("밤 11시 출몰", "하루 214개", "최장 23일 연속"), summary.traits())
    }

    @Test
    fun `덧붙는 사실이 모자라면 기록 카드 사실로 채우고 조서 숫자가 없으면 요약 칸은 비운다`() {
        val onlyStats = RecapSummary(TestRecapStats.builderOf(TestRecapStats.heavy).cards(true, SEED, 3), RecapStats.EMPTY, null, emptyList())

        assertEquals(listOf("밤 11시 출몰", "'ㄱㄱ' 141번", "하루 214개"), onlyStats.traits())
        assertTrue(onlyStats.highlights().isEmpty())
    }

    @Test
    fun `덧붙는 사실의 숫자는 집계 값 그대로이고 값이 없으면 뺀다`() {
        val facts = RecapExtraFacts.of(TestRecapStats.heavy)

        assertEquals(
            listOf("출석 187일", "주로 금요일 출몰", "ㅋㅎ 4,210개", "최고 17연타", "평균 11자"),
            facts.map(RecapFact::trait),
        )
        assertTrue(RecapExtraFacts.of(TestRecapStats.quiet).none { fact -> fact.metricKey == "laugh_density" })
        facts.forEach { fact ->
            assertTrue(fact.trait.length <= RecapStat.MAX_TRAIT_LENGTH && fact.value.length <= RecapStat.MAX_BIG_VALUE_LENGTH, fact.toString())
            assertTrue(fact.label.length <= RecapStat.MAX_LABEL_LENGTH, fact.label)
        }
    }

    private fun summaryOf(stats: DossierStats, numbers: RecapNumbers, shownLimit: Int): RecapSummary {
        val builder = TestRecapStats.builderOf(stats)
        val all = builder.cards(true, SEED, RecapStatKind.entries.size)
        val shown = all.limitedTo(shownLimit)
        return RecapSummary(shown, all.except(shown), numbers, builder.extraFacts())
    }

    companion object {
        private const val SEED = 7
    }
}
