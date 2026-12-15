package com.santacut.domain.roast.model

import com.santacut.TestDossiers
import com.santacut.TestRecapStats
import com.santacut.TestRoasts
import com.santacut.domain.dossier.model.PhraseEntry
import com.santacut.domain.dossier.model.Slots
import com.santacut.domain.global.config.RecapCopyConfiguration
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** 리캡 기록 카드 문구(recap/stats.json). 채운 뒤 글자 수, 혼잣말의 숫자·겹침, 둘이 나눈 대화의 말, 후보 수, 금지 지표를 배포 전에 막는다. */
class RecapStatCopyTest {
    private val templates = TestRecapStats.copy.templates.toMap()

    @Test
    fun `실제 문구는 위반 없이 읽히고 규칙이 고르는 key가 모두 있다`() {
        assertEquals(emptyList(), TestRecapStats.copy.violations(TestRoasts.dossier.phrases))
        assertTrue(templates.keys.containsAll(RecapStatKeys.REQUIRED))
    }

    @Test
    fun `보통 길이 입버릇으로 채우면 첫 박자와 한 줄과 혼잣말이 모두 상한 안이다`() {
        templates.forEach { (key, template) ->
            assertAllFit(key, template.teaser, TYPICAL, RecapStat.MAX_TEASER_LENGTH)
            assertAllFit(key, template.captions, TYPICAL, RecapStat.MAX_CAPTION_LENGTH)
            assertAllFit(key, template.asides, TYPICAL, RecapStat.MAX_ASIDE_LENGTH)
        }
    }

    @Test
    fun `사전에서 가장 긴 입버릇과 네 자리 횟수로 채워도 카드가 빠지지 않고 큰 값에서 빠진 횟수는 덧붙는 사실로 옮긴다`() {
        templates.forEach { (key, template) ->
            assertTrue(fitting(template.teaser, WORST, RecapStat.MAX_TEASER_LENGTH).isNotEmpty(), "$key.teaser")
            assertTrue(fitting(template.big, WORST, RecapStat.MAX_BIG_VALUE_LENGTH).isNotEmpty(), "$key.big")
            assertTrue(fitting(template.captions, WORST, RecapStat.MAX_CAPTION_LENGTH).size >= MIN_FITTING_CAPTIONS, "$key.captions")
            assertTrue(fitting(template.asides, WORST, RecapStat.MAX_ASIDE_LENGTH).size >= MIN_FITTING_ASIDES, "$key.asides")
            if (!template.big.isFirstFilled(WORST, RecapStat.MAX_BIG_VALUE_LENGTH)) {
                val short = assertNotNull(template.shortSecondaries.firstFilled(WORST, RecapStat.MAX_SECONDARY_LENGTH), "$key.secondary_short")
                assertTrue(WORST_COUNT in short, short)
            }
        }
    }

    @Test
    fun `덧붙는 사실은 가장 긴 슬롯 값에서도 마지막 후보가 상한 안이라 빈칸이 나지 않는다`() {
        templates.forEach { (key, template) ->
            template.secondaries.toList().lastOrNull()?.let { last ->
                assertTrue(RecapStatLines.lengthOf(TYPICAL.fill(last)) <= RecapStat.MAX_SECONDARY_LENGTH, "$key: $last")
            }
        }
    }

    @Test
    fun `둘이 나눈 대화에서 고를 수 있는 문구에는 여럿을 전제하는 말이 없고 후보도 넉넉하다`() {
        templates.forEach { (key, template) ->
            val lines = template.captions.toList() + template.asides.toList() + template.secondaries.toList()
            lines.mapNotNull(PAIR::fillOrNull).forEach { text -> PAIR_BANNED.forEach { word -> assertFalse(word in text, "$key: $text") } }
            assertTrue(template.captions.toList().mapNotNull(PAIR::fillOrNull).size >= MIN_PAIR_CAPTIONS, "$key.captions")
            assertTrue(template.asides.toList().mapNotNull(PAIR::fillOrNull).size >= MIN_PAIR_ASIDES, "$key.asides")
        }
    }

    @Test
    fun `변형마다 요약 칸 이름이 있고 캐릭터 특징은 가장 긴 슬롯 값에서도 상한 안인 후보가 있다`() {
        templates.forEach { (key, template) ->
            assertTrue(template.label.isNotBlank() && template.label.length <= RecapStat.MAX_LABEL_LENGTH, "$key.label")
            assertTrue(fitting(template.traits, WORST, RecapStat.MAX_TRAIT_LENGTH).isNotEmpty(), "$key.traits")
        }
        assertThrows<IllegalStateException> { read(STATS_JSON.replace("\"label\": \"출몰\"", "\"label\": \"\"")) }
        assertThrows<IllegalStateException> { read(STATS_JSON.replace("\"traits\": [\"{hour} 출몰\"]", "\"traits\": [\"{name} 출몰\"]")) }
    }

    @Test
    fun `혼잣말은 변형마다 여섯 개 이상이고 숫자를 직접 쓰지 않으며 변형끼리나 숫자 카드 혼잣말과 겹치지 않는다`() {
        val asides = templates.values.flatMap { template -> template.asides.toList() }
        val numbersAsides = VolumeBucket.entries.flatMap(VolumeBucket::asides)

        templates.forEach { (key, template) -> assertTrue(template.asides.size() >= RecapStatTemplate.MIN_ASIDES, key) }
        assertFalse(asides.any { text -> DIGIT.containsMatchIn(Slots.SLOT.replace(text, "")) }, "숫자는 슬롯 값으로만 들어온다(16차)")
        assertEquals(asides.size, asides.toSet().size)
        assertTrue(asides.none(numbersAsides::contains))
    }

    @Test
    fun `벌주는 말이나 누구에게나 붙는 이불 속 문구를 쓰지 않는다`() {
        val lines = templates.values.flatMap { template -> template.asides.toList() + template.captions.toList() }

        BANNED.forEach { word -> assertTrue(lines.none { text -> word in text }, word) }
    }

    @Test
    fun `큰 값에 내세우지 않는 입버릇은 화나거나 깎아내리는 여섯 말과 누구에게나 나오는 말이고 사전에 없는 key를 적으면 앱을 띄우지 않는다`() {
        val keys = TestRecapStats.copy.habitUnheadlined.toList()
        assertEquals(listOf("sileo", "jjajeung", "hwananda", "yeolbatne", "eoieopne", "nodap"), keys.take(ANGRY_WORDS))
        assertTrue(listOf("oneul", "naeil", "tto", "jigeum").all(keys::contains), "13차: '오늘'·'내일'·'또' 입버릇 카드")
        assertTrue(listOf("ppalri", "jinjja", "geunde", "gwichana").none(keys::contains), "놀려도 웃긴 말은 그대로 내세운다")
        assertThrows<IllegalStateException> { read(STATS_JSON.replace("\"nodap\"", "\"no_such_phrase\"")) }
    }

    @Test
    fun `스타일 카드에 삐 처리, 답장, 울음이나 다른 카드와 겹치는 지표를 쓰면 앱을 띄우지 않는다`() {
        listOf("bleep_density", "reply_median_minutes", "message_count", "peak_hour").forEach { metric ->
            assertThrows<IllegalStateException> { read(STATS_JSON.replace("\"STYLE.burst_max\"", "\"STYLE.$metric\"")) }
        }
    }

    @Test
    fun `혼잣말 숫자, 모르는 슬롯, 덱 값 없는 혼잣말, 다른 판, 빠진 필수 문구가 있으면 앱을 띄우지 않는다`() {
        assertThrows<IllegalStateException> { read(STATS_JSON.replace("{burst}연타 알림에 폰이 떨림", "연타 알림에 폰이 떨림")) }
        assertThrows<IllegalStateException> { read(STATS_JSON.replace("{burst}연타 알림에 폰이 떨림", "3연타 알림에 폰이 떨림")) }
        assertThrows<IllegalStateException> { read(STATS_JSON.replace("{burst}연타 알림에 폰이 떨림", "{name}의 알림에 폰이 떨림")) }
        assertThrows<IllegalStateException> { read(STATS_JSON.replace("\"version\": 1", "\"version\": 2")) }
        assertThrows<IllegalStateException> { read(STATS_JSON.replace("\"HABIT.top_tie\"", "\"HABIT.top_tied\"")) }
    }

    private fun read(json: String): RecapStatCopy = RecapCopyConfiguration.readCopy(TestDossiers.mapper, json, TestRoasts.dossier.phrases)

    private fun assertAllFit(key: String, lines: RecapStatLines, slots: Slots, max: Int) {
        lines.toList().mapNotNull(slots::fillOrNull).forEach { text -> assertTrue(RecapStatLines.lengthOf(text) <= max, "$key: $text") }
    }

    private fun fitting(lines: RecapStatLines, slots: Slots, max: Int): List<String> =
        lines.toList().mapNotNull(slots::fillOrNull).filter { text -> RecapStatLines.lengthOf(text) <= max }

    companion object {
        private const val ANGRY_WORDS = 6
        private const val MIN_FITTING_CAPTIONS = 2
        private const val MIN_FITTING_ASIDES = 4
        private const val MIN_PAIR_CAPTIONS = 2
        private const val MIN_PAIR_ASIDES = 5
        private const val WORST_COUNT = "9,999번"
        private val DIGIT = Regex("[0-9]")
        private val BANNED = listOf("석탄", "탈락", "나쁜 아이", "반품", "이불 속 타자", "하위")
        private val PAIR_BANNED = listOf("단톡", "남들", "다들", "여럿", "투표", "술렁", "사람들", "방이")
        private val STATS_JSON: String by lazy { Files.readString(Path.of("src/main/resources/recap/stats.json")) }

        /** 사전에서 가장 긴 입버릇 표기. */
        private val LONGEST_PHRASE: String by lazy {
            TestRoasts.dossier.phrases.toList().map(PhraseEntry::display).maxBy(RecapStatLines::lengthOf)
        }

        private fun slotsWith(phrase: String, count: String, crowd: String?, room: String): Slots = Slots.of(
            RecapSlot.ROOM to room, RecapSlot.CROWD to crowd, RecapSlot.HOUR to "새벽 5시", RecapSlot.PEAK_COUNT to "9,999개",
            RecapSlot.RATIO_LABEL to "낮 시간 비율", RecapSlot.RATIO_VALUE to "100%", RecapSlot.RATIO_NOTE to "보통 사람의 12배",
            RecapSlot.PHRASE to phrase, RecapSlot.COUNT to count, RecapSlot.PHRASE2 to phrase, RecapSlot.COUNT2 to count,
            RecapSlot.PHRASE3 to phrase, RecapSlot.COUNT3 to count, RecapSlot.TOP_PHRASE to phrase, RecapSlot.TOP_COUNT to count,
            RecapSlot.LAUGH to "9,999개", RecapSlot.RUN to "999", RecapSlot.RUN_MONTH to "12월", RecapSlot.RUN_HOUR to "새벽 5시",
            RecapSlot.EMOJI to "👨‍👩‍👧‍👦", RecapSlot.EMOJI_COUNT to "9,999번", RecapSlot.EMOJI2 to "🎄", RecapSlot.EMOJI2_COUNT to "9,999번",
            RecapSlot.BUSIEST to "9,999개", RecapSlot.MONTH to "12월", RecapSlot.BUSIEST_DATE to "12월 31일", RecapSlot.ACTIVE to "366일", RecapSlot.WEEKDAY to "월", RecapSlot.VALUE to "100%",
            RecapSlot.CHIP to "한 번에 9.9개", RecapSlot.BURST to "999", RecapSlot.BURST_AVG to "99.9개", RecapSlot.AVG to "99.9자",
            RecapSlot.LONGEST to "9,999자", RecapSlot.KIND to "9,999번", RecapSlot.THANKS to "9,999개", RecapSlot.BUSY_MONTH to "12월",
            RecapSlot.BUSY_MONTH_COUNT to "9,999개",
        )

        /** 실제로 흔한 긴 값(세 글자 입버릇, 세 자리 횟수). */
        private val TYPICAL = slotsWith("레전드", "999번", "", "단톡")

        /** 사전에서 가장 긴 입버릇과 네 자리 횟수. */
        private val WORST: Slots by lazy { slotsWith(LONGEST_PHRASE, WORST_COUNT, "", "단톡") }

        /** 둘이 나눈 대화의 슬롯. 여럿 표시가 비어 있다. */
        private val PAIR = slotsWith("레전드", "999번", null, "갠톡")
    }
}
