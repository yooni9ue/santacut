package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.MetricReading
import com.santacut.domain.dossier.model.MetricSpec
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 숫자 카드의 서버 문구. 비교는 칩 비교 문구 규칙을 그대로 쓰고, 연속 한 줄과 혼잣말은 길이 상한을 지킨다. */
class RecapNumbersTest {
    @Test
    fun `큰 숫자는 천 단위 쉼표와 단위를 붙이고 첫 박자는 대화 종류에 맞춘다`() {
        val numbers = numbersOf(3_412, 23)

        assertEquals("3,412개", numbers.bigValue())
        assertEquals("올해 단톡방에 보낸 말풍선은…", numbers.teaser(true))
        assertEquals("올해 단톡방에 보낸 말풍선은…", numbers.teaser(null))
        assertEquals("올해 갠톡에 보낸 말풍선은…", numbers.teaser(false))
    }

    @Test
    fun `말풍선이 삼백 개 아래면 말수 적은 사람이고 최장 연속은 이틀부터 특징으로 쓴다`() {
        assertTrue(numbersOf(299, 1).isQuiet())
        assertFalse(numbersOf(300, 1).isQuiet())
        assertEquals(RecapFact("longest_streak_days", "최장 연속", "23일", "최장 23일 연속"), numbersOf(3_412, 23).streakFact())
        assertNull(numbersOf(3_412, 1).streakFact())
        assertNull(RecapNumbers(3_412, null, null).streakFact())
        assertEquals(RecapFact("message_count", "말풍선", "3,412개", "말풍선 3,412개"), numbersOf(3_412, 23).messageFact())
    }

    @Test
    fun `비교는 칩 비교 문구 규칙으로 기준 분포와 견준다`() {
        assertEquals("남들의 2.3배", numbersOf(3_412, 1).comparison())
        assertEquals("남들의 12배", numbersOf(18_240, 1).comparison())
        assertNull(numbersOf(1_500, 1).comparison())
        assertNull(numbersOf(2_000, 1).comparison())
    }

    @Test
    fun `보통보다 적게 보낸 쪽은 깎아내리는 비교 대신 비교를 비운다`() {
        assertNull(numbersOf(400, 1).comparison())
        assertNull(numbersOf(40, 1).comparison())
        assertNull(numbersOf(1_400, 1).comparison())
        assertEquals(VolumeBucket.LOW, numbersOf(400, 1).bucket())
    }

    @Test
    fun `기준 분포로 읽을 수 없으면 비교는 null이고 적게 보낸 구간이다`() {
        val numbers = RecapNumbers(12, null, 2)

        assertNull(numbers.comparison())
        assertEquals(VolumeBucket.LOW, numbers.bucket())
    }

    @Test
    fun `구간은 백분위 85, 55, 45로 나눈다`() {
        assertEquals(VolumeBucket.TOP, numbersOf(18_240, 1).bucket())
        assertEquals(VolumeBucket.HIGH, numbersOf(3_412, 1).bucket())
        assertEquals(VolumeBucket.MIDDLE, numbersOf(1_500, 1).bucket())
        assertEquals(VolumeBucket.MIDDLE, numbersOf(1_400, 1).bucket())
        assertEquals(VolumeBucket.LOW, numbersOf(1_200, 1).bucket())
    }

    @Test
    fun `보통 구간과 그 위는 비교와 혼잣말이 어긋나지 않게 비교가 상위 쪽이거나 비어 있다`() {
        listOf(1_350, 1_500, 2_000, 3_412, 18_240).map { count -> numbersOf(count, 1) }.forEach { numbers ->
            val comparison = numbers.comparison()
            assertTrue(comparison == null || !comparison.startsWith("하위"), "${numbers.messageCount}: $comparison")
        }
    }

    @Test
    fun `연속 한 줄은 일수에 따라 출근, 개근상, 상주로 부르고 갠톡이면 갠톡이라 쓴다`() {
        assertEquals("최장 23일 연속 단톡 출근", numbersOf(3_412, 23).streakLine(true))
        assertEquals("최장 45일 연속, 단톡 개근상", numbersOf(3_412, 45).streakLine(null))
        assertEquals("최장 120일 연속, 거의 갠톡 상주", numbersOf(3_412, 120).streakLine(false))
    }

    @Test
    fun `하루뿐이면 깎아내리지 않는 고정문이다`() {
        assertEquals("연속 출근은 1일, 자유로운 영혼", numbersOf(40, 1).streakLine(true))
    }

    @Test
    fun `연속 일수가 없으면 연속 한 줄은 null이다`() {
        assertNull(numbersOf(3_412, null).streakLine(true))
        assertNull(numbersOf(3_412, 0).streakLine(true))
    }

    @Test
    fun `999일이 넘는 연속 일수는 999일로 잘라 20자를 지킨다`() {
        assertEquals("최장 999일 연속, 거의 단톡 상주", numbersOf(3_412, 1_500).streakLine(true))
    }

    @Test
    fun `가장 긴 연속 한 줄도 20자를 넘지 않는다`() {
        val longest = listOf(true, false).mapNotNull { group -> numbersOf(3_412, MAX_DAYS).streakLine(group) } +
            listOfNotNull(numbersOf(40, 1).streakLine(true), numbersOf(3_412, 99).streakLine(true), numbersOf(3_412, 29).streakLine(true))

        assertTrue(longest.all { line -> line.length <= RecapNumbers.MAX_STREAK_LENGTH }, longest.toString())
    }

    @Test
    fun `혼잣말 후보는 모두 22자 이하이고 숫자가 없으며 같은 시드면 같은 문구다`() {
        val asides = VolumeBucket.entries.flatMap(VolumeBucket::asides)

        assertTrue(asides.all { aside -> aside.length <= VolumeBucket.MAX_ASIDE_LENGTH && aside.none(Char::isDigit) }, asides.toString())
        assertEquals(numbersOf(3_412, 1).santaAside(SEED), numbersOf(3_412, 1).santaAside(SEED))
        assertTrue(numbersOf(3_412, 1).santaAside(-SEED) in VolumeBucket.HIGH.asides)
    }

    private fun numbersOf(messageCount: Int, streak: Int?): RecapNumbers {
        val reading = MetricReading(DossierMetric.MESSAGE_COUNT, SPEC, messageCount.toDouble(), SPEC.percentileOf(messageCount.toDouble()))
        return RecapNumbers(messageCount, reading, streak)
    }

    private companion object {
        const val MAX_DAYS = 366
        const val SEED = 7
        val SPEC = MetricSpec("message_count", "말풍선 수", "count", 150.0, 1_500.0, 12_000.0, 30, true)
    }
}
