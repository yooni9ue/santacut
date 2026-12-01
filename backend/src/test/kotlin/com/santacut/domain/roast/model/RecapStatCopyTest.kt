package com.santacut.domain.roast.model

import com.santacut.TestDossiers
import com.santacut.TestRecapStats
import com.santacut.domain.dossier.model.Slots
import com.santacut.domain.global.config.RecapCopyConfiguration
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 리캡 기록 카드 문구(recap/stats.json). 채운 뒤 글자 수, 혼잣말의 숫자·겹침, 후보 수, 금지 지표를 배포 전에 막는다. */
class RecapStatCopyTest {
    private val templates = TestRecapStats.copy.templates.toMap()

    @Test
    fun `실제 문구는 위반 없이 읽히고 네 종류 모두 문구가 있다`() {
        assertEquals(emptyList(), TestRecapStats.copy.violations())
        RecapStatKind.entries.forEach { kind -> assertTrue(templates.keys.any { key -> key.startsWith(kind.name + ".") }, kind.name) }
    }

    @Test
    fun `첫 박자와 한 줄과 혼잣말은 가장 긴 슬롯 값을 채워도 모두 상한 안이다`() {
        templates.forEach { (key, template) ->
            assertAllFit(key, template.teaser, RecapStat.MAX_TEASER_LENGTH)
            assertAllFit(key, template.captions, RecapStat.MAX_CAPTION_LENGTH)
            assertAllFit(key, template.asides, RecapStat.MAX_ASIDE_LENGTH)
        }
    }

    @Test
    fun `큰 값과 덧붙는 사실은 가장 긴 슬롯 값에서도 마지막 후보가 상한 안이라 빈칸이 나지 않는다`() {
        templates.forEach { (key, template) ->
            assertTrue(fitting(template.big, RecapStat.MAX_BIG_VALUE_LENGTH).isNotEmpty(), "$key.big")
            template.secondaries.toList().lastOrNull()?.let { last -> assertTrue(length(WORST.fill(last)) <= RecapStat.MAX_SECONDARY_LENGTH, "$key: $last") }
        }
    }

    @Test
    fun `혼잣말은 변형마다 여섯 개 이상이고 숫자가 없으며 변형끼리나 숫자 카드 혼잣말과 겹치지 않는다`() {
        val asides = templates.values.flatMap { template -> template.asides.toList() }
        val numbersAsides = VolumeBucket.entries.flatMap(VolumeBucket::asides)

        templates.forEach { (key, template) -> assertTrue(template.asides.size() >= RecapStatTemplate.MIN_ASIDES, key) }
        assertFalse(asides.any { text -> DIGIT.containsMatchIn(text) })
        assertEquals(asides.size, asides.toSet().size)
        assertTrue(asides.none(numbersAsides::contains))
    }

    @Test
    fun `혼잣말에 벌주는 말이나 누구에게나 붙는 이불 속 문구를 쓰지 않는다`() {
        val asides = templates.values.flatMap { template -> template.asides.toList() + template.captions.toList() }

        BANNED.forEach { word -> assertTrue(asides.none { text -> word in text }, word) }
    }

    @Test
    fun `스타일 카드에 삐 처리, 답장, 울음이나 다른 카드와 겹치는 지표를 쓰면 앱을 띄우지 않는다`() {
        listOf("bleep_density", "reply_median_minutes", "message_count", "peak_hour").forEach { metric ->
            val json = STATS_JSON.replace("\"STYLE.burst_max\"", "\"STYLE.$metric\"")
            assertThrows<IllegalStateException> { RecapCopyConfiguration.readCopy(TestDossiers.mapper, json) }
        }
    }

    @Test
    fun `혼잣말에 숫자를 직접 쓰거나 모르는 슬롯을 쓰면 앱을 띄우지 않는다`() {
        assertThrows<IllegalStateException> { read(STATS_JSON.replace("받는 쪽 알림은 드럼 솔로였음", "받는 쪽 알림은 3번 울렸음")) }
        assertThrows<IllegalStateException> { read(STATS_JSON.replace("받는 쪽 알림은 드럼 솔로였음", "{name}의 알림은 드럼 솔로")) }
        assertThrows<IllegalStateException> { read(STATS_JSON.replace("\"version\": 1", "\"version\": 2")) }
    }

    private fun read(json: String): RecapStatCopy = RecapCopyConfiguration.readCopy(TestDossiers.mapper, json)

    private fun assertAllFit(key: String, lines: RecapStatLines, max: Int) {
        lines.toList().forEach { line -> assertTrue(length(WORST.fill(line)) <= max, "$key: ${WORST.fill(line)}") }
    }

    private fun fitting(lines: RecapStatLines, max: Int): List<String> = lines.toList().map(WORST::fill).filter { text -> length(text) <= max }

    private fun length(text: String): Int = text.codePointCount(0, text.length)

    companion object {
        private val DIGIT = Regex("[0-9]")
        private val BANNED = listOf("석탄", "탈락", "나쁜 아이", "반품", "이불 속 타자", "하위")
        private val STATS_JSON: String by lazy { Files.readString(Path.of("src/main/resources/recap/stats.json")) }

        /** 실제로 나올 수 있는 긴 값으로 채운 슬롯. 입버릇은 세 글자, 횟수·개수는 네 자리다. */
        private val WORST = Slots.of(
            "room" to "단톡", "hour" to "새벽 5시", "peak_count" to "9,999개", "ratio_label" to "낮 시간 비율", "ratio_value" to "100%",
            "ratio_note" to "보통 사람의 12.5배", "phrase" to "레전드", "count" to "999번", "phrase2" to "미쳤다", "count2" to "999번",
            "phrase3" to "고마워", "count3" to "999번", "top_phrase" to "고마워", "top_count" to "9,999번", "laugh" to "9,999개", "run" to "999",
            "run_month" to "12월", "run_hour" to "새벽 5시", "emoji" to "😂", "emoji_count" to "9,999번", "emoji2" to "🎄", "emoji2_count" to "9,999번",
            "busiest" to "9,999개", "month" to "12월", "active" to "366일", "weekday" to "월", "value" to "100%", "chip" to "한 번에 9.9개",
            "burst" to "999", "burst_avg" to "99.9개", "avg" to "99.9자", "longest" to "9,999자", "kind" to "9,999번", "thanks" to "9,999개",
        )
    }
}
