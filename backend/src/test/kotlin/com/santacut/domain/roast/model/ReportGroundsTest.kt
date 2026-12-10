package com.santacut.domain.roast.model

import org.junit.jupiter.api.Test
import java.time.MonthDay
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 이슈 #217 보고서 숫자·날짜 근거 규칙. 서버 사실에 없는 횟수·백분율과 대화가 없던 날을 가려낸다.
 */
class ReportGroundsTest {
    private val factText = """{"count_facts":{"facts":["본인 말풍선 244개(사진·이모티콘 포함)","물음표 든 본인 말풍선 82개(33.6%)","'ㄱㄱ' 24번","'ㄱ?' 22번"]},"style":0.336}"""
    private val grounds = ReportGrounds({ null }, { null }, emptySet(), factText, messageDays = setOf(MonthDay.of(1, 16), MonthDay.of(11, 23)))

    @Test
    fun `서버 사실에 있는 횟수와 개수는 받는다`() {
        assertNull(grounds.unbackedCountIn("올해 'ㄱㄱ'를 24번, 'ㄱ?'를 22번 외쳤다."))
        assertNull(grounds.unbackedCountIn("본인 말풍선은 244개였다."))
    }

    @Test
    fun `서버 사실에 없는 횟수와 개수는 작은 수여도 지어낸 셈으로 본다`() {
        assertEquals("10번", grounds.unbackedCountIn("'ㄱ?'는 10번뿐이었다."))
        assertEquals("113개", grounds.unbackedCountIn("누군가는 113개를 보냈다."))
        assertEquals("3회", grounds.unbackedCountIn("하루에 3회 재촉했다."))
    }

    @Test
    fun `백분율은 서버 사실 그대로이거나 소수 첫째 자리 반올림만 받고 정수로 다시 반올림한 값은 뺀다`() {
        assertNull(grounds.unbackedCountIn("물음표 비율은 33.6%다."))
        assertEquals("34%", grounds.unbackedCountIn("물음표가 34% 말풍선에 붙었다."))
        assertEquals("40%", grounds.unbackedCountIn("물음표가 40% 말풍선에 붙었다."))
        assertEquals("33.7%", grounds.unbackedCountIn("물음표 비율은 33.7%다."))
    }

    @Test
    fun `순번·줄 번호·개월·회차는 셈으로 보지 않는다`() {
        assertNull(grounds.unbackedCountIn("3번째 장면, 12번 줄, 5개월 동안, 2회차 약속."))
    }

    @Test
    fun `N월 N일과 말풍선 때 꼴 MM-dd를 날짜로 읽는다`() {
        assertEquals(setOf(MonthDay.of(1, 9), MonthDay.of(3, 16)), ReportGrounds.datesIn("1월 9일 14:18과 03-16 13:56"))
        assertEquals(emptySet(), ReportGrounds.datesIn("3-4개, 2026-13-40"))
    }

    @Test
    fun `대화가 있던 날만 대화 날로 보고 마지막 대화 뒤 날은 앞으로 올 날로 본다`() {
        assertTrue(grounds.isTalkDay(MonthDay.of(1, 16)))
        assertFalse(grounds.isTalkDay(MonthDay.of(1, 9)))
        assertTrue(grounds.isAfterTalk(MonthDay.of(12, 26)))
        assertFalse(grounds.isAfterTalk(MonthDay.of(1, 9)))
        assertTrue(ReportGrounds({ null }, { null }, emptySet()).isTalkDay(MonthDay.of(1, 9)), "대화 날을 모르면 따지지 않는다")
    }
}
