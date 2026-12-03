package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRoasts
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 리캡 8차(작가 프롬프트 12판): 반말 밈 말투를 받는 검증. 두 박자 한 줄의 끝은 ~함·~임·~각·~중으로 맺어도 되고, 한 박자 요약은 여전히 떨어진다.
 * 칩 되읽기·숫자·구간 잠금·지어낸 말은 그대로 막는다.
 */
class RecapMemeToneTest {
    private val rules = TestRoasts.catalog.rules
    private val laugh = metric("laugh_density", 1.2, 82.0)
    private val legend = phrase("rejeondeu", "레전드", "34번")
    private val question = metric("question_ratio", 0.34, 97.0)
    private val brief = briefOf(
        SCRAPED, listOf(laugh, legend, question), listOf("이거 레전드 아니냐 진짜", "이번 달만 세 번째 아님? ㅋㅋ", "11일 토 다들 가능?"), RoastSlots(2, 1, 0),
        seed = 1, quotes = listOf("레전드"), suggested = 1,
    )

    @Test
    fun `두 박자 한 줄은 반말 밈 끝으로 맺어도 통과한다`() {
        listOf(
            "말끝에 ㅋ를 꼬박꼬박 첨가함. 단톡 공기가 덩달아 말랑해짐." to laugh.key,
            "날짜 잡을 때 물음표부터 돌림. 이 정도면 총무 각 제대로 나옴." to question.key,
            "경기 끝나자 '레전드' 도장 찍음. 하이라이트 담당 자리 꿰찬 중." to legend.key,
            "물음표로 동의를 꼭 확인한다. 끝까지 챙기는 책임감이다." to question.key,
        ).forEach { (line, key) -> assertEquals(emptyList(), lineProblems(line, key), line) }
    }

    @Test
    fun `한 박자 요약이나 명사로 맺은 첫 박자는 여전히 떨어진다`() {
        assertTrue(lineProblems("약속마다 물음표 돌림.", question.key).any { reason -> reason.contains("한 박자 묘사") })
        assertTrue(lineProblems("약속날마다 물음표 폭격. 산타 답장도 밀렸다.", question.key).any { reason -> reason.contains("첫 박자 끝이 밋밋하다") })
        assertTrue(TextProblems.isFlatEnding("물음표 돌림.", rules))
        assertFalse(TextProblems.isFlatEnding("물음표 돌림.", rules, meme = true))
    }

    @Test
    fun `밈 끝은 동사에서 온 끝 음절과 따로 띄어 쓴 각·중만이고 명사 끝은 밋밋하다`() {
        assertTrue(lineProblems("약속마다 물음표 던짐. 그런 사람.", question.key).any { reason -> reason.contains("끝이 밋밋하다") })
        listOf("약속마다 물음표 던짐. 다들 모임.", "약속마다 물음표 던짐. 총무 생각.", "약속마다 물음표 던짐. 단톡 밤중.", "약속마다 물음표 던짐. 총무 착각.")
            .forEach { line -> assertTrue(TextProblems.isFlatEnding(line, rules, meme = true), line) }
        listOf("약속마다 물음표 던짐. 총무 각.", "약속마다 물음표 던짐. 조율 중.", "약속마다 물음표 던짐. 답장 강제됨.", "약속마다 물음표 던짐. 답 나옴.")
            .forEach { line -> assertFalse(TextProblems.isFlatEnding(line, rules, meme = true), line) }
    }

    @Test
    fun `칩 이름의 자모 버릇을 쓴 한 줄은 칩과 겹친 것으로 본다`() {
        assertEquals(emptyList(), TextProblems.grounding("말끝마다 ㅋ 첨가함. 공기 말랑해짐.", null, listOf("ㅋ 밀도")).toList())
        assertTrue(TextProblems.grounding("말끝마다 첨가함. 공기 말랑해짐.", null, listOf("ㅋ 밀도")).toList().isNotEmpty())
    }

    @Test
    fun `본인 입버릇인 금지 말투 낱말은 따옴표 없이 버릇을 가리켜도 작가 말투로 보지 않는다`() {
        val own = TextProblems.of("레전드 남발이 문제냐고? 아뇨아뇨아뇨.", RoastTextKind.VERDICT_LINE, brief, rules).toList()
        val other = TextProblems.of("레전드 남발이 문제냐고? 아뇨아뇨아뇨.", RoastTextKind.VERDICT_LINE, briefOf(SCRAPED, listOf(laugh), seed = 1), rules).toList()

        assertFalse(own.any { reason -> reason.startsWith("금지 말투") }, own.toString())
        assertTrue(other.any { reason -> reason.startsWith("금지 말투") }, other.toString())
        val quotedOnly = briefOf(SCRAPED, listOf(laugh), seed = 1, quotes = listOf("레전드"))
        assertTrue(TextProblems.of("레전드 남발이 문제냐고? 아뇨아뇨아뇨.", RoastTextKind.VERDICT_LINE, quotedOnly, rules).toList().any { reason -> reason.startsWith("금지 말투") })
        val laughChip = briefOf(SCRAPED, listOf(laugh, phrase("kk_laugh", "ㅋㅋ", "9번")), seed = 1)
        assertTrue(TextProblems.of("ㅋㅋ 남발이 문제냐고? 아뇨아뇨아뇨.", RoastTextKind.VERDICT_LINE, laughChip, rules).toList().any { reason -> reason.startsWith("금지 말투") })
    }

    @Test
    fun `칭호 글자 수는 입버릇을 감싼 따옴표를 세지 않는다`() {
        assertEquals(null, RoastTextKind.TITLE.lengthProblemOf("'레전드' 감별사"))
        assertTrue(RoastTextKind.TITLE.lengthProblemOf("레전드 장면 감별사") != null)
    }

    @Test
    fun `회귀 - 판정 틀보다 박자를 덧붙인 판정 한 줄은 떨어진다`() {
        val template = assertTemplate()
        assertEquals("아뇨아뇨아뇨, (버릇)은 문제 아님.", template)

        val overflow = TextProblems.of("레전드가 문제냐고? 아뇨아뇨아뇨. 축하해 덕분이다.", RoastTextKind.VERDICT_LINE, brief, rules).toList()
        val fitting = TextProblems.of("레전드가 문제냐고? 아뇨아뇨아뇨.", RoastTextKind.VERDICT_LINE, brief, rules).toList()

        assertTrue(overflow.any { reason -> reason.startsWith("판정 한 줄이 판정 틀보다 박자가 많다") }, overflow.toString())
        assertEquals(emptyList(), fitting)
        val gift = briefOf(GIFT, listOf(laugh, legend, question), seed = 0)
        assertEquals("티~원, (버릇) 싣고 출발함.", checkNotNull(gift.verdictPunch).template)
        val period = TextProblems.of("레전드 싣고 출발. 티~원.", RoastTextKind.VERDICT_LINE, gift, rules).toList()
        assertFalse(period.any { reason -> reason.startsWith("판정 한 줄이 판정 틀보다") }, period.toString())
    }

    @Test
    fun `완화한 뒤에도 칩 되읽기와 숫자와 다른 구간 밈과 지어낸 유행어는 떨어진다`() {
        assertTrue(lineProblems("물음표 살포율 높음. 질문 물음표 살포 중.", question.key).any { reason -> reason.contains("칩 이름을 그대로") || reason.contains("되읽는다") })
        assertTrue(lineProblems("물음표를 세 번 돌림. 총무 각.", question.key).any { reason -> reason.contains("숫자 표현") })
        assertTrue(TextProblems.of("레전드 들고 출발, 딸깍.", RoastTextKind.VERDICT_LINE, brief, rules).toList().any { reason -> reason.contains("다른 구간의 표현") })
        assertTrue(lineProblems("물음표 돌리는 럭키비키. 총무 각.", question.key).any { reason -> reason.contains("지어낸 유행어") })
    }

    private fun assertTemplate(): String = checkNotNull(brief.verdictPunch).template

    private fun lineProblems(line: String, key: String): List<String> =
        EvidenceDraft("reason", null, key, "질문세례상", line).problems(brief, rules).filter { reason -> reason.startsWith("line:") }

    companion object {
        /** 65~74점 구간(굴뚝에 걸쳐서 통과). */
        private const val SCRAPED = 6612

        /** 75~89점 구간(썰매 탑승 완료). 시드 0이면 판정 틀이 '(버릇) 싣고 출발, 티~원.'이다. */
        private const val GIFT = 8222
    }
}
