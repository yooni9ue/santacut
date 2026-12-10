package com.santacut.domain.roast.model

import com.santacut.TestRecapStats
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.EmojiStats
import com.santacut.domain.dossier.model.EmojiTallies
import com.santacut.domain.dossier.model.EmojiTally
import com.santacut.domain.dossier.model.KindCounts
import com.santacut.domain.dossier.model.LaughStats
import com.santacut.domain.dossier.model.PhraseTallies
import com.santacut.domain.dossier.model.PhraseTally
import com.santacut.domain.dossier.model.RoomBuckets
import com.santacut.domain.dossier.model.RoomStats
import com.santacut.domain.dossier.model.Slots
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 리캡 기록 카드(STAT). 조서 집계만으로 만들고, 비교는 카드에 찍힌 숫자 그대로 계산하며, 혼잣말은 숫자 없이 덱 안에서 겹치지 않는다. */
class RecapStatBuilderTest {
    private val templates = TestRecapStats.copy.templates

    @Test
    fun `헤비 사용자는 시간대, 입버릇, 날짜 카드를 덱 순서로 받는다`() {
        assertEquals(listOf(RecapStatKind.TIME, RecapStatKind.HABIT, RecapStatKind.DAYS), cardsOf(TestRecapStats.heavy).map(RecapStat::kind))
    }

    @Test
    fun `시간대 카드는 가장 많이 보낸 시를 크게 찍고 방 집계가 없으면 덧붙는 비율에 기준 분포 비교를 붙이지 않는다`() {
        val time = cardOf(TestRecapStats.heavy, RecapStatKind.TIME)

        assertEquals("올해 가장 자주 출몰한 시간은…", time.teaser)
        assertEquals("밤 11시", time.bigValue)
        assertNull(time.comparison)
        assertEquals("새벽 비율 31%", time.secondaryLine)
        assertEquals("night_ratio", time.secondaryMetricKey)
        assertEquals(RecapStatChart("bar24", TestRecapStats.heavy.clock.hourly, 23), time.chart)
        assertEquals(RecapReveal.SLOT, time.reveal())
        assertEquals("peak_hour", time.metricKey)
    }

    @Test
    fun `밤 12시는 밤 문구, 새벽 5시는 새벽 문구라 큰 값의 시간대 이름과 어긋나지 않는다`() {
        val midnight = timeAt(0)
        val five = timeAt(5)

        assertEquals("밤 12시", midnight.bigValue)
        assertTrue(isVariant(midnight, RecapStatKeys.TIME_NIGHT), midnight.santaAside)
        assertEquals("새벽 5시", five.bigValue)
        assertTrue(isVariant(five, RecapStatKeys.TIME_DAWN), five.santaAside)
    }

    @Test
    fun `입버릇 1위가 남들보다 튀면 제일 많이 친 입버릇으로 쓰고 비교는 찍힌 횟수로 계산한다`() {
        val habit = cardOf(TestRecapStats.heavy, RecapStatKind.HABIT)

        assertEquals("올해 제일 많이 친 입버릇은…", habit.teaser)
        assertEquals("'ㄱㄱ' 141번", habit.bigValue)
        assertEquals(ChipNote.ofPhrase(false, 141, 3_300), habit.comparison, "근거 칩과 같은 분모(글 메시지 수)로 계산한다")
        assertEquals("말풍선 23개 중 1개꼴", habit.comparison, "보통 사람과 견주지 않는다(2026-12-10)")
        assertEquals("2위 '진짜' 31번", habit.secondaryLine)
        assertTrue(isVariant(habit, RecapStatKeys.HABIT_TOP_GAP), habit.santaAside)
        assertEquals("phrase_gogo", habit.metricKey)
    }

    @Test
    fun `입버릇 1위가 흔한 말이면 1위를 가장 많이 친 말이라 부르지 않고 특이도 상위 말을 시그니처 멘트로 쓴다`() {
        val habit = cardOf(TestRecapStats.average, RecapStatKind.HABIT)

        assertEquals("올해의 시그니처 멘트는…", habit.teaser)
        assertEquals("'ㄱ?' 12번", habit.bigValue)
        assertFalse(habit.comparison.orEmpty().contains("보통 사람"), habit.comparison)
        assertEquals("입버릇 1위는 '진짜' 40번", habit.secondaryLine)
    }

    @Test
    fun `짜증처럼 화난 말은 1위여도 큰 값에 내세우지 않고 시그니처 카드의 1위 줄에도 적지 않는다`() {
        val stats = withPhrases(TestRecapStats.average, listOf(tally("jjajeung", "짜증", 50), tally("jinjja", "진짜", 40)))
        val habit = cardOf(stats, RecapStatKind.HABIT)

        assertEquals("'ㄱ?' 12번", habit.bigValue)
        assertEquals("'진짜' 40번도 자주 침", habit.secondaryLine, "15차: 1위 줄을 비운 시그니처 카드는 내세울 수 있는 다른 입버릇을 적는다")
        textsOf(habit).forEach { text -> assertFalse("짜증" in text, text) }
    }

    @Test
    fun `빨리처럼 놀려도 웃긴 입버릇은 1위면 그대로 제일 많이 친 입버릇으로 내세운다`() {
        val habit = cardOf(withPhrases(TestRecapStats.average, listOf(tally("ppalri", "빨리", 38), tally("jinjja", "진짜", 20))), RecapStatKind.HABIT)

        assertEquals("올해 제일 많이 친 입버릇은…", habit.teaser)
        assertEquals("'빨리' 38번", habit.bigValue)
        assertEquals("말풍선 23개 중 1개꼴", habit.comparison, "보통 사람과 견주지 않고 본인 값만 쓴다(2026-12-10)")
        assertEquals("2위 '진짜' 20번", habit.secondaryLine)
    }

    @Test
    fun `13차 - 실제 1위가 누구나 쓰는 말이고 튀는 시그니처도 없으면 다음 입버릇을 1위라 부르지 않는 문구로 쓴다`() {
        val base = withPhrases(TestRecapStats.average, listOf(tally("oneul", "오늘", 80), tally("ppalri", "빨리", 12), tally("jinjja", "진짜", 10)))
        val habit = cardOf(base.copy(words = base.words.copy(phrasesDistinct = PhraseTallies(emptyList()))), RecapStatKind.HABIT)

        assertEquals("올해의 시그니처 멘트는…", habit.teaser)
        assertEquals("'빨리' 12번", habit.bigValue)
        textsOf(habit).forEach { text -> assertFalse("오늘" in text || "1위" in text, text) }
    }

    @Test
    fun `13차 - 시간대 카드의 덧붙는 비교는 같은 방 남들과만 견주고 분모를 밝히며 길이 상한에 넘치면 싣지 않는다`() {
        val heavy = TestRecapStats.heavy
        val night = heavy.clock.hourly.slice(0..4).sum()
        val others = RoomBuckets(night * OTHERS_PER_NIGHT, night, 0, 0, 0)
        val withRoom = heavy.copy(room = RoomStats(heavy.messageCount() + others.total, 5, 1, others.total, others))

        val time = cardOf(withRoom, RecapStatKind.TIME)

        val line = time.secondaryLine.orEmpty()
        assertTrue("방 평균" !in line && ("배" !in line || "나를 뺀 4명 비율의 " in line), line)
        assertFalse(time.secondaryLine.orEmpty().contains("보통 사람의"), time.secondaryLine)
    }

    @Test
    fun `내세우지 않는 말이 2위면 순위 줄을 적지 않는다`() {
        val stats = withPhrases(TestRecapStats.heavy, listOf(tally("gogo", "ㄱㄱ", 141), tally("nodap", "노답", 60), tally("ok", "ㅇㅋ", 23)))
        val habit = cardOf(stats, RecapStatKind.HABIT)

        assertEquals("'ㄱㄱ' 141번", habit.bigValue)
        assertNull(habit.secondaryLine)
        textsOf(habit).forEach { text -> assertFalse("노답" in text, text) }
    }

    @Test
    fun `1위와 2위 횟수가 같으면 공동 1위, 두 배 안이면 무난한 1위 문구다`() {
        val tie = cardOf(withPhrases(TestRecapStats.heavy, listOf(tally("gogo", "ㄱㄱ", 300), tally("ok", "ㅇㅋ", 300))), RecapStatKind.HABIT)
        val lead = cardOf(withPhrases(TestRecapStats.heavy, listOf(tally("gogo", "ㄱㄱ", 300), tally("ok", "ㅇㅋ", 200))), RecapStatKind.HABIT)

        assertTrue(isVariant(tie, RecapStatKeys.HABIT_TOP_TIE), tie.santaAside)
        assertEquals("공동 1위 'ㅇㅋ' 300번", tie.secondaryLine)
        assertTrue(isVariant(lead, RecapStatKeys.HABIT_TOP_LEAD), lead.santaAside)
    }

    @Test
    fun `입버릇이 길어 횟수와 함께 열 자를 넘으면 입버릇만 크게 찍고 횟수는 덧붙는 사실로 옮긴다`() {
        val habit = cardOf(withPhrases(TestRecapStats.heavy, listOf(tally("merikeuriseumaseu", "메리크리스마스", 1_234))), RecapStatKind.HABIT)

        assertEquals("'메리크리스마스'", habit.bigValue)
        assertEquals("올해 1,234번 침", habit.secondaryLine)
        assertEquals("말풍선 3개 중 1개꼴", habit.comparison)
    }

    @Test
    fun `둘이 나눈 대화는 방 집계가 없으면 기준 분포와 견주지 않고 여럿이어야 맞는 문구를 쓰지 않는다`() {
        val stats = TestRecapStats.builderOf(TestRecapStats.average).cards(false, SEED, LIMIT).toList()

        assertFalse(stats.single { stat -> stat.kind == RecapStatKind.HABIT }.comparison.orEmpty().contains("보통 사람"))
        PERSONAS.forEach { persona ->
            SEEDS.flatMap { seed -> TestRecapStats.builderOf(persona).cards(false, seed, LIMIT).toList() }.flatMap(::textsOf).forEach { text ->
                PAIR_BANNED.forEach { word -> assertFalse(word in text, text) }
            }
        }
    }

    @Test
    fun `가장 불탄 날은 그날 개수와 달, 내 평소 대비 배수를 쓰고 그 달을 막대에서 밝힌다`() {
        val days = cardOf(TestRecapStats.heavy, RecapStatKind.DAYS)

        assertEquals("하루 214개", days.bigValue)
        assertTrue("8월" in days.caption.orEmpty(), days.caption)
        assertEquals("내 평소의 12배", days.comparison)
        assertEquals("올해 출석 187일", days.secondaryLine)
        assertEquals(7, assertNotNull(days.chart).highlight)
        assertEquals("busiest_day_multiple", days.metricKey)
    }

    @Test
    fun `하루 스무 개도 안 되는 날은 개인 방송 같은 큰 혼잣말을 쓰지 않는다`() {
        SEEDS.map { seed -> TestRecapStats.builderOf(TestRecapStats.average).cards(true, seed, LIMIT).toList() }
            .map { stats -> stats.single { stat -> stat.kind == RecapStatKind.DAYS }.santaAside }
            .forEach { aside -> assertFalse("방송" in aside || "신기록" in aside, aside) }
    }

    @Test
    fun `말수 적은 사용자는 시간대, 입버릇, 출석, 스타일 카드를 받고 짧은 최장 말풍선은 카드로 내지 않는다`() {
        val stats = cardsOf(TestRecapStats.quiet)

        assertEquals(listOf(RecapStatKind.TIME, RecapStatKind.HABIT, RecapStatKind.DAYS, RecapStatKind.STYLE), stats.map(RecapStat::kind))
        assertEquals("이 시간에만 25개, 전체의 20%", stats[0].secondaryLine)
        val days = stats[2]
        assertEquals("41일", days.bigValue)
        assertEquals("active_days", days.metricKey)
        assertNull(days.comparison)
        assertEquals("주로 수요일에 나타남", days.secondaryLine)
        val style = stats[3]
        assertEquals("avg_length", style.metricKey, "17차: 최장 말풍선 카드는 많은 쪽으로 크게 튈 때만 낸다")
        assertEquals("5.8자", style.bigValue)
    }

    @Test
    fun `요일 차이가 크지 않으면 주로 나타난 요일 대신 가장 많이 보낸 달을 적는다`() {
        val flat = TestRecapStats.quiet.copy(clock = TestRecapStats.quiet.clock.copy(weekday = listOf(15, 16, 20, 16, 17, 15, 15)))
        val secondary = assertNotNull(cardOf(flat, RecapStatKind.DAYS).secondaryLine)

        assertFalse("요일" in secondary, secondary)
        assertTrue(secondary.endsWith("로 제일 자주 옴"), secondary)
    }

    @Test
    fun `따뜻한 말이 튀면 스타일 카드로 싣되 기준 분포 배수는 싣지 않고 고맙다는 말풍선이 없으면 그 줄을 비운다`() {
        val kind = TestRecapStats.heavy.copy(words = TestRecapStats.heavy.words.copy(kindWords = KindCounts(mapOf("gomawo" to 500)), thanksCount = 0))
        val style = TestRecapStats.builderOf(kind).cards(true, SEED, LIMIT).toList().single { stat -> stat.kind == RecapStatKind.STYLE }
        val thanked = TestRecapStats.builderOf(kind.copy(words = kind.words.copy(thanksCount = 12))).cards(true, SEED, LIMIT).toList()
            .single { stat -> stat.kind == RecapStatKind.STYLE }

        assertEquals("kind_words_density", style.metricKey)
        assertEquals("500번", style.bigValue)
        assertNull(style.comparison)
        assertNull(style.secondaryLine)
        assertEquals("고맙다는 말풍선 12개", thanked.secondaryLine)
    }

    @Test
    fun `말풍선이 백 개 아래거나 최다 시각이 없으면 시간대 카드를, 서른 개 아래면 날짜 카드를 만들지 않는다`() {
        val noPeak = TestRecapStats.heavy.copy(clock = TestRecapStats.heavy.clock.copy(peakHour = null))
        val tiny = TestRecapStats.quiet.copy(volume = TestRecapStats.quiet.volume.copy(messageCount = 20, textCount = 20))
        val fewer = TestRecapStats.quiet.copy(volume = TestRecapStats.quiet.volume.copy(messageCount = 99, textCount = 99))

        assertTrue(cardsOf(noPeak).none { stat -> stat.kind == RecapStatKind.TIME })
        assertTrue(cardsOf(fewer).none { stat -> stat.kind == RecapStatKind.TIME })
        assertTrue(cardsOf(TestRecapStats.quiet).any { stat -> stat.kind == RecapStatKind.TIME }, "15차: 말풍선 124개도 시간대 카드를 받는다")
        assertTrue(cardsOf(tiny).none { stat -> stat.kind == RecapStatKind.DAYS })
    }

    @Test
    fun `입버릇이 없으면 ㅋ·ㅎ 카드이고 백분위에 따라 많은 쪽, 무난한 쪽 문구를 고른다`() {
        val noPhrase = withPhrases(TestRecapStats.heavy, emptyList())
        val mid = cardOf(noPhrase, RecapStatKind.HABIT)
        val high = cardOf(noPhrase.copy(laugh = noPhrase.laugh.copy(laughDensity = 300.0)), RecapStatKind.HABIT)

        assertEquals("올해 친 ㅋ·ㅎ를 다 모으면…", mid.teaser)
        assertEquals("ㅋㅎ 4,210개", mid.bigValue)
        assertEquals("최장 37연타, 7월 새벽 2시", mid.secondaryLine)
        assertEquals("laugh_density", mid.metricKey)
        assertTrue(isVariant(mid, RecapStatKeys.HABIT_LAUGH_MID), mid.santaAside)
        assertNull(mid.comparison)
        assertTrue(isVariant(high, RecapStatKeys.HABIT_LAUGH), high.santaAside)
        assertNull(high.comparison, "기준 분포와 견주지 않는다(2026-12-10)")
    }

    @Test
    fun `웃음도 없으면 최애 이모지 카드이고 얼굴이 아닌 이모지에도 맞는 문구에 비교는 싣지 않는다`() {
        val noLaugh = withPhrases(TestRecapStats.heavy, emptyList()).copy(laugh = LaughStats(0, 0.0, null, 0, 0.0))
        val tree = noLaugh.copy(emoji = EmojiStats(EmojiTallies(listOf(EmojiTally("🎄", 120), EmojiTally("😂", 40))), 5.0))
        val emoji = cardOf(tree, RecapStatKind.HABIT)

        assertEquals("올해의 최애 이모지는…", emoji.teaser)
        assertEquals("🎄 120번", emoji.bigValue)
        assertEquals("2위는 😂 40번", emoji.secondaryLine)
        assertNull(emoji.comparison)
        assertFalse("얼굴" in emoji.caption.orEmpty() || "얼굴" in emoji.santaAside, emoji.caption)
    }

    @Test
    fun `입버릇도 웃음도 열 번 넘게 쓴 이모지도 없으면 입버릇 카드를 빼고 나머지만 둔다`() {
        val empty = withPhrases(TestRecapStats.heavy, emptyList()).copy(
            laugh = LaughStats(0, 0.0, null, 0, 0.0),
            emoji = EmojiStats(EmojiTallies(listOf(EmojiTally("😂", 9))), 0.3),
        )

        assertTrue(cardsOf(empty).none { stat -> stat.kind == RecapStatKind.HABIT })
    }

    @Test
    fun `모든 카드 값은 상한 안이고 혼잣말 슬롯은 다 채워지며 한 덱 안에서 혼잣말과 지표 key가 겹치지 않는다`() {
        PERSONAS.forEach { persona ->
            SEEDS.forEach { seed ->
                listOf(true, false).forEach { group ->
                    val stats = TestRecapStats.builderOf(persona).cards(group, seed, LIMIT)
                    stats.toList().forEach(::assertWithinLimits)
                    assertEquals(stats.size(), stats.toList().map(RecapStat::santaAside).toSet().size)
                    assertEquals(stats.metricKeys().size, stats.metricKeys().toSet().size)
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

    @Test
    fun `가장 많이 보낸 시가 0~23시 밖인 깨진 집계면 시간대 카드만 빼고 나머지는 그대로 만든다`() {
        val broken = TestRecapStats.heavy.copy(clock = TestRecapStats.heavy.clock.copy(peakHour = 99))

        assertEquals(listOf(RecapStatKind.HABIT, RecapStatKind.DAYS), cardsOf(broken).map(RecapStat::kind))
    }

    @Test
    fun `카드마다 요약 칸 이름과 캐릭터 특징 한 줄을 싣는다`() {
        val stats = cardsOf(TestRecapStats.heavy)

        assertEquals(listOf("출몰", "입버릇", "불탄 날"), stats.map(RecapStat::label))
        assertEquals(listOf("밤 11시", "'ㄱㄱ' 141번", "하루 214개"), stats.map(RecapStat::value))
        assertEquals(listOf("밤 11시 출몰", "'ㄱㄱ' 141번", "하루 214개"), stats.map(RecapStat::trait))
        cardsOf(TestRecapStats.quiet).forEach { stat -> assertTrue(length(stat.trait) <= RecapStat.MAX_TRAIT_LENGTH, stat.trait) }
    }

    private fun cardsOf(stats: DossierStats): List<RecapStat> = TestRecapStats.builderOf(stats).cards(true, SEED, LIMIT).toList()

    private fun cardOf(stats: DossierStats, kind: RecapStatKind): RecapStat = cardsOf(stats).single { stat -> stat.kind == kind }

    private fun timeAt(hour: Int): RecapStat =
        cardOf(TestRecapStats.heavy.copy(clock = TestRecapStats.heavy.clock.copy(peakHour = hour)), RecapStatKind.TIME)

    /** [key] 변형의 한 줄 후보를 여럿이 있는 단톡 기준으로 채운 글. */
    /** 18차: 값 없는 한 줄은 싣지 않아(null) 변형은 그 변형의 혼잣말 틀(슬롯 밖 글)로 가린다. 한 줄이 있으면 그 변형의 한 줄 틀이어야 한다. */
    private fun isVariant(stat: RecapStat, key: String): Boolean {
        val template = assertNotNull(templates.find(key))
        val captionFits = stat.caption?.let { caption -> caption in captionsOf(key) || template.captions.toList().any { line -> fitsTemplate(caption, line) } } ?: true
        return captionFits && template.asides.toList().any { line -> fitsTemplate(stat.santaAside, line) }
    }

    /** [text]가 틀 [template]의 슬롯 밖 글(두 글자 이상, 조사 한 글자는 뗀다)을 모두 품는지. */
    private fun fitsTemplate(text: String, template: String): Boolean =
        Slots.SLOT.split(template).map { part -> part.drop(1) }.filter { part -> part.length >= 2 }.all { part -> part in text }

    private fun captionsOf(key: String): List<String> =
        assertNotNull(templates.find(key)).captions.toList().mapNotNull(Slots.of(RecapSlot.ROOM to "단톡", RecapSlot.CROWD to "")::fillOrNull)

    private fun withPhrases(stats: DossierStats, phrases: List<PhraseTally>): DossierStats =
        stats.copy(words = stats.words.copy(phrasesFrequent = PhraseTallies(phrases)))

    private fun tally(key: String, display: String, count: Int): PhraseTally = PhraseTally(key, display, "filler", count)

    private fun textsOf(stat: RecapStat): List<String> =
        listOfNotNull(stat.teaser, stat.bigValue, stat.caption, stat.comparison, stat.secondaryLine, stat.santaAside)

    private fun assertWithinLimits(stat: RecapStat) {
        assertTrue(length(stat.teaser) <= RecapStat.MAX_TEASER_LENGTH && stat.teaser.endsWith("…"), stat.teaser)
        assertTrue(length(stat.bigValue) <= RecapStat.MAX_BIG_VALUE_LENGTH, stat.bigValue)
        assertTrue(length(stat.caption.orEmpty()) <= RecapStat.MAX_CAPTION_LENGTH, stat.caption)
        assertTrue(length(stat.comparison.orEmpty()) <= RecapStat.MAX_COMPARISON_LENGTH, stat.comparison)
        assertTrue(length(stat.secondaryLine.orEmpty()) <= RecapStat.MAX_SECONDARY_LENGTH, stat.secondaryLine)
        assertTrue(length(stat.santaAside) <= RecapStat.MAX_ASIDE_LENGTH && '{' !in stat.santaAside, stat.santaAside)
    }

    private fun length(text: String): Int = RecapStatLines.lengthOf(text)

    companion object {
        private const val SEED = 7
        private const val LIMIT = 4

        /** 남들 말풍선을 본인 새벽 말풍선의 이 배로 두어 남들 새벽 비율을 10%로 만든다. */
        private const val OTHERS_PER_NIGHT = 10
        private val SEEDS = (0 until 40).map { index -> index * 7_919 - 120_000 }
        private val PERSONAS = listOf(TestRecapStats.heavy, TestRecapStats.average, TestRecapStats.quiet)

        /** 둘이 나눈 대화에서 나오면 안 되는 말. 여럿을 전제하거나 대화 상대와 견준 것으로 읽힌다. */
        private val PAIR_BANNED = listOf("단톡", "남들", "다들", "여럿", "투표", "술렁", "사람들", "방이")
    }
}
