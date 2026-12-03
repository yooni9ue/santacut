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
                RoastCheck("evidence[0]", listOf("line: 말풍선 베낌(와 몸풀어야)", "line: 칩이 말하지 않는 시간대(출석체크)")),
                RoastCheck(RoastChecks.VERDICT_LINE_FIELD, emptyList()),
            ),
        )

        val logged = checks.loggedReasons(brief)

        assertEquals(listOf("evidence[0] line: 말풍선 베낌(○○)", "evidence[0] line: 칩이 말하지 않는 시간대(출석체크)"), logged)
        assertFalse(logged.any { reason -> "몸풀어야" in reason })
    }

    @Test
    fun `이름 의심·가린 낱말·목록 밖 인용 같은 사유의 조각은 본인 말과 견주지 않고 늘 가린다`() {
        val checks = RoastChecks(
            listOf(
                RoastCheck(
                    "evidence[0]",
                    listOf("line: 이름 의심(지훈이가)", "line: 가린 낱말(민수)", "line: 목록 밖 인용(출석체크)", "label: 라벨이 말풍선을 그대로 옮겼다(몸풀어)", "line: 숫자 표현(세 번)"),
                ),
            ),
        )

        assertEquals(
            listOf(
                "evidence[0] line: 이름 의심(○○)", "evidence[0] line: 가린 낱말(○○)", "evidence[0] line: 목록 밖 인용(○○)",
                "evidence[0] label: 라벨이 말풍선을 그대로 옮겼다(○○)", "evidence[0] line: 숫자 표현(세 번)",
            ),
            checks.loggedReasons(brief),
        )
    }

    @Test
    fun `회귀 - 말풍선을 거의 옮긴 사유와 괄호 안에 고침 힌트가 붙은 사유도 본인 말 조각을 가린다`() {
        val checks = RoastChecks(
            listOf(
                RoastCheck(
                    RoastChecks.VERDICT_LINE_FIELD,
                    listOf("말풍선을 거의 그대로 옮겼다(와몸풀어야됨, 산타 말로 새로 쓴다)", "본인 말투다(빨리 와 몸풀어야 됨, 산타가 이 사람에게 하는 말로 쓴다)"),
                ),
            ),
        )

        val logged = checks.loggedReasons(brief)

        assertEquals(
            listOf("verdict_line 말풍선을 거의 그대로 옮겼다(○○)", "verdict_line 본인 말투다(○○, 산타가 이 사람에게 하는 말로 쓴다)"),
            logged,
        )
        assertFalse(logged.any { reason -> "몸풀어" in reason })
    }

    @Test
    fun `회귀 - 늘 가리는 사유와 본인 말 따옴표 조각은 값 안에 쉼표가 있어도 통째로 가린다`() {
        val chat = briefOf(GIFT, listOf(phrase("ppalri", "빨리", "41번")), listOf("아니, 그게 아니라 빨리 와", "빨리, 진짜 빨리 와"), RoastSlots(1, 1, 0))
        val checks = RoastChecks(
            listOf(RoastCheck("evidence[0]", listOf("line: 말풍선 베낌(아니, 그게 아니라)", "line: 앞 카드 문장과 겹친다 '빨리, 진짜 빨리'"))),
        )

        val logged = checks.loggedReasons(chat)

        assertEquals(listOf("evidence[0] line: 말풍선 베낌(○○)", "evidence[0] line: 앞 카드 문장과 겹친다 '○○'"), logged)
        assertFalse(logged.any { reason -> "그게" in reason || "진짜" in reason })
    }

    @Test
    fun `띄어쓰기가 다르거나 큰따옴표로 감싼 본인 말 조각도 가린다`() {
        val checks = RoastChecks(listOf(RoastCheck("conclusion.final_line", listOf("final_line: 칩이 말하지 않는 시간대(와몸풀어야)", "final_line: 겹친 말 \"어디쯤이야  빨리\""))))

        val logged = checks.loggedReasons(brief)

        assertEquals(listOf("conclusion.final_line final_line: 칩이 말하지 않는 시간대(○○)", "conclusion.final_line final_line: 겹친 말 \"○○\""), logged)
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
