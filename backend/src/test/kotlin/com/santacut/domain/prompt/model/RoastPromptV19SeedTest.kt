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
 * 작가 프롬프트 19판과 편집 프롬프트(roast-editor) 3판 시드(리캡 2판 S4). 19판은 리캡 틀(숫자 → 기록 → 산타 픽 → 캐릭터 → 판정 → 결론), 기록 카드 사실(stat_cards)과
 * 숫자 되풀이 금지, 캐릭터 한 줄(persona_line_options), 올해 한 줄 평, 벌주는 말·은퇴한 밈 틀 금지, 말풍선 카드 최소 수를 알린다. 편집 3판은 벌주지 않는 놀림과 캐릭터 한 줄 점검을 더한다.
 * 예문은 실측 합성 대화·골드 덱에 없는 주제로 새로 지었고(한글 다섯 자 겹침 없음) 모두 베끼기 검사 목록에 있다. 1~18판과 편집 1·2판은 고치지 않는다.
 */
class RoastPromptV19SeedTest {
    private val sql: String by lazy { Files.readString(Path.of("src/main/resources/prompts.sql")) }
    private val nineteenth: String by lazy { contentOf(NINETEENTH_HEAD) }
    private val editor: String by lazy { contentOf(EDITOR_HEAD) }

    private fun contentOf(head: String): String {
        val start = sql.indexOf(head).also { index -> check(index >= 0) { "시드 없음: $head" } } + head.length
        return sql.substring(start, sql.indexOf("');", start)).replace("''", "'")
    }

    @Test
    fun `19판은 기록 카드와 캐릭터 한 줄과 새 금지 규칙을 알리고 글자 수 범위가 서버 검증과 같다`() {
        listOf(RoastTextKind.SANTA_MEMO, RoastTextKind.LABEL, RoastTextKind.TITLE, RoastTextKind.FINAL_LINE, RoastTextKind.PERSONA_LINE)
            .map { kind -> "${kind.minLength}자 이상 ${kind.maxLength}자 이하" }
            .forEach { range -> assertTrue(nineteenth.contains(range), range) }
        assertTrue(nineteenth.contains(NINETEENTH_VERDICT_RANGE), "19판 판정 한 줄 범위는 그때 상한(24자) 그대로다")
        listOf(
            "stat_cards", "on_stat_card", "min_quoted_cards", "persona_line_options", "올해 한 줄 평", "hooks", "reply_flip", "frame_menu", "final_shape",
            "{rank}를 꼭 한 번", "\"repair\"", "30자에서 50자", "6자 넘게", "[다른 사람]", "둘 중 누가 더", "내년 유망주",
        ).forEach { rule -> assertTrue(nineteenth.contains(rule), rule) }
        (TestRoasts.catalog.rules.punitiveWords.filterNot { word -> word == "나쁜아이" } + TestRoasts.catalog.rules.retiredFrames - RETIRED_IN_TWENTIETH - RETIRED_IN_TWENTY_SECOND)
            .forEach { word -> assertTrue(nineteenth.contains(word), "금지 목록을 알린다: $word") }
        assertFalse(nineteenth.contains("놀림 카드다"), "19판은 놀림 카드가 아니라 연말 리캡 틀이다")
        assertTrue(sql.indexOf(NINETEENTH_HEAD) > sql.indexOf(EIGHTEENTH_HEAD))
        assertTrue(sql.substringAfter(EIGHTEENTH_HEAD).substringBefore("');").contains("놀림 카드다"), "18판은 고치지 않는다")
    }

    @Test
    fun `19판과 편집 3판 예문은 지금 예문 목록에 있어 베끼면 떨어진다`() {
        val current = TestRoasts.catalog.rules.currentExamples
        val examples = examplesOf(nineteenth) + examplesOf(editor)
        assertTrue(examples.size >= MIN_EXAMPLES, examples.toString())
        examples.forEach { example -> assertTrue(example in current, "예문은 지금 예문 목록에 있어야 한다: $example") }
    }

    @Test
    fun `19판과 편집 3판 예문은 실측 합성 대화와 골드 덱의 말과 한글 다섯 자도 겹치지 않는다`() {
        val forbidden = GZIPInputStream(Files.newInputStream(Path.of(FORBIDDEN_GRAMS))).bufferedReader().readLines().toSet()
        val rules = TestRoasts.catalog.rules
        val pieces = rules.slang.allowed.toList().flatMap { word -> word.word.split("~") }.map(String::trim).filter { piece -> piece.length >= 2 }
        val overlaps = (examplesOf(nineteenth) + examplesOf(editor)).associateWith { text ->
            val bare = NOT_HANGUL.replace(pieces.fold(text) { rest, piece -> rest.replace(piece, " ") }, "")
            bare.windowed(GRAM).filter(forbidden::contains)
        }.filterValues(List<String>::isNotEmpty)
        assertTrue(overlaps.isEmpty(), "평가 대화·골드 덱과 겹친다: $overlaps")
    }

    @Test
    fun `편집 3판은 벌주지 않는 놀림과 캐릭터 한 줄과 기록 카드 숫자를 점검한다`() {
        listOf("점검표", "놀리되 벌주지 않는가", "캡처해서 올릴 문장", "persona_line", "기록 카드 숫자", "은퇴한 틀", "올해를 축하하는 한 줄 평", "rewrite", "picks", "{rank}", "6자 넘게")
            .forEach { rule -> assertTrue(editor.contains(rule), rule) }
        assertTrue(sql.substringAfter(EDITOR2_HEAD).substringBefore("');").contains("진짜로 놀리는가"), "편집 2판은 고치지 않는다")
    }

    @Test
    fun `회귀 - 19판과 편집 3판 본문의 작은따옴표는 모두 겹쳐 써야 시드 SQL이 깨지지 않는다`() {
        listOf(NINETEENTH_HEAD, EDITOR_HEAD).forEach { head ->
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

        private const val MIN_EXAMPLES = 14

        /** 19판을 쓸 때의 판정 한 줄 범위. 20판에서 상한을 28자로 늘렸다([RoastTextKind.VERDICT_LINE]). */
        private const val NINETEENTH_VERDICT_RANGE = "6자 이상 24자 이하"

        /** 20판에서 더한 은퇴 틀. 19판은 이 목록이 생기기 전이라 알리지 않는다(19판 본문은 고치지 않는다). */
        private val RETIRED_IN_TWENTIETH = setOf("너무 내향적인 나", "와졌어 모드")
        private const val GRAM = 5
        private val NOT_HANGUL = Regex("[^가-힣]")
        private val HANGUL = Regex("[가-힣]")

        /** '- 예(…): 문장' 꼴로 줄 끝까지 쓴 예문. */
        private val LINE_EXAMPLE = Regex("^- 예[^:]*: ([^'].+)$", RegexOption.MULTILINE)

        /** '예: '문장'', '(나쁨): '문장'', '(좋음): '문장'' 꼴로 작은따옴표에 싼 예문. 안쪽 인용('오키')은 한 겹만 품는다. */
        private val QUOTED_EXAMPLE = Regex("(?:예|\\(나쁨\\)|\\(좋음\\)): '((?:[^'\\n]|'[^'\\n]*'(?=[^'\\n]*'))+)'")

        /**
         * 실측 합성 대화(synth2)와 골드 덱 글의 한글 다섯 자 조각(띄어쓰기·기호를 뺀 것). 평가 자료 글을 프롬프트에 옮기지 않게 막는다.
         * 평가 자료가 바뀌면 `backend/scripts/make-eval-5grams.py`로 다시 만든다.
         */
        private const val FORBIDDEN_GRAMS = "src/test/resources/fixtures/eval-forbidden-5grams.txt.gz"
        private const val NINETEENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0019','roast',19,'"
        private const val EIGHTEENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0018','roast',18,'"
        private const val EDITOR_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8c0003','roast-editor',3,'"
        private const val EDITOR2_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8c0002','roast-editor',2,'"
    }
}
