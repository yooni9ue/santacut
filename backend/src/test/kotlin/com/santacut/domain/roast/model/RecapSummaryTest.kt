package com.santacut.domain.roast.model

import com.santacut.TestRecapStats
import com.santacut.domain.dossier.model.DossierStats
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 캐릭터 특징과 결론 요약 칸. 덱의 기록 카드가 이미 보여 준 사실은 되도록 되풀이하지 않고, 숫자는 모두 집계 값 그대로다. */
class RecapSummaryTest {
    @Test
    fun `15차 - 헤비 사용자는 요약 칸에 최장 연속과 덧붙는 사실을, 특징에는 요약 칸에 없는 사실을 싣는다`() {
        val summary = summaryOf(TestRecapStats.heavy, RecapNumbers(3_412, null, 23), shownLimit = 3)

        assertEquals(listOf("최고 17연타", "평균 11자", "밤 11시 출몰"), summary.traits(), "숫자 카드의 최장 연속은 요약 칸에만 한 번 더 싣는다")
        assertEquals(
            listOf("말풍선" to "3,412개", "최장 연속" to "23일", "올해 ㅋㅎ" to "4,210개", "입버릇" to "'진짜' 31번"),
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
        assertTrue(summary.traits().none { trait -> trait in summary.highlights().map(RecapFact::trait) }, "한 사실은 두 장까지만 나온다")
        assertTrue("active_days" in covered && RecapExtraFacts.TOP_WEEKDAY_KEY in covered)
    }

    @Test
    fun `자리가 모자라 싣지 못한 기록 카드를 요약 칸에 먼저 쓰고 특징은 그다음 사실이다`() {
        val summary = summaryOf(TestRecapStats.heavy, RecapNumbers(3_412, null, 23), shownLimit = 1)

        assertEquals(listOf("3,412개", "23일", "밤 11시", "하루 214개"), summary.highlights().map(RecapFact::value))
        assertEquals(listOf("ㅋㅎ 4,210개", "'진짜' 31번", "출석 187일"), summary.traits())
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
            listOf("ㅋㅎ 4,210개", "'ㄱㄱ' 141번", "'진짜' 31번", "출석 187일", "주로 금요일 출몰", "최고 17연타", "평균 11자"),
            facts.map(RecapFact::trait),
        )
        assertTrue(RecapExtraFacts.of(TestRecapStats.quiet).none { fact -> fact.metricKey == "laugh_density" })
        facts.forEach { fact ->
            assertTrue(fact.trait.length <= RecapStat.MAX_TRAIT_LENGTH && fact.value.length <= RecapStat.MAX_BIG_VALUE_LENGTH, fact.toString())
            assertTrue(fact.label.length <= RecapStat.MAX_LABEL_LENGTH, fact.label)
        }
    }

    @Test
    fun `15차 - 대표 칩이 기록 카드나 근거 칩에 이미 있으면 되풀이로 보고 결론 대표 칩 자리에 요약 칸에 없는 사실을 준다`() {
        val builder = TestRecapStats.builderOf(TestRecapStats.heavy)
        val shown = builder.cards(true, SEED, 3)
        val habitKey = shown.toList().first { stat -> stat.kind == RecapStatKind.HABIT }.metricKey
        val repeated = RecapSummary(shown, RecapStats.EMPTY, RecapNumbers(3_412, null, 23), builder.extraFacts(), heroKey = habitKey)
        val viaChip = RecapSummary(shown, RecapStats.EMPTY, RecapNumbers(3_412, null, 23), builder.extraFacts(), setOf("phrase_nodap"), "phrase_nodap")
        val fresh = RecapSummary(shown, RecapStats.EMPTY, RecapNumbers(3_412, null, 23), builder.extraFacts(), heroKey = "phrase_nodap")

        assertTrue(repeated.repeatsHero())
        assertTrue(viaChip.repeatsHero())
        assertFalse(fresh.repeatsHero())
        val spare = assertNotNull(repeated.spareHeroFact())
        assertTrue(spare !in repeated.highlights().map(RecapFact::trait), spare)
    }

    @Test
    fun `15차 - 덧붙는 입버릇 사실은 근거 칩·대표 칩과 같은 입버릇이면 싣지 않고 가장 많이 보낸 시의 몫은 시간대 카드가 없을 때 싣는다`() {
        val builder = TestRecapStats.builderOf(TestRecapStats.heavy)
        val habitOnly = builder.cards(true, SEED, RecapStatKind.entries.size).limitedTo(1)
        val withChip = RecapSummary(habitOnly, RecapStats.EMPTY, RecapNumbers(3_412, null, 23), builder.extraFacts(), setOf("phrase_jinjja"))

        assertTrue((withChip.traits() + withChip.highlights().map(RecapFact::trait)).none { trait -> "'진짜'" in trait })
        val peak = RecapExtraFacts.of(TestRecapStats.heavy).firstOrNull { fact -> fact.metricKey == "peak_hour" }
        val share = TestRecapStats.heavy.clock.peakHourShare() ?: 0.0
        assertEquals(share >= PEAK_SHARE_FLOOR, peak != null, peak.toString())
    }

    private fun summaryOf(stats: DossierStats, numbers: RecapNumbers, shownLimit: Int): RecapSummary {
        val builder = TestRecapStats.builderOf(stats)
        val all = builder.cards(true, SEED, RecapStatKind.entries.size)
        val shown = all.limitedTo(shownLimit)
        return RecapSummary(shown, all.except(shown), numbers, builder.extraFacts())
    }

    companion object {
        private const val SEED = 7
        private const val PEAK_SHARE_FLOOR = 0.15
    }
}
