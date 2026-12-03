package com.santacut.domain.prompt.model

import com.santacut.TestRoasts
import com.santacut.domain.roast.model.RoastTextKind
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.GZIPInputStream
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 작가 프롬프트 23판과 편집 프롬프트(roast-editor) 7판 시드(리캡 18차). 23판은 자기모순 짝(contradictions)을 가장 센 재료로 알리고, 근거 한 줄을 말풍선 + 창의 뒤집힘으로 읽는
 * 장면 읽기, 빈 틀 금지, 먼저 꺼낸 사람으로 정하는 주어, 적은 버릇 부풀리기 금지, 결론 필드마다 다른 사실을 알린다. 편집 7판은 동사마다 주어 확인, 장면 읽기, 잦음 부풀리기,
 * 결론 필드 되풀이 점검을 더한다. 예문은 실측 합성 대화·골드 덱에 없는 주제로 새로 지었고(한글 다섯 자 겹침 없음) 모두 베끼기 검사 목록에 있다. 1~22판과 편집 1~6판은 고치지 않는다.
 */
class RoastPromptV23SeedTest {
    private val sql: String by lazy { Files.readString(Path.of("src/main/resources/prompts.sql")) }
    private val twentyThird: String by lazy { contentOf(TWENTY_THIRD_HEAD) }
    private val editor: String by lazy { contentOf(EDITOR_HEAD) }

    private fun contentOf(head: String): String {
        val start = sql.indexOf(head).also { index -> check(index >= 0) { "시드 없음: $head" } } + head.length
        return sql.substring(start, sql.indexOf("');", start)).replace("''", "'")
    }

    @Test
    fun `23판은 자기모순 짝과 장면 읽기와 빈 틀 금지를 알리고 글자 수 범위가 서버 검증과 같다`() {
        RoastTextKind.entries.filterNot { kind -> kind == RoastTextKind.EVIDENCE_LINE }
            .map { kind -> "${kind.minLength}자 이상 ${kind.maxLength}자 이하" }
            .forEach { range -> assertTrue(twentyThird.contains(range), range) }
        listOf(
            "contradictions", "self_contradiction", "must_use", "avoid_frames", "지금 [본인]", "장면 읽기", "장부에 별표", "빨간 줄", "밑줄",
            "처음 꺼낸 사람이 주어", "얼굴 좀 보자", "언제나", "달고 살아", "입에 붙은", "10번", "입이 무거움", "서로 다른 사실", "비워 두지 않는다", "갈고리",
            "부풀린 잦음", "채움말 펀치", "30자에서 50자", "{rank}를 꼭 한 번", "음슴체 밖 끝말",
        ).forEach { rule -> assertTrue(twentyThird.contains(rule), rule) }
        val rules = TestRoasts.catalog.rules
        listOf("장부에", "밑줄", "빨간 줄").forEach { frame -> assertTrue(frame in rules.emptyFrames, "알리는 빈 틀은 서버 빈 틀 목록에 있다: $frame") }
        listOf("언제나", "달고 살").forEach { word -> assertTrue(rules.frequencyWordIn("$word 외침") != null, word) }
        assertTrue(sql.indexOf(TWENTY_THIRD_HEAD) > sql.indexOf(TWENTY_SECOND_HEAD))
        assertFalse(sql.substringAfter(TWENTY_SECOND_HEAD).substringBefore("');").contains("contradictions"), "22판은 고치지 않는다")
    }

    @Test
    fun `23판은 라우럴과 어차피 울려고 틀을 아무도 답하지 않은 장면에만 쓰게 하고 라우럴 기세는 벌점이다`() {
        val frameSection = twentyThird.substringAfter("# 요즘 밈 틀").substringBefore("# 말투")
        assertTrue(frameSection.contains("다른 사람 답이 있으면 쓰지 않는다"))
        assertTrue(frameSection.contains("'라우럴 기세'처럼 바꾸지 않는다"))
        assertTrue(twentyThird.contains("정말 아무도 답하지 않았을 때만"))
        assertTrue(TestRoasts.catalog.rules.staleFrameIn("화이팅을 외치는 라우럴 기세로 버팀.") != null)
    }

    @Test
    fun `23판과 편집 7판 예문은 지금 예문 목록에 있어 베끼면 떨어진다`() {
        val current = TestRoasts.catalog.rules.currentExamples
        val examples = examplesOf(twentyThird) + examplesOf(editor)
        assertTrue(examples.size >= MIN_EXAMPLES, examples.toString())
        examples.forEach { example -> assertTrue(example in current, "예문은 지금 예문 목록에 있어야 한다: $example") }
        assertTrue("야식은 끊는다며 분식 예외부터 만든 해." in current)
    }

    @Test
    fun `23판과 편집 7판 예문은 실측 합성 대화와 골드 덱의 말과 한글 다섯 자도 겹치지 않는다`() {
        val forbidden = GZIPInputStream(Files.newInputStream(Path.of(FORBIDDEN_GRAMS))).bufferedReader().readLines().toSet()
        val rules = TestRoasts.catalog.rules
        val pieces = rules.slang.allowed.toList().flatMap { word -> word.word.split("~") }.map(String::trim).filter { piece -> piece.length >= 2 }
        val overlaps = (examplesOf(twentyThird) + examplesOf(editor) + listOf("야식은 끊는다며 분식 예외부터 만든 해.")).associateWith { text ->
            val bare = NOT_HANGUL.replace(pieces.fold(text) { rest, piece -> rest.replace(piece, " ") }, "")
            bare.windowed(GRAM).filter(forbidden::contains)
        }.filterValues(List<String>::isNotEmpty)
        assertTrue(overlaps.isEmpty(), "평가 대화·골드 덱과 겹친다: $overlaps")
    }

    @Test
    fun `편집 7판은 동사마다 주어와 장면 읽기와 잦음 부풀리기와 결론 되풀이를 점검한다`() {
        listOf(
            "점검표", "flip", "check", "\"keep\"", "\"fix\"", "\"drop\"", "repair", "fill", "glosses", "지금 줄", "주어 뒤집기", "동사마다", "처음 꺼낸 사람이 주어",
            "얼굴 좀 보자", "7-8", "7-9", "7-10", "장부에 별표", "언제나", "10번", "contradictions", "서로 다른 사실", "갈고리", "부풀린 잦음", "{rank}", "6~28자",
        ).forEach { rule -> assertTrue(editor.contains(rule), rule) }
        assertFalse(sql.substringAfter(EDITOR6_HEAD).substringBefore("');").contains("7-8"), "편집 6판은 고치지 않는다")
    }

    @Test
    fun `회귀 - 23판과 편집 7판 본문의 작은따옴표는 모두 겹쳐 써야 시드 SQL이 깨지지 않는다`() {
        listOf(TWENTY_THIRD_HEAD, EDITOR_HEAD).forEach { head ->
            val raw = sql.substringAfter(head).substringBefore("');")
            assertFalse(Regex("(?<!')'(?!')").containsMatchIn(raw.replace("''", "")), head)
        }
    }

    /** 본문의 예문: '예'로 시작하는 줄의 콜론 뒤 문장, 밈 틀 예('예: '…''), 편집 예의 고른 후보와 rewrite. 작은따옴표 한 겹은 벗긴다. */
    private fun examplesOf(text: String): List<String> =
        (LINE_EXAMPLE.findAll(text).map { match -> match.groupValues[1].trim() } + QUOTED_EXAMPLE.findAll(text).map { match -> match.groupValues[1] })
            .map { example -> example.removeSurrounding("'") }
            .filter { example -> HANGUL.containsMatchIn(example) }
            .distinct().toList()

    companion object {
        private const val MIN_EXAMPLES = 10
        private const val GRAM = 5

        private val NOT_HANGUL = Regex("[^가-힣]")
        private val HANGUL = Regex("[가-힣]")
        private val LINE_EXAMPLE = Regex("^- 예[^:]*: ([^'].+)$", RegexOption.MULTILINE)
        private val QUOTED_EXAMPLE = Regex("(?:예|\\(나쁨\\)|\\(좋음\\)): '((?:[^'\\n]|'[^'\\n]*'(?=[^'\\n]*'))+)'")
        private const val FORBIDDEN_GRAMS = "src/test/resources/fixtures/eval-forbidden-5grams.txt.gz"
        private const val TWENTY_THIRD_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0023','roast',23,'"
        private const val TWENTY_SECOND_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0022','roast',22,'"
        private const val EDITOR_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8c0007','roast-editor',7,'"
        private const val EDITOR6_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8c0006','roast-editor',6,'"
    }
}
