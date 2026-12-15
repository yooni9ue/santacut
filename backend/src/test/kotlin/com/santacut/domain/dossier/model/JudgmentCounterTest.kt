package com.santacut.domain.dossier.model

import com.santacut.TestDossiers
import com.santacut.TestJudgmentChats
import org.junit.jupiter.api.Test
import java.time.format.DateTimeFormatter
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 심판 덱 방 안 비교 재료(사람마다 개수, 단짝, 올해의 장면)를 원본 메시지에서 그대로 세는지. */
class JudgmentCounterTest {
    private val messages = TestJudgmentChats.messages()
    private val tally = TestDossiers.tally(messages).withNamesMasked(TestJudgmentChats.SPEAKER_NAMES)
    private val judgment = assertNotNull(tally.stats.judgment)

    @Test
    fun `사람마다 말풍선 수와 물음표 수는 원본 메시지 수와 같고 본인 줄은 기존 조서 집계와 같다`() {
        val bySpeaker = messages.groupingBy { message -> JudgmentCounter.labelOf(message.speaker) }.eachCount()
        assertEquals(bySpeaker, judgment.speakers.associate { speaker -> speaker.speaker to speaker.messageCount })
        val self = assertNotNull(judgment.self())
        assertEquals(tally.stats.messageCount(), self.messageCount)
        assertEquals(messages.count { message -> message.isSelf() && message.asksQuestion() }, self.questionCount)
        assertEquals(assertNotNull(tally.stats.room).messageCount, judgment.speakers.sumOf(SpeakerTally::messageCount))
        assertEquals(messages.count { message -> message.isSelf() && message.localTime.hour < JudgmentCounter.NIGHT_END_HOUR }, self.nightCount)
        assertEquals(judgment.speakers.sortedByDescending(SpeakerTally::messageCount), judgment.speakers)
    }

    @Test
    fun `가장 많이 주고받은 상대는 차례가 바뀐 횟수로 고른다`() {
        val partner = assertNotNull(judgment.partner)
        val switches = messages.zipWithNext().filter { (before, after) -> before.speaker != after.speaker && (before.isSelf() || after.isSelf()) }
            .groupingBy { (before, after) -> JudgmentCounter.labelOf(if (before.isSelf()) after.speaker else before.speaker) }.eachCount()
        assertEquals(switches.maxBy { entry -> entry.value }.key, partner.speaker)
        assertEquals(switches.getValue(partner.speaker), partner.exchangeCount)
    }

    @Test
    fun `올해의 장면은 가장 바쁜 날의 실제로 이어진 줄이고 이름과 링크를 가린다`() {
        val scene = assertNotNull(judgment.scene)
        assertEquals("2026-03-14", scene.date)
        assertEquals(messages.count { message -> DossierCalendar.dayOf(message).toString() == scene.date }, scene.messageCount)
        assertTrue(scene.lines.size in SceneTally.MIN_LINES..SceneTally.MAX_LINES)
        val format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        scene.lines.forEach { line ->
            val source = messages.single { message -> message.localTime.format(format) == line.sentAt && JudgmentCounter.labelOf(message.speaker) == line.speaker }
            assertFalse(source.isPlaceholder())
        }
        assertEquals("○○ 오늘 모임 몇 시야", scene.lines.first().text)
        assertTrue(scene.lines.none { line -> "산타" in line.text || "example" in line.text }, scene.lines.toString())
        assertEquals(SpeakerTally.SELF, scene.lines[1].speaker)
    }

    @Test
    fun `같은 메시지는 늘 같은 재료가 되고 저장 JSON을 다시 읽어도 같다`() {
        val again = TestDossiers.tally(messages).withNamesMasked(TestJudgmentChats.SPEAKER_NAMES).stats
        assertEquals(judgment, again.judgment)
        val json = TestDossiers.mapper.writeValueAsString(tally.stats)
        assertEquals(json, TestDossiers.mapper.writeValueAsString(again))
        assertEquals(judgment, TestDossiers.mapper.readValue(json, DossierStats::class.java).judgment)
        assertFalse("null" in TestDossiers.mapper.writeValueAsString(judgment))
    }

    @Test
    fun `이 값을 세기 전 저장 JSON은 재료 없이 읽고 혼자 말한 대화와 표본 집계는 재료가 없다`() {
        val old = TestDossiers.mapper.readTree(TestDossiers.mapper.writeValueAsString(tally.stats)) as tools.jackson.databind.node.ObjectNode
        old.remove("judgment")
        assertNull(TestDossiers.mapper.treeToValue(old, DossierStats::class.java).judgment)
        assertNull(TestDossiers.tally(TestDossiers.selves(listOf("혼자 말하기", "또 혼자"))).stats.judgment)
        assertNull(tally.withoutRoom().stats.judgment)
    }
}
