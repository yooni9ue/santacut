package com.santacut.domain.roast.model

import com.santacut.TestRecapStats
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 리캡 16차 보조 사실: 카드마다 많아야 세 줄, 한 사실은 덱에서 두 장까지, 그 카드가 보여 준 사실과 대표 입버릇은 싣지 않는다. */
class RecapDetailsTest {
    private val pool = listOf(
        detail("peak_hour", "피크 밤 11시 · 120개", RecapStatKind.TIME),
        detail("weekend_ratio", "주말 41%", RecapStatKind.TIME),
        detail("busiest_month", "피크 달 8월 · 40개", RecapStatKind.DAYS),
        detail("active_days", "출석 187일", RecapStatKind.DAYS),
        detail("phrase_ppalli", "'빨리' 41번", RecapStatKind.HABIT),
        detail("room_rank", "이 방 5명 중 1위", null),
    )

    @Test
    fun `카드 종류에 어울리는 사실을 먼저 싣고 그 카드가 보여 준 사실은 싣지 않는다`() {
        val details = RecapDetails(pool, emptyList())

        val time = details.next(RecapStatKind.TIME, setOf("peak_hour"))
        assertEquals("주말 41%", time.first(), "16차 리뷰 L5: 어울리는 종류가 먼저다")
        assertTrue("피크 밤 11시 · 120개" !in time, "시간대 카드가 이미 보여 준 피크 시각은 싣지 않는다")
        assertTrue(time.size <= RecapDetails.MAX_PER_CARD)
    }

    @Test
    fun `18차 - 다른 자리에 이미 나온 사실은 싣지 않고 보조 사실끼리도 한 번만 싣는다`() {
        val details = RecapDetails(pool, listOf("active_days", "busiest_month"))

        val first = details.next(RecapStatKind.DAYS, emptySet())
        val second = details.next(RecapStatKind.DAYS, emptySet())
        assertTrue("출석 187일" !in first + second)
        assertEquals(0, (first + second).count { line -> line == "피크 달 8월 · 40개" })
        assertEquals((first + second).size, (first + second).distinct().size)
    }

    @Test
    fun `대표 입버릇을 품은 사실은 싣지 않는다`() {
        val lines = RecapDetails(pool, emptyList(), setOf("빨리")).next(RecapStatKind.HABIT, emptySet())

        assertTrue(lines.none { line -> "빨리" in line }, lines.toString())
    }

    @Test
    fun `16차 리뷰 M5 - 헤비 사용자 덱 전체에서 보조 사실은 카드마다 세 줄 이하이고 같은 사실이 두 장을 넘지 않는다`() {
        val builder = TestRecapStats.builderOf(TestRecapStats.heavy)
        val stats = builder.cards(true, SEED, MAX_STATS).toList()
        val details = RecapDetails(builder.detailFacts(), stats.flatMap(RecapStat::coveredKeys))
        val numbers = details.next(null, setOf("message_count"))
        val perCard = listOf(numbers) + stats.map { stat -> details.next(stat.kind, stat.coveredKeys()) }

        assertTrue(perCard.all { lines -> lines.size <= RecapDetails.MAX_PER_CARD }, perCard.toString())
        assertTrue(perCard.drop(1).all { lines -> lines.size >= RecapDetails.MIN_PER_CARD }, "기록 카드마다 보조 사실이 두 줄 이상이다: $perCard")
        val keyOf = builder.detailFacts().associate { detail -> detail.fact.trait to detail.fact.metricKey }
        val cardsPerKey = (stats.map(RecapStat::coveredKeys) + perCard.map { lines -> lines.mapNotNull(keyOf::get).toSet() })
            .flatMap { keys -> keys }.groupingBy { key -> key }.eachCount()
        assertTrue(cardsPerKey.values.all { count -> count <= RecapDetails.MAX_CARDS_PER_FACT }, cardsPerKey.toString())
        assertTrue(perCard.flatten().all { line -> line.length <= RecapDetailFacts.MAX_LENGTH }, perCard.toString())
    }

    private fun detail(key: String, trait: String, kind: RecapStatKind?): RecapDetail = RecapDetail(RecapFact(key, key, trait, trait), kind)

    companion object {
        private const val SEED = 7
        private const val MAX_STATS = 5
    }
}
