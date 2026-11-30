package com.santacut.domain.roast.model

import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.ScoringMessage
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리캡 13차(작가 프롬프트 18판): 이름 가리기 회귀, 근거 판정, 훅 줄 표시, 카드 살리기, 밈 틀 메뉴, 결론 꼴, 판정·한마디·칭호 근거, 말수 적은 사람.
 * 예문은 이 테스트를 위해 새로 지은 합성 문장이다(합성 대화 여섯 개와 골드 덱 문장을 옮기지 않는다).
 */
class RecapRound13Test {
    private val rules = TestRoasts.catalog.rules

    @Test
    fun `차례 말 번째는 다른 사람이 두 번째야라고 해도 이름으로 배우지 않는다`() {
        assertNull(NameStems(rules.nameSurnames.toSet(), rules.nameExceptions.toSet()).split("번째야"))
        assertFalse("번째" in rules.scrub("이번엔 두 번째야").names)
        assertTrue(rules.bareGivenNamesIn("두 번째야") { false }.isEmpty())

        val messages = listOf(message(0, "이번 주만 세 번째 지각 아님?"), message(1, "아니 두 번째야", PARTNER))
        val masked = mutableListOf<String>()
        val learned = mutableListOf<String>()
        val contexts = LineContexts.of(messages, setOf(1), rules, null, "이번 주만 세 번째 지각 아님?", masked, learned)

        assertFalse("번째" in learned, learned.toString())
        assertEquals(listOf("[다른 사람] +1분|아니 두 번째야"), contexts.toInput(listOf(1)).getValue("1"))
    }

    @Test
    fun `앞뒤 창의 요일과 해야 꼴은 이름으로 가리지 않고 성명 꼴은 그대로 가린다`() {
        assertTrue(rules.bareFullNamesIn("오늘 신청해야 목요일 도착함") { false }.isEmpty())
        assertEquals(listOf("박서진"), rules.bareFullNamesIn("박서진 오늘 신청해야 목요일 도착함") { false })
    }

    private fun message(minute: Long, text: String, speaker: String = ScoringMessage.SELF): ScoringMessage =
        ScoringMessage(LocalDateTime.of(2026, 6, 12, 20, 0).plusMinutes(minute), text, speaker)

    companion object {
        private const val PARTNER = "다른사람"
    }
}
