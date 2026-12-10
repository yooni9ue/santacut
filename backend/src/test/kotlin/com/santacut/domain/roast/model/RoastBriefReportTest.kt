package com.santacut.domain.roast.model

import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.ScoringMessage
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import java.time.MonthDay
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * 이슈 #217 장문 보고서 검증이 작가 입력에서 얻는 근거: 참여자가 아닌 사람 이름 꼴 낱말과 대화가 있던 날. 말풍선은 이 테스트를 위해 새로 지은 문장이다.
 */
class RoastBriefReportTest {
    private val brief: RoastBrief by lazy { TestRoasts.brief(MESSAGES) }

    @Test
    fun `파일에 없는 사람 이름을 화자처럼 쓴 문장은 이름 꼴 낱말을 찾는다`() {
        assertEquals("김윤아", brief.reportNameIn("김윤아 113개, 최지원 63개로 대화를 이끌었어요.", TestRoasts.catalog.rules))
        assertEquals("최지원", brief.reportNameIn("방장은 최지원 63번, 그다음이 본인이에요.", TestRoasts.catalog.rules))
    }

    @Test
    fun `성으로 시작하는 흔한 말에 조사나 점수가 붙은 꼴은 이름으로 보지 않는다`() {
        assertNull(brief.reportNameIn("공감이 82점으로 가장 높아요.", TestRoasts.catalog.rules))
        assertNull(brief.reportNameIn("산타 장부에는 응원 담당으로 적었어요.", TestRoasts.catalog.rules))
    }

    @Test
    fun `상대라고만 부른 문장과 본인 말에 나온 낱말은 이름으로 보지 않는다`() {
        assertNull(brief.reportNameIn("상대가 19일 점심 이후 가능하다고 하자 바로 18일 당일치기를 밀었어요.", TestRoasts.catalog.rules))
        assertNull(brief.reportNameIn("'4월첫재쭈 ㄱㄱㅍ'로 약속을 소집했어요.", TestRoasts.catalog.rules))
    }

    @Test
    fun `대화가 있던 날은 본인과 상대 메시지의 날 전부다`() {
        assertEquals(setOf(MonthDay.of(3, 16), MonthDay.of(11, 23)), brief.reportMessageDays())
    }

    companion object {
        private const val PARTNER = "상대"

        private fun at(month: Int, day: Int, minute: Int, text: String, speaker: String = ScoringMessage.SELF): ScoringMessage =
            ScoringMessage(LocalDateTime.of(2026, month, day, 13, minute), text, speaker)

        private val MESSAGES = listOf(
            at(3, 16, 50, "4월 언제 감", PARTNER),
            at(3, 16, 56, "4월첫재쭈 ㄱㄱㅍ"),
            at(3, 16, 57, "ㅇㅋ", PARTNER),
            at(11, 23, 1, "19일 점심 이후 가능", PARTNER),
            at(11, 23, 2, "18일 당일치기 ㄱ?"),
            at(11, 23, 3, "ㅇㅋㅇㅋ"),
        )
    }
}
