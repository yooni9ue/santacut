package com.santacut.domain.roast.model

import com.santacut.TestRecapStats
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.EmojiStats
import com.santacut.domain.dossier.model.EmojiTallies
import com.santacut.domain.dossier.model.EmojiTally
import com.santacut.domain.dossier.model.LaughStats
import com.santacut.domain.dossier.model.PhraseTallies
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 리캡 기록 카드(STAT). 조서 집계만으로 만들고, 비교는 카드에 찍힌 숫자 그대로 계산하며, 혼잣말은 숫자 없이 덱 안에서 겹치지 않는다. */
class RecapStatBuilderTest {
    @Test
    fun `헤비 사용자는 시간대, 입버릇, 날짜 카드를 덱 순서로 받는다`() {
        val stats = cardsOf(TestRecapStats.heavy)

        assertEquals(listOf(RecapStatKind.TIME, RecapStatKind.HABIT, RecapStatKind.DAYS), stats.map(RecapStat::kind))
    }

    @Test
    fun `시간대 카드는 가장 많이 보낸 시를 크게 찍고 비교는 그 비율과 같은 줄에 둔다`() {
        val time = cardOf(TestRecapStats.heavy, RecapStatKind.TIME)

        assertEquals("올해 가장 자주 출몰한 시간은…", time.teaser)
        assertEquals("밤 11시", time.bigValue)
        assertNull(time.comparison)
        assertEquals("새벽 비율 31% · 상위 1%급", time.secondaryLine)
        assertEquals(RecapStatChart("bar24", TestRecapStats.heavy.clock.hourly, 23), time.chart)
        assertEquals(RecapReveal.SLOT, time.reveal())
        assertEquals("peak_hour", time.metricKey)
    }

    @Test
    fun `입버릇 1위가 남들보다 튀면 제일 많이 친 입버릇으로 쓰고 비교는 찍힌 횟수로 계산한다`() {
        val habit = cardOf(TestRecapStats.heavy, RecapStatKind.HABIT)

        assertEquals("올해 제일 많이 친 입버릇은…", habit.teaser)
        assertEquals("'빨리' 141번", habit.bigValue)
        assertEquals(ChipNote.ofPhrase(false, 141, 3_412, PPALRI_BASELINE), habit.comparison)
        assertEquals("남들의 4.1배", habit.comparison)
        assertEquals("2위 '진짜' 31번", habit.secondaryLine)
        assertEquals("phrase_ppalri", habit.metricKey)
    }

    @Test
    fun `입버릇 1위가 흔한 말이면 1위를 가장 많이 친 말이라 부르지 않고 튀는 말을 시그니처 멘트로 쓴다`() {
        val habit = cardOf(TestRecapStats.average, RecapStatKind.HABIT)

        assertEquals("올해의 시그니처 멘트는…", habit.teaser)
        assertEquals("'ㄱ?' 12번", habit.bigValue)
        assertEquals("남들의 4.4배", habit.comparison)
        assertEquals("입버릇 1위는 '진짜' 40번", habit.secondaryLine)
    }

    @Test
    fun `둘이 나눈 대화는 남들 대신 보통 사람과 견주고 단톡 대신 갠톡이라 쓴다`() {
        val stats = TestRecapStats.builderOf(TestRecapStats.average).cards(false, SEED, LIMIT).toList()

        assertEquals("보통 사람의 4.4배", stats.single { stat -> stat.kind == RecapStatKind.HABIT }.comparison)
        stats.flatMap(::textsOf).forEach { text -> assertFalse("단톡" in text, text) }
        SEEDS.flatMap { seed -> TestRecapStats.builderOf(TestRecapStats.average).cards(false, seed, LIMIT).toList() }
            .flatMap { stat -> listOfNotNull(stat.comparison, stat.secondaryLine, stat.santaAside) }
            .forEach { text -> assertFalse("남들" in text, text) }
    }

    @Test
    fun `가장 불탄 날은 그날 개수와 달, 내 평소 대비 배수를 쓰고 그 달을 막대에서 밝힌다`() {
        val days = cardOf(TestRecapStats.heavy, RecapStatKind.DAYS)

        assertEquals("하루 214개", days.bigValue)
        assertTrue("8월" in days.caption, days.caption)
        assertEquals("내 평소의 12배", days.comparison)
        assertEquals("올해 출석 187일", days.secondaryLine)
        assertEquals(7, assertNotNull(days.chart).highlight)
        assertEquals("busiest_day_multiple", days.metricKey)
    }

    @Test
    fun `하루 스무 개도 안 되는 날은 개인 방송 같은 큰 혼잣말을 쓰지 않는다`() {
        val asides = SEEDS.map { seed -> TestRecapStats.builderOf(TestRecapStats.average).cards(true, seed, LIMIT).toList() }
            .map { stats -> stats.single { stat -> stat.kind == RecapStatKind.DAYS }.santaAside }

        asides.forEach { aside -> assertFalse("방송" in aside || "신기록" in aside, aside) }
    }

    @Test
    fun `말수 적은 사용자는 시간대·최다일 카드 없이 입버릇, 출석, 스타일 카드를 받고 적은 쪽은 드문 정도로만 견준다`() {
        val stats = cardsOf(TestRecapStats.quiet)

        assertEquals(listOf(RecapStatKind.HABIT, RecapStatKind.DAYS, RecapStatKind.STYLE), stats.map(RecapStat::kind))
        val days = stats[1]
        assertEquals("41일", days.bigValue)
        assertEquals("active_days", days.metricKey)
        assertNull(days.comparison)
        assertEquals("주로 수요일에 나타남", days.secondaryLine)
        val style = stats[2]
        assertEquals("longest_message_length", style.metricKey)
        assertEquals("올해 가장 길었던 말풍선도…", style.teaser)
        assertEquals("14자", style.bigValue)
        assertEquals("100명 중 1명꼴", style.comparison)
        assertEquals("평소 평균은 5.8자", style.secondaryLine)
    }

    @Test
    fun `말풍선이 이백 개 아래거나 최다 시각이 없으면 시간대 카드를, 서른 개 아래면 날짜 카드를 만들지 않는다`() {
        val noPeak = TestRecapStats.heavy.copy(clock = TestRecapStats.heavy.clock.copy(peakHour = null))
        val tiny = TestRecapStats.quiet.copy(volume = TestRecapStats.quiet.volume.copy(messageCount = 20, textCount = 20))

        assertTrue(cardsOf(noPeak).none { stat -> stat.kind == RecapStatKind.TIME })
        assertTrue(cardsOf(TestRecapStats.quiet).none { stat -> stat.kind == RecapStatKind.TIME })
        assertTrue(cardsOf(tiny).none { stat -> stat.kind == RecapStatKind.DAYS })
    }

    @Test
    fun `입버릇이 없으면 ㅋ·ㅎ 카드, 웃음도 없으면 최애 이모지 카드다`() {
        val noPhrase = TestRecapStats.heavy.copy(words = TestRecapStats.heavy.words.copy(phrasesFrequent = PhraseTallies(emptyList())))
        val laugh = cardOf(noPhrase, RecapStatKind.HABIT)
        val noLaugh = noPhrase.copy(laugh = LaughStats(0, 0.0, null, 0, 0.0))
        val emoji = cardOf(noLaugh, RecapStatKind.HABIT)

        assertEquals("올해 친 ㅋ·ㅎ를 다 모으면…", laugh.teaser)
        assertEquals("ㅋㅎ 4,210개", laugh.bigValue)
        assertEquals("최장 37연타, 7월 새벽 2시", laugh.secondaryLine)
        assertEquals("laugh_density", laugh.metricKey)
        assertEquals("올해의 최애 이모지는…", emoji.teaser)
        assertEquals("😂 120번", emoji.bigValue)
        assertEquals("2위는 🎄 40번", emoji.secondaryLine)
    }

    @Test
    fun `입버릇도 웃음도 이모지도 없으면 입버릇 카드를 빼고 나머지만 둔다`() {
        val empty = TestRecapStats.heavy.copy(
            words = TestRecapStats.heavy.words.copy(phrasesFrequent = PhraseTallies(emptyList())),
            laugh = LaughStats(0, 0.0, null, 0, 0.0),
            emoji = EmojiStats(EmojiTallies(listOf(EmojiTally("😂", 1))), 0.1),
        )

        assertTrue(cardsOf(empty).none { stat -> stat.kind == RecapStatKind.HABIT })
    }

    @Test
    fun `모든 카드 값은 상한 안이고 혼잣말에는 숫자가 없으며 한 덱 안에서 혼잣말과 지표 key가 겹치지 않는다`() {
        PERSONAS.forEach { persona ->
            SEEDS.forEach { seed ->
                listOf(true, false).forEach { group ->
                    val stats = TestRecapStats.builderOf(persona).cards(group, seed, LIMIT)
                    stats.toList().forEach(::assertWithinLimits)
                    assertEquals(stats.size(), stats.toList().map(RecapStat::santaAside).toSet().size)
                    assertEquals(stats.size(), stats.metricKeys().toSet().size)
                }
            }
        }
    }

    @Test
    fun `적은 쪽 기록에 하위 N퍼센트나 N분의 1 같은 깎아내리는 비교를 달지 않는다`() {
        PERSONAS.forEach { persona ->
            SEEDS.forEach { seed ->
                TestRecapStats.builderOf(persona).cards(true, seed, LIMIT).toList().mapNotNull(RecapStat::comparison).forEach { comparison ->
                    assertFalse(comparison.startsWith("하위") || "분의 1" in comparison, comparison)
                }
            }
        }
    }

    @Test
    fun `같은 사람은 늘 같은 문구를, 다른 사람은 다른 혼잣말을 받는다`() {
        val builder = TestRecapStats.builderOf(TestRecapStats.heavy)
        val asides = SEEDS.map { seed -> builder.cards(true, seed, LIMIT).toList().map(RecapStat::santaAside) }

        assertEquals(builder.cards(true, SEED, LIMIT).toList(), builder.cards(true, SEED, LIMIT).toList())
        assertTrue(asides.toSet().size > 1)
    }

    @Test
    fun `자리가 모자라면 입버릇, 시간대, 날짜, 스타일 순으로 남기고 덱 순서는 지킨다`() {
        val builder = TestRecapStats.builderOf(TestRecapStats.heavy)

        assertEquals(listOf(RecapStatKind.HABIT), builder.cards(true, SEED, 1).toList().map(RecapStat::kind))
        assertEquals(listOf(RecapStatKind.TIME, RecapStatKind.HABIT), builder.cards(true, SEED, 2).toList().map(RecapStat::kind))
        assertEquals(0, builder.cards(true, SEED, 0).size())
        assertEquals(0, builder.cards(true, SEED, -1).size())
    }

    private fun cardsOf(stats: DossierStats): List<RecapStat> = TestRecapStats.builderOf(stats).cards(true, SEED, LIMIT).toList()

    private fun cardOf(stats: DossierStats, kind: RecapStatKind): RecapStat = cardsOf(stats).single { stat -> stat.kind == kind }

    private fun textsOf(stat: RecapStat): List<String> =
        listOfNotNull(stat.teaser, stat.bigValue, stat.caption, stat.comparison, stat.secondaryLine, stat.santaAside)

    private fun assertWithinLimits(stat: RecapStat) {
        assertTrue(length(stat.teaser) <= RecapStat.MAX_TEASER_LENGTH && stat.teaser.endsWith("…"), stat.teaser)
        assertTrue(length(stat.bigValue) <= RecapStat.MAX_BIG_VALUE_LENGTH, stat.bigValue)
        assertTrue(length(stat.caption) <= RecapStat.MAX_CAPTION_LENGTH, stat.caption)
        assertTrue((stat.comparison?.length ?: 0) <= RecapStat.MAX_COMPARISON_LENGTH, stat.comparison)
        assertTrue(length(stat.secondaryLine.orEmpty()) <= RecapStat.MAX_SECONDARY_LENGTH, stat.secondaryLine)
        assertTrue(length(stat.santaAside) <= RecapStat.MAX_ASIDE_LENGTH && !DIGIT.containsMatchIn(stat.santaAside), stat.santaAside)
    }

    private fun length(text: String): Int = text.codePointCount(0, text.length)

    companion object {
        private const val SEED = 7
        private const val LIMIT = 4
        private const val PPALRI_BASELINE = 1.0
        private val SEEDS = (0 until 40).map { index -> index * 7_919 - 120_000 }
        private val DIGIT = Regex("[0-9]")
        private val PERSONAS = listOf(TestRecapStats.heavy, TestRecapStats.average, TestRecapStats.quiet)
    }
}
