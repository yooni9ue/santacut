package com.santacut.domain.roast.model

import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.ScoringMessage
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 이슈 #226: 11월 23일 장면(상대 '19일 점심 이후 가능', 본인 '18일 당일치기')을 보고서가 날짜 없이 '일정과 장소를 대신 정해 달라고 요청했어요'로 썼다.
 * 장면 말풍선의 날짜 표현을 작가 입력(scene_facts.mentioned_dates)에 싣고, 일정 문장이 그 날짜를 쓰는지 검증하는지 본다. 말풍선은 이 테스트를 위해 지은 문장이다.
 */
class SceneDateTest {
    private val rules = TestRoasts.catalog.rules
    private val contexts: LineContexts by lazy {
        val own = MESSAGES.filter(ScoringMessage::isSelf).joinToString("\n", transform = ScoringMessage::text)
        LineContexts.of(MESSAGES, setOf(TRIP_LINE), rules, null, own, mutableListOf(), mutableListOf())
    }
    private val guard: ReportSceneGuard by lazy {
        ReportSceneGuard(ReportGrounds({ id -> "말풍선 $id" }, { null }, emptySet(), sceneOf = contexts::sceneOf), setOf(TRIP_LINE))
    }

    @Test
    fun `말풍선의 날짜 표현과 때 말을 말한 사람과 함께 뽑고 날이 아닌 일 표현은 뺀다`() {
        assertEquals(listOf(SceneDate("19일 점심 이후", false)), SceneDate.allIn("19일 점심 이후 가능", false))
        assertEquals(listOf(SceneDate("18일 당일치기", true), SceneDate("금요일", true)), SceneDate.allIn("18일 당일치기 ㄱ? 아님 금요일", true))
        assertEquals(listOf(SceneDate("11월 19일", false)), SceneDate.allIn("11월 19일은 돼", false))
        assertTrue(SceneDate.allIn("3일 연속 야근, 2일간 출장, 1일차, 일정 봐야지", true).isEmpty())
        assertEquals("19일 점심 이후 (상대)", SceneDate("19일 점심 이후", false).label())
    }

    @Test
    fun `장면 사실은 가운데 줄과 앞뒤 창 말풍선에 나온 날짜를 보낸 순서대로 싣는다`() {
        val fact = assertNotNullFact()

        assertEquals(listOf("19일 점심 이후 (상대)", "18일 당일치기 (본인)"), fact.mentionedDates.map(SceneDate::label))
        val json = JsonMapper.builder().build().writeValueAsString(fact)
        assertTrue(json.contains("\"mentioned_dates\":[\"19일 점심 이후 (상대)\",\"18일 당일치기 (본인)\"]"))
    }

    @Test
    fun `일정 장면을 날짜 없이 쓴 문장과 장면에 없는 날을 쓴 문장은 빼고 날짜를 넣은 문장은 받는다`() {
        assertEquals(ReportSceneGuard.SCENE_DATE, guard.problemIn("본인은 일정과 장소를 대신 정해 달라고 요청했어요."))
        assertEquals(ReportSceneGuard.SCENE_DATE, guard.problemIn("상대는 20일 점심 이후 가능하다고 했어요."))
        assertNull(guard.problemIn("상대는 19일 점심 이후 가능하다고 했고, 본인은 18일 당일치기 일정을 내밀었어요."))
        assertNull(guard.problemIn("본인은 결국 장소 고르기를 넘겼어요."), "일정·날짜를 말하지 않는 문장은 따지지 않는다")
    }

    @Test
    fun `장면 날짜 규칙은 날짜 표현이 있는 장면 사실이 있을 때만 숫자 없이 싣는다`() {
        assertFalse(SceneDate.RULE.any(Char::isDigit))
    }

    private fun assertNotNullFact(): SceneFact = requireNotNull(contexts.sceneOf(TRIP_LINE))

    companion object {
        private const val PARTNER = "상대1"
        private const val TRIP_LINE = 1

        private fun at(hour: Int, minute: Int, text: String, speaker: String = ScoringMessage.SELF): ScoringMessage =
            ScoringMessage(LocalDateTime.of(2026, 11, 23, hour, minute), text, speaker)

        private val MESSAGES = listOf(
            at(12, 28, "다음 주 언제 돼", PARTNER),
            at(12, 30, "19일 점심 이후 가능", PARTNER),
            at(12, 31, "18일 당일치기는?"),
            at(12, 33, "니가 정해", PARTNER),
        )
    }
}
