package com.santacut.domain.roast.model

import com.santacut.TestRecapStats
import com.santacut.domain.dossier.model.DossierStats
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 캐릭터 특징과 결론 요약 칸. 덱의 기록 카드가 이미 보여 준 사실은 되도록 되풀이하지 않고, 숫자는 모두 집계 값 그대로다. */
class RecapSummaryTest {
    @Test
    fun `15차 - 헤비 사용자는 요약 칸에 최장 연속과 덧붙는 사실을, 특징에는 요약 칸에 없는 사실을 싣는다`() {
        val summary = summaryOf(TestRecapStats.heavy, RecapNumbers(3_412, null, 23), shownLimit = 3)

        assertEquals(listOf("평균 11자", "밤 11시 출몰", "'ㄱㄱ' 141번"), summary.traits(), "숫자 카드의 최장 연속은 요약 칸에만 한 번 더 싣는다")
        assertEquals(
            listOf("말풍선" to "3,412개", "최장 연속" to "23일", "올해 ㅋㅎ" to "4,210개", "최고 연타" to "17연타", "불탄 날" to "하루 214개"),
            summary.highlights().map { fact -> fact.label to fact.value },
            "16차: 다섯째 칸부터는 특징에도 없는 사실(남으면 기록 카드 큰 값)로 채운다",
        )
    }

    @Test
    fun `특징과 요약 칸은 덱에 실은 기록 카드의 사실과 날짜 카드가 덧붙여 말한 출석·요일을 되풀이하지 않는다`() {
        val builder = TestRecapStats.builderOf(TestRecapStats.heavy)
        val shown = builder.cards(true, SEED, 3)
        val summary = summaryOf(TestRecapStats.heavy, RecapNumbers(3_412, null, 23), shownLimit = 3)
        val covered = shown.coveredKeys()

        assertTrue(summary.highlights().take(BASE_HIGHLIGHTS).none { fact -> fact.metricKey in covered }, "15차 앞 네 칸은 기록 카드 사실을 되풀이하지 않는다")
        assertTrue(summary.traits().none { trait -> trait in summary.highlights().map(RecapFact::trait) }, "한 사실은 두 장까지만 나온다")
        assertTrue("active_days" in covered && RecapExtraFacts.TOP_WEEKDAY_KEY in covered)
    }

    @Test
    fun `자리가 모자라 싣지 못한 기록 카드를 요약 칸에 먼저 쓰고 특징은 그다음 사실이다`() {
        val summary = summaryOf(TestRecapStats.heavy, RecapNumbers(3_412, null, 23), shownLimit = 1)

        assertEquals(listOf("3,412개", "23일", "밤 11시", "하루 214개"), summary.highlights().take(BASE_HIGHLIGHTS).map(RecapFact::value))
        assertEquals(RecapSummary.MAX_HIGHLIGHTS, summary.highlights().size, "16차: 요약 칸은 여섯 칸까지 채운다")
        assertEquals(listOf("ㅋㅎ 4,210개", "출석 187일", "주로 금요일 출몰"), summary.traits(), "입버릇 카드 순위 줄의 '진짜'는 이미 보여 준 사실이다")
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
        val all = builder.cards(true, SEED, RecapStatKind.entries.size)
        val shown = all.limitedTo(1)
        val habitKey = shown.toList().single().metricKey
        val numbers = RecapNumbers(3_412, null, 23)
        val repeated = RecapSummary(shown, all.except(shown), numbers, builder.extraFacts(), heroKey = habitKey)
        val viaChip = RecapSummary(shown, all.except(shown), numbers, builder.extraFacts(), setOf("phrase_nodap"), "phrase_nodap")
        val fresh = RecapSummary(shown, all.except(shown), numbers, builder.extraFacts(), heroKey = "phrase_nodap")
        val fullDeck = RecapSummary(all.limitedTo(3), RecapStats.EMPTY, numbers, builder.extraFacts(), heroKey = habitKey)

        assertTrue(repeated.repeatsHero())
        assertTrue(viaChip.repeatsHero())
        assertFalse(fresh.repeatsHero())
        assertEquals("최고 17연타", repeated.spareHeroFact(), "요약 칸에도 특징에도 없는 사실이다")
        assertNull(fullDeck.spareHeroFact(), "남은 사실이 모두 두 장에 나왔으면 대표 칩 자리를 비운다")
    }

    @Test
    fun `15차 리뷰 - 입버릇을 포함해 한 사실은 기록 카드·요약 칸·특징·대표 칩 가운데 많아야 두 곳에 나온다`() {
        val builder = TestRecapStats.builderOf(TestRecapStats.heavy)
        val all = builder.cards(true, SEED, RecapStatKind.entries.size)
        listOf(1, 2, 3).forEach { limit ->
            val shown = all.limitedTo(limit)
            val summary = RecapSummary(shown, all.except(shown), RecapNumbers(3_412, null, 23), builder.extraFacts(), heroKey = shown.toList().first().metricKey)
            val places = shown.toList().map { stat -> stat.coveredKeys() } + listOf(
                summary.highlights().map(RecapFact::metricKey).toSet(),
                factKeysOf(summary.traits(), builder, all),
                factKeysOf(listOfNotNull(summary.spareHeroFact()), builder, all),
            )
            val counts = places.flatten().groupingBy { key -> key }.eachCount()
            assertTrue(counts.values.all { count -> count <= 2 }, "limit=$limit $counts")
        }
    }

    @Test
    fun `15차 - 덧붙는 입버릇 사실은 근거 칩·대표 칩과 같은 입버릇이면 싣지 않고 가장 많이 보낸 시의 몫은 시간대 카드가 없을 때 싣는다`() {
        val builder = TestRecapStats.builderOf(TestRecapStats.heavy)
        val habitOnly = builder.cards(true, SEED, RecapStatKind.entries.size).limitedTo(1)
        val withChip = RecapSummary(habitOnly, RecapStats.EMPTY, RecapNumbers(3_412, null, 23), builder.extraFacts(), setOf("phrase_jinjja"))

        assertTrue((withChip.traits() + withChip.highlights().map(RecapFact::trait)).none { trait -> "'진짜'" in trait })
        val lunch = TestRecapStats.quiet.copy(clock = TestRecapStats.quiet.clock.copy(hourly = LUNCH_HOURLY, peakHour = 12))
        val peakOf = { stats: DossierStats -> RecapExtraFacts.of(stats).firstOrNull { fact -> fact.metricKey == "peak_hour" }?.value }
        assertEquals("낮 12시 37%", peakOf(lunch))
        assertNull(peakOf(lunch.copy(volume = lunch.volume.copy(messageCount = 99))), "말풍선 100개 아래면 한 시간 몫을 싣지 않는다")
        assertNull(peakOf(lunch.copy(clock = lunch.clock.copy(hourly = FLAT_HOURLY))), "15%보다 고르게 퍼졌으면 싣지 않는다")
    }

    @Test
    fun `15차 리뷰 - 요약 칸에는 덧붙는 입버릇 사실을 하나까지만 싣는다`() {
        val builder = TestRecapStats.builderOf(TestRecapStats.heavy)
        val noHabit = builder.cards(true, SEED, RecapStatKind.entries.size).toList().filter { stat -> stat.kind != RecapStatKind.HABIT }
        val summary = RecapSummary(RecapStats(noHabit), RecapStats.EMPTY, RecapNumbers(3_412, null, 23), builder.extraFacts())

        assertEquals(1, summary.highlights().count { fact -> fact.metricKey.startsWith(PhraseFactSpec.KEY_PREFIX) }, summary.highlights().toString())
    }

    /** 특징 글 [traits]가 말하는 사실 key. 덧붙는 사실과 기록 카드 사실의 특징 글로 되짚는다. */
    private fun factKeysOf(traits: List<String>, builder: RecapStatBuilder, all: RecapStats): Set<String> {
        val facts = builder.extraFacts() + all.facts()
        return traits.mapNotNull { trait -> facts.firstOrNull { fact -> fact.trait == trait }?.metricKey }.toSet()
    }

    private fun summaryOf(stats: DossierStats, numbers: RecapNumbers, shownLimit: Int): RecapSummary {
        val builder = TestRecapStats.builderOf(stats)
        val all = builder.cards(true, SEED, RecapStatKind.entries.size)
        val shown = all.limitedTo(shownLimit)
        return RecapSummary(shown, all.except(shown), numbers, builder.extraFacts())
    }

    companion object {
        private const val BASE_HIGHLIGHTS = 4
        private const val SEED = 7
        private val LUNCH_HOURLY = List(24) { hour -> if (hour == 12) 46 else if (hour in 18..20) 26 else 0 }
        private val FLAT_HOURLY = List(24) { 5 }
    }
}
