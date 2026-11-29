package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.phrase
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 리캡 8차: 떨어진 사유를 운영 로그에 남긴다. 사유는 검증 문구와 작가 문장 조각이지만 본인 말을 옮긴 조각은 가리고, 사유마다 길이를 자른다.
 */
class RoastChecksLogTest {
    private val brief = briefOf(GIFT, listOf(phrase("ppalri", "빨리", "41번")), listOf("빨리 와 몸풀어야 됨", "다들 어디쯤이야 빨리"), RoastSlots(1, 1, 0))

    @Test
    fun `본인 말을 옮긴 괄호 조각은 가리고 작가 문장 조각과 검증 문구는 그대로 남긴다`() {
        val checks = RoastChecks(
            listOf(
                RoastCheck("evidence[0]", listOf("line: 말풍선 베낌(와 몸풀어야)", "line: 목록 밖 인용(출석체크)")),
                RoastCheck(RoastChecks.VERDICT_LINE_FIELD, emptyList()),
            ),
        )

        val logged = checks.loggedReasons(brief)

        assertEquals(listOf("evidence[0] line: 말풍선 베낌(○○)", "evidence[0] line: 목록 밖 인용(출석체크)"), logged)
        assertFalse(logged.any { reason -> "몸풀어야" in reason })
    }

    @Test
    fun `긴 사유는 백육십 자에서 자르고 통과한 필드는 남기지 않는다`() {
        val long = "가".repeat(RoastChecks.MAX_LOGGED_REASON * 2)
        val checks = RoastChecks(listOf(RoastCheck("conclusion.title", listOf(long)), RoastCheck("santa_memo", emptyList())))

        val logged = checks.loggedReasons(brief)

        assertEquals(1, logged.size)
        assertTrue(logged.single().length <= RoastChecks.MAX_LOGGED_REASON + 1, logged.single().length.toString())
    }

    companion object {
        private const val GIFT = 8000
    }
}
