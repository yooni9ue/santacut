package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.MetricReading
import com.santacut.domain.dossier.model.MetricSpec
import com.santacut.domain.dossier.model.RoomBuckets
import com.santacut.domain.dossier.model.RoomStats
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
    fun `2026-12-10 - 방 집계가 없으면 손으로 정한 기준 분포와 견주지 않아 비교를 비운다`() {
        assertNull(numbersOf(3_412, 1).comparison())
        assertNull(numbersOf(18_240, 1).comparison())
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
    fun `혼잣말은 덱 값을 채워 22자 이하이고 틀에는 숫자를 직접 쓰지 않으며 같은 시드면 같은 문구다`() {
        val asides = VolumeBucket.entries.flatMap(VolumeBucket::asides)

        assertTrue(asides.none { aside -> aside.any(Char::isDigit) }, asides.toString())
        assertEquals(numbersOf(3_412, 1).santaAside(SEED), numbersOf(3_412, 1).santaAside(SEED))
        val picked = (0 until SEED).map { seed -> numbersOf(3_412, 1).santaAside(seed) }
        assertTrue(picked.all { aside -> aside.length <= VolumeBucket.MAX_ASIDE_LENGTH && '{' !in aside && aside.any(Char::isDigit) }, picked.toString())
    }

    @Test
    fun `13차 - 방 집계가 있으면 단톡은 분모를 밝힌 방 평균 배수, 1대1은 내 말 지분으로 견준다`() {
        assertEquals("나를 뺀 4명 평균의 4.4배", roomNumbers(525, members = 5, total = 1_000, rank = 1).comparison(), "방 평균은 본인을 뺀 남들 한 사람 평균이다")
        assertEquals("나를 뺀 3명 평균의 2배", roomNumbers(300, members = 4, total = 750, rank = 2).comparison())
        assertEquals("나를 뺀 9명 평균의 2.6배", roomNumbers(120, members = 10, total = 540, rank = 3).comparison())
        assertEquals("단톡 지분 30%", roomNumbers(300, members = 4, total = 1_000, rank = 1).comparison())
        assertNull(roomNumbers(124, members = 4, total = 1_000, rank = 4).comparison(), "방 평균보다 적게 보냈으면 축하하는 자리라 비운다")
        assertEquals("대화의 58%가 내 말", roomNumbers(580, members = 2, total = 1_000, rank = 1).comparison())
        assertEquals("대화의 99%가 내 말", roomNumbers(999, members = 2, total = 1_000, rank = 1).comparison(), "남이 있는 방은 100%로 쓰지 않는다")
        assertEquals("대화의 1%가 내 말", roomNumbers(2, members = 2, total = 1_000, rank = 2).comparison())
    }

    @Test
    fun `15차 리뷰 - 방 평균의 사람 수는 말풍선 10개 이상 보낸 남들만 센다`() {
        val quietCrowd = RoomStats(800, 6, 1, 400, RoomBuckets(400, 0, 0, 0, 0), activeOthers = 1)

        assertEquals(1.0, quietCrowd.averageMultipleOf(400), "활발한 한 명이 400개 가까이 보냈으면 그 한 명과 견준다(5명으로 나누면 5배)")
        assertEquals(5, RoomStats(800, 6, 1, 400, RoomBuckets(400, 0, 0, 0, 0)).averageDivisor(), "세기 전 집계는 남들 사람 수다")
        assertEquals("나를 뺀 1명 평균의 3배", ChipNote.ofPhraseIn(RoomStats(800, 6, 1, 400, RoomBuckets(400, 0, 0, 0, 0), mapOf("gogo" to 10), activeOthers = 1), "gogo", 30, 400))
    }

    @Test
    fun `이슈 260 - 숫자 카드 비교에 방 말풍선 순위를 붙이지 않아 덱의 순위는 참가자 순위 하나다`() {
        assertEquals("단톡 지분 18%", roomNumbers(113, members = 6, total = 630, rank = 2).comparison(), "6명 방 2위(quietish)")
        assertEquals("단톡 지분 18%", roomNumbers(113, members = 6, total = 630, rank = 3).comparison())
        assertNull(roomNumbers(40, members = 6, total = 630, rank = 5).comparison())
        val asides = (0 until SEED).map { seed -> roomNumbers(113, members = 6, total = 630, rank = 2).santaAside(seed) }
        assertTrue(asides.none { aside -> "명 중" in aside || aside.endsWith("위") }, asides.toString())
    }

    @Test
    fun `13차 - 방 1위에게는 과묵 혼잣말을 붙이지 않고 방에서 적게 보낸 사람만 적은 구간이다`() {
        assertEquals(VolumeBucket.TOP, roomNumbers(525, members = 5, total = 1_000, rank = 1).bucket(), "nightowl: 백분위로는 적은 쪽이어도 방 1위다")
        assertEquals(VolumeBucket.HIGH, roomNumbers(300, members = 4, total = 1_000, rank = 1).bucket())
        assertEquals(VolumeBucket.LOW, roomNumbers(124, members = 4, total = 1_000, rank = 4).bucket())
        assertEquals(VolumeBucket.MIDDLE, roomNumbers(240, members = 4, total = 1_000, rank = 2).bucket())
        assertEquals(VolumeBucket.HIGH, roomNumbers(650, members = 2, total = 1_000, rank = 1).bucket())
        assertEquals(VolumeBucket.LOW, roomNumbers(300, members = 2, total = 1_000, rank = 2).bucket())
        assertEquals(VolumeBucket.TOP, roomNumbers(525, members = 5, total = 1_000, rank = 1).bucket(), "방 1위의 혼잣말은 많은 쪽 후보에서 고른다")
    }

    @Test
    fun `13차 - 방 집계의 사람 수가 둘이면 저장한 대화 종류와 상관없이 갠톡으로 쓴다`() {
        val pair = roomNumbers(580, members = 2, total = 1_000, rank = 1)
        assertEquals("올해 갠톡에 보낸 말풍선은…", pair.teaser(true))
        assertEquals(false, pair.groupChatOf(null))
    }

    @Test
    fun `13차 - 판 깔기 유형은 단톡에서 말풍선이 방 위쪽일 때만 붙일 수 있다`() {
        assertTrue(roomNumbers(525, members = 5, total = 1_000, rank = 1).organizerLike(true))
        assertTrue(roomNumbers(400, members = 4, total = 1_000, rank = 2).organizerLike(true))
        assertTrue(!roomNumbers(113, members = 6, total = 621, rank = 2).organizerLike(true), "13차 quietish: 6명 방 평균 남짓이면 총대가 아니다")
        assertTrue(!roomNumbers(124, members = 4, total = 1_000, rank = 4).organizerLike(true), "말수 적은 사람")
        assertTrue(!roomNumbers(580, members = 2, total = 1_000, rank = 1).organizerLike(true), "1대1")
        assertTrue(!numbersOf(400, 1).organizerLike(true), "방 집계가 없으면 말풍선이 적은 구간이 아니어야 한다")
        assertTrue(numbersOf(3_412, 1).organizerLike(null))
        assertTrue(!numbersOf(3_412, 1).organizerLike(false))
    }

    @Test
    fun `13차 - 요약 칸의 방 지분은 단톡이면 단톡 지분, 1대1이면 내 말 지분이고 방 집계가 없으면 없다`() {
        assertEquals(RecapFact(RecapNumbers.ROOM_SHARE_KEY, "단톡 지분", "41%", "단톡 지분 41%"), roomNumbers(410, members = 5, total = 1_000, rank = 1).roomFact())
        assertEquals("내 말 지분 58%", roomNumbers(580, members = 2, total = 1_000, rank = 1).roomFact()?.trait)
        assertNull(numbersOf(3_412, 1).roomFact())
        assertNull(roomNumbers(124, members = 4, total = 1_000, rank = 4).roomFact(), "단톡에서 방 평균보다 적으면 싣지 않는다")
    }

    @Test
    fun `13차 - 공유 링크 비교는 1대1이면 상대 말에서 나온 지분을 빼고 단톡은 그대로다`() {
        assertNull(roomNumbers(3_412, members = 2, total = 6_000, rank = 1).publicComparison(), "기준 분포와도 견주지 않는다(2026-12-10)")
        assertNull(roomNumbers(580, members = 2, total = 1_000, rank = 1).publicComparison())
        assertEquals("나를 뺀 4명 평균의 4.4배", roomNumbers(525, members = 5, total = 1_000, rank = 1).publicComparison())
    }

    private fun roomNumbers(messageCount: Int, members: Int, total: Int, rank: Int): RecapNumbers =
        numbersOf(messageCount, 1).copy(room = RoomStats(total, members, rank, total - messageCount, RoomBuckets(total - messageCount, 0, 0, 0, 0)))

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
