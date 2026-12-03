package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.GiftGrade
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 리캡 7차(작가 프롬프트 11판): 두 박자 근거 한 줄과 버릇을 찌르는 판정 한 줄. v9 실측 덱의 한 줄은 칩을 풀어 말하기만 했고
 * ('약속날 물음표를 연발했네.'), 판정 한 줄은 구간만 되읽었다('올해 너는 겨우 통과야~'). 이제 둘 다 떨어진다.
 */
class RecapTwoBeatTest {
    private val rules = TestRoasts.catalog.rules
    private val question = metric("question_ratio", 0.34, 97.0)
    private val ganeung = phrase("ganeung", "가능", "9번")
    private val geu = phrase("giyeok_q", "ㄱ?", "10번")
    private val brief = briefOf(SCRAPED, listOf(question, ganeung, geu), LINES, RoastSlots(2, 1, 0))

    @Test
    fun `회귀 - v9 실측의 한 박자 묘사 한 줄은 두 박자가 아니라 떨어진다`() {
        listOf(
            "약속날 물음표를 연발했네." to question.key,
            "가능 여부를 쿨하게 밝혔다." to ganeung.key,
            "날짜를 물어보며 ㄱ?를 붙였다." to geu.key,
        ).forEach { (line, key) ->
            assertTrue(lineProblems(line, key).contains("line: $ONE_BEAT"), line)
        }
    }

    @Test
    fun `관찰 한 박자와 펀치 한 박자로 쓴 한 줄은 통과한다`() {
        assertEquals(emptyList(), lineProblems("약속마다 물음표를 쏟는다. 산타 답장도 밀렸다.", question.key))
        assertEquals(emptyList(), lineProblems("ㄱ? 던지고 판을 깐다, 거절은 받아 본 적 없다.", geu.key))
    }

    @Test
    fun `쉼표로 이은 두 박자는 13판부터 떨어지고 한 박자 묘사는 여전히 떨어진다`() {
        assertTrue(lineProblems("물음표 폭격, 방이 얼었다.", question.key).any { reason -> reason.contains("쉼표로 이었다") })
        assertEquals(2, TextProblems.beatsOf("물음표 폭격, 방이 얼었다.", rules).size)
        listOf("약속날 물음표를 연발했네." to question.key, "가능 여부를 쿨하게 밝혔다." to ganeung.key, "날짜를 물어보며 ㄱ?를 붙였다." to geu.key)
            .forEach { (line, key) -> assertTrue(lineProblems(line, key).contains("line: $ONE_BEAT"), line) }
    }

    @Test
    fun `마침표로 맺은 첫 박자가 명사로 끝나거나 펀치 박자가 칩 낱말만 되읽으면 떨어진다`() {
        assertTrue(lineProblems("약속날마다 물음표 폭격. 산타 답장도 밀렸다.", question.key).any { reason -> reason.contains("첫 박자 끝이 밋밋하다") })
        assertTrue(lineProblems("약속마다 물음표를 쏟는다. 질문 물음표 살포다.", question.key).any { reason -> reason.contains("두 번째 박자가 칩·말풍선을 되읽는다") })
    }

    @Test
    fun `박자는 따옴표 인용 안의 물음표로 가르지 않고 유행어만 든 박자도 박자로 센다`() {
        assertEquals(1, TextProblems.beatsOf("'ㄱ?' 붙여서 날짜를 물었다.", rules).size)
        assertEquals(2, TextProblems.beatsOf("약속마다 물음표를 쏟는다. 엄…", rules).size)
        assertEquals(listOf("관찰이다.", "펀치다."), TextProblems.beatsOf("관찰이다. 펀치다.", rules))
    }

    @Test
    fun `근거 한 줄은 쉰 자까지 쓰고 쉰한 자부터 떨어진다`() {
        val long = "약속 잡을 때마다 물음표를 쏟아붓는 중임. 산타 답장 큐가 꽉 차서 오늘은 일찍 마감했음 진짜로."
        assertTrue(long.length > RoastTextKind.EVIDENCE_LINE.maxLength)
        assertTrue(lineProblems(long, question.key).any { reason -> reason.startsWith("line: 글자 수") })
        assertEquals(50, RoastTextKind.EVIDENCE_LINE.maxLength)
    }

    @Test
    fun `회귀 - 구간만 되읽고 밈 끝말을 붙인 판정 한 줄은 버릇이 없어 떨어진다`() {
        val reasons = TextProblems.of("올해 너는 겨우 통과야~", RoastTextKind.VERDICT_LINE, brief, rules).toList()

        assertTrue(reasons.contains(HABITLESS), reasons.toString())
    }

    @Test
    fun `버릇 낱말이나 입버릇을 넣은 판정 한 줄은 버릇 검사를 통과하고 스물네 자까지 쓴다`() {
        assertFalse(TextProblems.of("물음표 살포 들고 겨우 통과야~", RoastTextKind.VERDICT_LINE, brief, rules).toList().contains(HABITLESS))
        assertFalse(TextProblems.of("ㄱ? 장전하고 겨우 통과야~", RoastTextKind.VERDICT_LINE, brief, rules).toList().contains(HABITLESS))
        assertTrue(TextProblems.mentionsHabit("질문 공세로 버텼다", brief.facts.habitTexts(), emptySet()))
        assertFalse(TextProblems.mentionsHabit("올해 너는 겨우 통과", brief.facts.habitTexts(), emptySet()))
        assertTrue(TextProblems.mentionsHabit("아무 말", emptyList(), emptySet()))
        assertEquals(VERDICT_MAX, RoastTextKind.VERDICT_LINE.maxLength)
    }

    @Test
    fun `대체 판정 한 줄은 정해 준 틀의 빈칸을 대표 버릇으로 채워 구간만 되읽지 않는다`() {
        val sheet = RoastSheet.EMPTY.toContent(brief, TestRoasts.catalog.fallback, rules)

        assertFalse(sheet.verdictLine.text == "올해 너는 겨우 통과야~")
        assertTrue(TextProblems.mentionsHabit(sheet.verdictLine.text, brief.facts.habitTexts(), brief.phraseTokens()), sheet.verdictLine.text)
        assertEquals(GiftGrade.SCRAPED_THROUGH, brief.verdict.grade())
    }

    private fun lineProblems(line: String, key: String): List<String> =
        EvidenceDraft("reason", null, key, "질문세례상", line).problems(brief, rules).filter { reason -> reason.startsWith("line:") }

    companion object {
        /** 판정 한 줄 글자 수 상한(작가 프롬프트 20판에서 24자에서 늘렸다). */
        private const val VERDICT_MAX = 28

        /** 65~74점 구간(굴뚝에 걸쳐서 통과). v9 실측 덱의 구간이다. */
        private const val SCRAPED = 6612
        private const val ONE_BEAT = "한 박자 묘사다(관찰 한 마디 뒤에 펀치나 결과를 한 마디 더 붙인 두 박자로 쓴다)"
        private const val HABITLESS = "판정 한 줄이 구간·판정만 되읽는다(이 사람 버릇이나 입버릇을 한 낱말 넣어 찌른다)"

        /** 합성 본인 말풍선. 실제 대화는 쓰지 않는다. */
        private val LINES = listOf("이번 주 금요일 ㄱ?", "담주는 가능", "그럼 언제 돼?")
    }
}
