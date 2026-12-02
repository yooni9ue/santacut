package com.santacut.domain.roast.model

import com.santacut.TestDossiers
import com.santacut.TestRoasts
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 건강·약·돈 사정이 드러나는 줄은 공유 덱 말풍선 후보와 앞뒤 창에 싣지 않는다(15차). */
class SensitiveTextTest {
    private val rules = TestRoasts.catalog.rules

    @Test
    fun `약·병원·돈 사정이 드러나는 말을 잡고 약속·예약·약간 같은 흔한 낱말은 잡지 않는다`() {
        listOf("다행이다 약 잘 챙겨 먹어줘서 고마워", "감기약 먹었어?", "내일 병원 가", "대출 이자 너무 비싸", "카드값 나가면 끝임").forEach { text ->
            assertTrue(SensitiveText.reveals(text), text)
        }
        listOf("내일 약속 잡자", "예약 7시로 함", "약간 늦을 듯", "이거 약하다 ㅋㅋ").forEach { text -> assertFalse(SensitiveText.reveals(text), text) }
    }

    @Test
    fun `민감한 본인 줄은 순번만 쓰고 말풍선 후보에서 빼며 남은 줄의 순번은 그대로다`() {
        val messages = TestDossiers.selves(listOf("오늘 점심 뭐 먹지", "다행이다 약 잘 챙겨 먹어줘서 고마워", "저녁은 곱창 ㄱㄱ"))
        val lines = RoastLines.of(messages, rules)

        assertEquals(setOf(1, 3), lines.numbers())
        assertTrue(lines.texts().none { text -> "약" in text }, lines.texts().toString())
    }

    @Test
    fun `민감한 메시지는 다른 줄의 앞뒤 창에도 싣지 않는다`() {
        val start = TestDossiers.START
        val messages = listOf(
            TestDossiers.self(start, "오늘 점심 뭐 먹지"),
            TestDossiers.partner(start.plusMinutes(1), "나 아까 병원 다녀옴"),
            TestDossiers.partner(start.plusMinutes(2), "곱창 어때"),
        )
        val contexts = LineContexts.of(messages, setOf(1), rules, null, "", mutableListOf(), mutableListOf())

        assertEquals(listOf("곱창 어때"), contexts.partnerTextsOf(1))
    }
}
