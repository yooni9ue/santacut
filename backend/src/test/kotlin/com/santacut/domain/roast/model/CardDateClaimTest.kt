package com.santacut.domain.roast.model

import com.santacut.TestRoasts
import org.junit.jupiter.api.Test
import java.time.MonthDay
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 이슈 #260: 카드 문장의 날짜와 횟수가 대화에 있던 날, 서버가 센 횟수와 맞는지 본다. */
class CardDateClaimTest {
    private val rules = TestRoasts.catalog.rules
    private val sceneDays = setOf(MonthDay.of(11, 23), MonthDay.of(11, 22))

    @Test
    fun `메시지가 없던 날을 적은 문장은 그 날짜 표기를 돌려준다`() {
        assertEquals("11월 18일", CardDateClaim.unsupportedIn("11월 18일 '여기 7시쯤 도착할듯' 보냄", sceneDays, emptyList()))
    }

    @Test
    fun `고른 말풍선과 앞뒤 창을 보낸 날이나 서버 사실에 적힌 날은 받는다`() {
        assertNull(CardDateClaim.unsupportedIn("11월 23일 18일 당일치기 ㄱㄱ 외침", sceneDays, emptyList()))
        assertNull(CardDateClaim.unsupportedIn("3월 17일 하루 31개 폭주함", emptySet(), listOf("최다일 3월 17일 · 31개")))
        assertNull(CardDateClaim.unsupportedIn("3일 연속 출석함", emptySet(), emptyList()), "날짜가 아닌 'N일 연속'은 보지 않는다")
    }

    @Test
    fun `횟수 단위가 붙은 수는 근거 글에도 횟수로 있어야 하고 대화의 시각 숫자로는 받쳐 주지 않는다`() {
        assertEquals("6", rules.numberIn("하루 6개씩 폭주함", sources = listOf("6시에 보자")))
        assertEquals("1", rules.numberIn("'ㄱ?' 1회로 끝냄", sources = listOf("1시쯤 ㄱ?")))
        assertNull(rules.numberIn("'ㄱㄱ' 24회 외침", sources = listOf("24번")), "칩의 24번이 24회를 받쳐 준다")
        assertNull(rules.numberIn("7시쯤 도착한다며", sources = listOf("여기 7시쯤 도착")), "시각은 대화에 나온 수를 그대로 옮겨 써도 된다")
        assertEquals("6", rules.numberIn("6개월 만에 6개 보냄", sources = listOf("6개월")), "'6개월'은 횟수가 아니라 '6개'를 받쳐 주지 않는다")
    }
}
