package com.santacut.domain.roast.model

import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.ScoringMessage
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 장문 보고서 13판 시각·순서·발화자 검사: 작가 입력의 분 단위 시각과 장면 사실(scene_facts), 그리고 장면 사실과 어긋난 문장만 빼는 검증([ReportSceneGuard]).
 * 오너 제보 네 장면(다른 사람이 꺼낸 글램핑을 본인 제안으로 쓴 03-16 문장, 9/22 아침·오후 두 장면 엮기, 11분 걸린 양보를 '1분 만'으로, 다른 사람 답이 끼어든 두 말을
 * '연달아'로)을 합성 대화로 다시 짓는다. 말풍선은 이 테스트를 위해 새로 지은 문장이다.
 */
class ReportSceneGuardTest {
    private val rules = TestRoasts.catalog.rules
    private val contexts: LineContexts by lazy {
        val own = MESSAGES.filter(ScoringMessage::isSelf).joinToString("\n", transform = ScoringMessage::text)
        LineContexts.of(MESSAGES, (1..8).toSet(), rules, null, own, mutableListOf(), mutableListOf())
    }
    private val grounds: ReportGrounds by lazy {
        ReportGrounds({ id -> "말풍선 $id" }, { null }, emptySet(), sceneOf = contexts::sceneOf, partnerFirstStems = contexts::partnerFirstStems)
    }

    @Test
    fun `작가 입력의 본인 줄과 앞뒤 창은 월-일 시각을 분까지 싣고 화자 표시를 지킨다`() {
        val line = assertNotNull(RoastLine.of(5, MESSAGES[REBUT], rules))
        assertEquals("5|10-01 목 14:39|${line.text}", line.toInputLine())
        val burst = assertNotNull(RoastLine.of(6, MESSAGES[REBUT + 1], rules, burst = true))
        assertEquals("6|10-01 목 14:47 연달아|님들 대답", burst.toInputLine())

        val scene = contexts.sceneInput(listOf(CONCEDE_LINE)).getValue(CONCEDE_LINE.toString())
        assertTrue(scene[0].startsWith("앞2 [본인] 10-01 14:39 -10분|"), scene[0])
        assertEquals("지금 [본인] 10-01 14:49|ㅇㅋㅇㅋ 그럼 배낚시말고 딴거하자", scene[2])
        assertEquals("뒤1 [다른 사람] 10-01 14:51 +2분|ㅇㅋ", scene[3])
    }

    @Test
    fun `장면 사실은 연달아 묶음과 사이에 다른 사람이 말했는지와 분 간격을 서버가 잰다`() {
        val nudge = assertNotNull(contexts.sceneOf(NUDGE_LINE))
        assertEquals("10-01 14:47", nudge.at)
        assertEquals(NUDGE_LINE, nudge.burst)
        assertEquals(2, nudge.burstSize)
        val next = nudge.neighbors.single { neighbor -> neighbor.order == "뒤1" }
        assertTrue(next.sameBurst && !next.otherBetween && next.gapMinutes == 2L, next.toString())
        val later = nudge.neighbors.single { neighbor -> neighbor.order == "뒤3" }
        assertTrue(later.otherBetween && !later.sameBurst && later.gapMinutes == 6L, later.toString())

        val rush = assertNotNull(contexts.sceneOf(RUSH_LINE))
        assertNull(rush.burst, "다른 사람이 답한 뒤 보낸 말은 앞 묶음과 이어지지 않는다")
        val json = TestRoasts.mapper.writeValueAsString(nudge)
        listOf("\"at\":\"10-01 14:47\"", "\"burst_size\":2", "\"gap_minutes\":2", "\"other_between\":true", "\"same_burst\":true").forEach { field ->
            assertTrue(field in json, json)
        }
        assertFalse("sceneTimes" in json || "time" in json.replace("\"other_between\"", ""), json)
    }

    @Test
    fun `같은 날 아침 예약 말과 오후 다른 사람 거절은 장면 번호가 달라 한 장면으로 보지 않는다`() {
        val morning = assertNotNull(contexts.sceneOf(MORNING_LINE))
        val afternoon = assertNotNull(contexts.sceneOf(AFTERNOON_LINE))
        assertNotEquals(morning.scene, afternoon.scene)
        assertTrue(morning.neighbors.none { neighbor -> neighbor.at.endsWith("15:10") }, morning.toString())
    }

    @Test
    fun `양보 간격은 서버가 잰 11분만 받고 1분 만이라고 쓴 문장은 뺀다`() {
        val concede = ReportSceneGuard(grounds, setOf(CONCEDE_LINE))
        assertEquals(ReportSceneGuard.TIME_GAP, concede.problemIn("거절을 듣고 1분 만의 양보가 나왔어요."))
        assertNull(concede.problemIn("거절에서 양보까지 11분 만에 마음을 바꿨어요."))
        assertEquals(ReportSceneGuard.TIME_GAP, concede.problemIn("한 시간 뒤에 양보했어요."))
        assertNull(concede.problemIn("약속한 시간 뒤로 미루자는 말이었어요."), "낱말 안의 한은 시간 간격의 수가 아니다")
        assertEquals(ReportSceneGuard.TIME_GAP, ReportSceneGuard(grounds, emptySet()).problemIn("11분 뒤에 양보했어요."), "가리킨 줄이 없으면 간격을 쓸 수 없다")
    }

    @Test
    fun `다른 사람 답이 끼어든 두 말을 연달아라고 쓴 문장은 빼고 한 묶음 안이거나 서버 연타 수면 받는다`() {
        assertEquals(ReportSceneGuard.BURST, ReportSceneGuard(grounds, setOf(NUDGE_LINE, RUSH_LINE)).problemIn("님들 대답과 보면 바로 대답좀을 연달아 보냈어요."))
        assertEquals(ReportSceneGuard.BURST, ReportSceneGuard(grounds, setOf(RUSH_LINE)).problemIn("재촉을 연달아 보냈어요."))
        assertNull(ReportSceneGuard(grounds, setOf(NUDGE_LINE, CONCEDE_LINE)).problemIn("대답 재촉과 양보를 연달아 보냈어요."))
        val counted = ReportGrounds({ null }, { null }, setOf("8"))
        assertNull(ReportSceneGuard(counted, emptySet()).problemIn("올해 최고 8연타 기록이 남았어요."))
    }

    @Test
    fun `다른 날 날짜를 쓰거나 다른 사람이 먼저 꺼낸 글램핑을 본인 제안으로 쓴 문장은 뺀다`() {
        val seosan = ReportSceneGuard(grounds, setOf(SEOSAN_LINE))
        assertEquals(ReportSceneGuard.DATE, seosan.problemIn("3월 16일에 서산 이야기를 꺼냈어요."))
        assertNull(seosan.problemIn("3월 17일 오전에 서산을 물었어요."))
        assertEquals(ReportSceneGuard.PROPOSAL, seosan.problemIn("서산 글램핑을 제안했어요."))
        assertNull(seosan.problemIn("상대가 꺼낸 글램핑에 서산을 제안했어요."), "다른 사람을 주어로 쓴 문장은 받는다")
        assertNull(ReportSceneGuard(grounds, setOf(BOARD_LINE)).problemIn("보드게임 카페를 먼저 제안했어요."))
    }

    @Test
    fun `메시지가 없던 날을 쓴 문장은 서버 사실에 그 날이 있어도 빼고 마지막 대화 뒤 선물 도착일만 받는다`() {
        val talked = ReportGrounds(
            { null }, { null }, emptySet(), factText = "{\"facts\":[\"첫 ㄱㄱ 1월 9일\",\"선물 도착 12월 26일 새벽\"]}",
            sceneOf = contexts::sceneOf, messageDays = contexts.messageDays(),
        )
        val guard = ReportSceneGuard(talked, setOf(SEOSAN_LINE))
        assertEquals(ReportSceneGuard.DATE, guard.problemIn("첫 ㄱㄱ는 2026년 1월 9일 14:18이었어요."))
        assertEquals(ReportSceneGuard.DATE, guard.problemIn("01-09에 처음 ㄱㄱ를 외쳤어요."))
        assertNull(guard.problemIn("선물은 12월 26일 새벽에 도착해요."))
        assertNull(guard.problemIn("3월 17일 오전에 서산을 물었어요."))
    }

    @Test
    fun `서버 사실에 없는 전체 평균이나 보통 사람 비교는 빼고 사실에 같은 말과 숫자가 있으면 받는다`() {
        val facts = ReportGrounds({ null }, { null }, setOf("72", "4"), factText = "{\"comparison\":\"전체 평균 72점\"}")
        assertEquals("보통 사람", facts.unbackedComparisonIn("보통 사람의 4배예요."))
        assertEquals("전체 평균", facts.unbackedComparisonIn("전체 평균 4점보다 높아요."))
        assertNull(facts.unbackedComparisonIn("전체 평균 72점보다 높아요."))
    }

    @Test
    fun `보고서 검증은 어긋난 문장만 빼고 뺀 사유를 센다`() {
        val answer = TestRoasts.mapper.readValue(Files.readString(FIXTURE), ReportAnswer::class.java)
        val withGap = answer.copy(
            sections = answer.sections.map { section ->
                if (section.key != ReportSectionKind.NAUGHTY.key) {
                    section
                } else {
                    section.copy(
                        paragraphs = listOf(section.paragraphs.first() + " 거절을 듣고 1분 만의 양보가 나왔어요. 거절에서 양보까지는 11분 뒤였어요.") + section.paragraphs.drop(1),
                        lineIds = listOf(CONCEDE_LINE),
                    )
                }
            },
        )
        val fixtureGrounds = ReportGrounds(FIXTURE_LINES::get, { null }, ReportGrounds.numbersIn(FIXTURE_NUMBERS), sceneOf = contexts::sceneOf)

        val check = withGap.review(fixtureGrounds)
        val report = assertNotNull(check.report, check.reason)
        val naughty = report.sections.single { section -> section.key == ReportSectionKind.NAUGHTY.key }.paragraphs.first()
        assertFalse("1분 만" in naughty, naughty)
        assertTrue("11분 뒤" in naughty, naughty)
        assertEquals(1, check.dropReasons[ReportSceneGuard.TIME_GAP], check.dropReasons.toString())
        assertTrue(withGap.keepsShapeOf(withGap) && !withGap.keepsShapeOf(answer), "가리킨 줄 번호도 짜임이다")
    }

    companion object {
        private const val PARTNER = "다른사람"
        private val FIXTURE: Path = Path.of("src/test/resources/fixtures/recap-report/answer.json")
        private val FIXTURE_LINES = mapOf(1 to "이번 주 금요일 다 모여 ㄱㄱ 장소는 내가 잡을게", 3 to "고마워 진짜 덕분에 살았다")
        private const val FIXTURE_NUMBERS = "3,412개 23일 349개 73.90 65 +8.90 '고마워' 53번 '화이팅' 18번 82 76 70 64 30 25 20 5.2"

        private const val SEOSAN_LINE = 1
        private const val BOARD_LINE = 2
        private const val MORNING_LINE = 3
        private const val AFTERNOON_LINE = 4
        private const val NUDGE_LINE = 6
        private const val CONCEDE_LINE = 7
        private const val RUSH_LINE = 8

        /** 메시지 목록에서 14:39 반박 메시지 자리. */
        private const val REBUT = 9

        private fun at(month: Int, day: Int, hour: Int, minute: Int, text: String, speaker: String = ScoringMessage.SELF): ScoringMessage =
            ScoringMessage(LocalDateTime.of(2026, month, day, hour, minute), text, speaker)

        /** 합성 타임라인. 본인 줄 번호는 1(서산), 2(보드게임), 3(9/22 아침), 4(9/22 오후), 5(반박), 6(대답 재촉), 7(양보), 8(재촉)이다. */
        private val MESSAGES = listOf(
            at(3, 17, 11, 13, "주말 어디 가지", PARTNER),
            at(3, 17, 11, 14, "걍 글램핑을 쎄릴까", PARTNER),
            at(3, 17, 11, 15, "서산 ㄱ?"),
            at(3, 17, 16, 45, "보드게임 카페 가자"),
            at(9, 22, 9, 56, "10/3은 배 예약 다찻네"),
            at(9, 22, 15, 10, "아 시러 배낚시 하면 정신없엉", PARTNER),
            at(9, 22, 15, 12, "그럼 뭐함"),
            at(10, 1, 14, 30, "다음 주 뭐 하지", PARTNER),
            at(10, 1, 14, 38, "배낚시는 싫어", PARTNER),
            at(10, 1, 14, 39, "3시간하는건데"),
            at(10, 1, 14, 47, "님들 대답"),
            at(10, 1, 14, 49, "ㅇㅋㅇㅋ 그럼 배낚시말고 딴거하자"),
            at(10, 1, 14, 51, "ㅇㅋ", PARTNER),
            at(10, 1, 14, 53, "보면 바로 대답좀"),
        )
    }
}
