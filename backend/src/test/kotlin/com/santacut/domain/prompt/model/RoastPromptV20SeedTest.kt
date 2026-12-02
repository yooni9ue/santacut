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
 * 작가 프롬프트 20판과 편집 프롬프트(roast-editor) 4판 시드(리캡 15차). 20판은 반전 글(flips)을 근거 카드 둘째 문장의 첫 재료로 삼고,
 * 순서 단정·채움말·1인칭 시점·새로 은퇴한 밈 틀을 막고, 판정 한 줄을 28자까지 받는다. 편집 4판은 반전 글을 점검하고 cut 카드를 축하 놀림으로 다듬는다.
 * 예문은 실측 합성 대화·골드 덱에 없는 주제로 새로 지었고(한글 다섯 자 겹침 없음) 모두 베끼기 검사 목록에 있다. 1~19판과 편집 1~3판은 고치지 않는다.
 */
class RoastPromptV20SeedTest {
    private val sql: String by lazy { Files.readString(Path.of("src/main/resources/prompts.sql")) }
    private val twentieth: String by lazy { contentOf(TWENTIETH_HEAD) }
    private val editor: String by lazy { contentOf(EDITOR_HEAD) }

    private fun contentOf(head: String): String {
        val start = sql.indexOf(head).also { index -> check(index >= 0) { "시드 없음: $head" } } + head.length
        return sql.substring(start, sql.indexOf("');", start)).replace("''", "'")
    }

    @Test
    fun `20판은 반전 글과 새 금지 규칙을 알리고 글자 수 범위가 서버 검증과 같다`() {
        RoastTextKind.entries.filterNot { kind -> kind == RoastTextKind.EVIDENCE_LINE }
            .map { kind -> "${kind.minLength}자 이상 ${kind.maxLength}자 이하" }
            .forEach { range -> assertTrue(twentieth.contains(range), range) }
        listOf(
            "flips", "hooks", "stat_cards", "on_stat_card", "min_quoted_cards", "persona_line_options", "올해 한 줄 평", "{rank}를 꼭 한 번", "\"repair\"",
            "30자에서 50자", "6자 넘게", "[다른 사람]", "둘 중 누가 더", "내년 유망주", "순서 단정", "채움말", "본인 시점", "축하 놀림",
        ).forEach { rule -> assertTrue(twentieth.contains(rule), rule) }
        val rules = TestRoasts.catalog.rules
        (rules.punitiveWords.filterNot { word -> word == "나쁜아이" } + (rules.retiredFrames - RETIRED_IN_TWENTY_SECOND) + rules.orderClaims.filter { claim -> claim.length > SHORT_CLAIM } + rules.fillerPunches.filter(SHOWN_FILLERS::contains))
            .forEach { word -> assertTrue(twentieth.contains(word), "금지 목록을 알린다: $word") }
        assertTrue(rules.fillerPunches.containsAll(SHOWN_FILLERS), "알리는 채움말은 서버 목록에 있다")
        assertTrue(sql.indexOf(TWENTIETH_HEAD) > sql.indexOf(NINETEENTH_HEAD))
        assertTrue(sql.substringAfter(NINETEENTH_HEAD).substringBefore("');").contains(NINETEENTH_VERDICT_RANGE), "19판은 고치지 않는다")
    }

    @Test
    fun `20판은 은퇴한 내향 틀을 틀 메뉴 예문으로 가르치지 않고 와졌어는 정해진 꼴로만 쓰게 한다`() {
        val frameSection = twentieth.substringAfter("# 요즘 밈 틀").substringBefore("# 말투")
        assertFalse(frameSection.contains("너무 내향적인 나"))
        assertTrue(frameSection.contains("와졌어 모드"), "깨진 변형을 짚는다")
    }

    @Test
    fun `20판과 편집 4판 예문은 지금 예문 목록에 있어 베끼면 떨어진다`() {
        val current = TestRoasts.catalog.rules.currentExamples
        val examples = examplesOf(twentieth) + examplesOf(editor)
        assertTrue(examples.size >= MIN_EXAMPLES, examples.toString())
        examples.forEach { example -> assertTrue(example in current, "예문은 지금 예문 목록에 있어야 한다: $example") }
    }

    @Test
    fun `20판과 편집 4판 예문은 실측 합성 대화와 골드 덱의 말과 한글 다섯 자도 겹치지 않는다`() {
        val forbidden = GZIPInputStream(Files.newInputStream(Path.of(FORBIDDEN_GRAMS))).bufferedReader().readLines().toSet()
        val rules = TestRoasts.catalog.rules
        val pieces = rules.slang.allowed.toList().flatMap { word -> word.word.split("~") }.map(String::trim).filter { piece -> piece.length >= 2 }
        val overlaps = (examplesOf(twentieth) + examplesOf(editor)).associateWith { text ->
            val bare = NOT_HANGUL.replace(pieces.fold(text) { rest, piece -> rest.replace(piece, " ") }, "")
            bare.windowed(GRAM).filter(forbidden::contains)
        }.filterValues(List<String>::isNotEmpty)
        assertTrue(overlaps.isEmpty(), "평가 대화·골드 덱과 겹친다: $overlaps")
    }

    @Test
    fun `편집 4판은 반전 글과 축하 놀림과 1인칭 시점을 점검한다`() {
        listOf("점검표", "flip", "반전을 놓쳤다", "축하 놀림", "본인 시점", "채움말", "놀리되 벌주지 않는가", "은퇴한 틀", "6~28자", "rewrite", "picks", "{rank}", "6자 넘게")
            .forEach { rule -> assertTrue(editor.contains(rule), rule) }
        assertTrue(sql.substringAfter(EDITOR3_HEAD).substringBefore("');").contains("verdict_line 6~24자"), "편집 3판은 고치지 않는다")
    }

    @Test
    fun `회귀 - 20판과 편집 4판 본문의 작은따옴표는 모두 겹쳐 써야 시드 SQL이 깨지지 않는다`() {
        listOf(TWENTIETH_HEAD, EDITOR_HEAD).forEach { head ->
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
        /** 22판에서 은퇴시킨 틀 표지(라우럴을 문장 끝에 붙인 꼴). 이 판은 그 전에 나와 싣지 않았다. */
        private val RETIRED_IN_TWENTY_SECOND = setOf("라우럴.", "산타가 라우럴")

        private const val MIN_EXAMPLES = 10
        private const val GRAM = 5

        /** 두 글자 순서 단정 조각('도 전에'의 줄기 같은 것)은 프롬프트에 꼴째로 쓰지 않아도 된다. 네 자 넘는 표지만 본다. */
        private const val SHORT_CLAIM = 4

        /** 프롬프트에 그대로 적어 알리는 채움말 표지. 서버 목록의 나머지는 같은 꼴의 활용이다. */
        private val SHOWN_FILLERS = setOf("하루가 됨", "하루였음", "정이 넘쳐", "훈훈함 전달", "훈훈한 마무리")
        private const val NINETEENTH_VERDICT_RANGE = "6자 이상 24자 이하"
        private val NOT_HANGUL = Regex("[^가-힣]")
        private val HANGUL = Regex("[가-힣]")
        private val LINE_EXAMPLE = Regex("^- 예[^:]*: ([^'].+)$", RegexOption.MULTILINE)
        private val QUOTED_EXAMPLE = Regex("(?:예|\\(나쁨\\)|\\(좋음\\)): '((?:[^'\\n]|'[^'\\n]*'(?=[^'\\n]*'))+)'")
        private const val FORBIDDEN_GRAMS = "src/test/resources/fixtures/eval-forbidden-5grams.txt.gz"
        private const val TWENTIETH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0020','roast',20,'"
        private const val NINETEENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0019','roast',19,'"
        private const val EDITOR_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8c0004','roast-editor',4,'"
        private const val EDITOR3_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8c0003','roast-editor',3,'"
    }
}
