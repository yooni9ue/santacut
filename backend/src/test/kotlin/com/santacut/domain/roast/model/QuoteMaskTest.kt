package com.santacut.domain.roast.model

import com.santacut.TestDossiers
import com.santacut.TestRoasts
import com.santacut.application.roast.result.RecapReportQuote
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 근거 카드·보고서 인용 이름 가림. 참여자 이름과 이름 줄기+호칭만 가리고, 가린 인용에만 가림 표시가 붙는다. */
class QuoteMaskTest {
    private val rules = TestRoasts.catalog.rules

    private fun quoteOf(text: String, speakers: List<String> = emptyList()): String {
        val participants = rules.participantNames(speakers)
        val lines = RoastLines.of(TestDossiers.selves(listOf(text)), rules, participants)
        return lines.quotes(rules.quotePattern(lines.quoteWords() + participants.toList())).find(1).orEmpty()
    }

    @Test
    fun `호칭 글자로 끝나는 흔한 말은 가리지 않는다 - 실측 '일정 픽스된거아님ㅍ'`() {
        assertEquals("일정 픽스된거아님ㅍ", quoteOf("일정 픽스된거아님ㅍ"))
        assertEquals("이거아님 저거아님", quoteOf("이거아님 저거아님"))
        assertEquals("삼각형 그려 아저씨 왔다", quoteOf("삼각형 그려 아저씨 왔다"))
        assertTrue(rules.scrub("일정 픽스된거아님ㅍ").masked.isEmpty())
    }

    @Test
    fun `호칭만 홀로 쓴 말은 가리지 않는다`() {
        assertEquals("형 뭐함", quoteOf("형 뭐함"))
        assertEquals("언니 오늘 와?", quoteOf("언니 오늘 와?"))
    }

    @Test
    fun `직함에 붙은 호칭은 이름이 아니라 가리지 않는다`() {
        assertEquals("기사님 오셨어", quoteOf("기사님 오셨어"))
        assertEquals("작가님 사인 받음", quoteOf("작가님 사인 받음"))
    }

    @Test
    fun `참여자 이름에 붙은 호칭은 가린다`() {
        assertEquals("○○ 언제 와", quoteOf("민지님 언제 와", listOf("김민지")))
    }

    @Test
    fun `참여자가 아니어도 이름 줄기를 통과한 호칭 낱말은 가리고 줄기 검사에 떨어지면 두지 않는다`() {
        assertEquals("○○ 뭐해", quoteOf("철수형 뭐해"))
        assertEquals("픽스된거님 뭐해", quoteOf("픽스된거님 뭐해"))
    }

    @Test
    fun `가림 표시는 이름을 가린 인용에만 참이다`() {
        assertTrue(QuoteText.isMasked(quoteOf("민지님 언제 와", listOf("김민지"))))
        assertFalse(QuoteText.isMasked(quoteOf("일정 픽스된거아님ㅍ")))
        assertTrue(RecapReportQuote.from(RoastReportQuote("○○ 언제 와", null)).masked)
        assertFalse(RecapReportQuote.from(RoastReportQuote("일정 픽스된거아님ㅍ", "쪽지")).masked)
    }
}
