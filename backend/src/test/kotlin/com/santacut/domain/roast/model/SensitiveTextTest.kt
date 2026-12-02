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
    fun `15차 리뷰 - 어림수·약 올리기·약도·시간이 약·성격 진단·월급날·술주사·주사위는 잡지 않는다`() {
        listOf(
            "약 10분 늦음", "약 3시간 걸림", "약 올리지 마", "자꾸 약 올려", "약도 보내 줘", "시간이 약이다", "MBTI 진단 해 봄", "성격 진단 결과 웃김",
            "월급날 쏜다", "월급 들어왔다 치킨 ㄱ", "술주사 또 시작", "주사위 굴려",
        ).forEach { text -> assertFalse(SensitiveText.reveals(text), text) }
    }

    @Test
    fun `15차 리뷰 - 이름 붙은 약과 복용 문맥, 마음의 병, 돈 사정 말을 잡는다`() {
        listOf(
            "피임약 챙겼어?", "혈압약 드셨대", "알약 삼키기 힘듦", "한약 지어 옴", "우울증약 바꿨대", "비타민약 먹었어", "정신과 예약함", "요즘 우울증 심함",
            "공황 와서 쉼", "항우울제 줄였대", "주사 맞고 옴", "약값 너무 비쌈", "카드 연체됨", "파산 신청한대", "이자 독촉 전화 옴", "생활비 모자람", "통장 잔고 0원",
        ).forEach { text -> assertTrue(SensitiveText.reveals(text), text) }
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
