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
 * 작가 프롬프트 18판과 편집 프롬프트(roast-editor) 2판 시드(리캡 13차). 18판은 훅 줄 표시(hooks), 밈 틀 메뉴(frame_menu), 마지막 한 줄 꼴(final_shape)과
 * 순위 자리 필수를 알리고, 편집 2판은 점검표와 고쳐 쓴 예를 싣는다. 예문과 마지막 한 줄 꼴은 실측 합성 대화·골드 덱에 없는 주제로 새로 지었고(한글 다섯 자 겹침 없음),
 * 모두 베끼기 검사 목록에 있다.
 * 1~17판과 편집 1판은 고치지 않는다.
 */
class RoastPromptV18SeedTest {
    private val sql: String by lazy { Files.readString(Path.of("src/main/resources/prompts.sql")) }
    private val eighteenth: String by lazy { contentOf(EIGHTEENTH_HEAD) }
    private val editor: String by lazy { contentOf(EDITOR_HEAD) }

    private fun contentOf(head: String): String {
        val start = sql.indexOf(head).also { index -> check(index >= 0) { "시드 없음: $head" } } + head.length
        return sql.substring(start, sql.indexOf("');", start)).replace("''", "'")
    }

    @Test
    fun `18판은 훅 줄과 밈 틀 메뉴와 마지막 한 줄 꼴을 알리고 글자 수 범위가 서버 검증과 같다`() {
        listOf(RoastTextKind.VERDICT_LINE, RoastTextKind.SANTA_MEMO, RoastTextKind.LABEL, RoastTextKind.TITLE, RoastTextKind.FINAL_LINE)
            .map(::legacyRangeOf)
            .forEach { range -> assertTrue(eighteenth.contains(range), range) }
        listOf(
            "hooks", "reply_flip", "self_flip", "follow_through", "chip_number", "frame_menu", "final_shape", "{rank}를 꼭 한 번", "quiet",
            "[다른 사람]", "상대", "갑자기 분위기", "둘 중 누가 더", "\"repair\"", "30자에서 50자", "54000", "6자 넘게", "확정.",
        ).forEach { rule -> assertTrue(eighteenth.contains(rule), rule) }
        assertFalse(eighteenth.contains("존댓말"), "18판은 짧은 답 칩 말투 금지를 뺐다")
        assertTrue(sql.indexOf(EIGHTEENTH_HEAD) > sql.indexOf(SEVENTEENTH_HEAD))
        assertTrue(sql.substringAfter(SEVENTEENTH_HEAD).substringBefore("');").contains("존댓말"), "17판은 고치지 않는다")
    }

    @Test
    fun `18판과 편집 2판 예문은 지금 예문 목록에 있어 베끼면 떨어진다`() {
        val current = TestRoasts.catalog.rules.currentExamples
        val memeExamples = Regex("예: '(.+)'$", RegexOption.MULTILINE).findAll(eighteenth.substringAfter("# 요즘 밈 틀").substringBefore("# 말투"))
            .map { match -> match.groupValues[1] }.toList()
        val hookExamples = Regex("^- 예[^:]*: (.+)$", RegexOption.MULTILINE).findAll(eighteenth.substringAfter("# 웃음은 대화 안에").substringBefore("# 지어내지"))
            .map { match -> match.groupValues[1] }.toList()
        assertTrue(memeExamples.size >= MIN_MEME_EXAMPLES, memeExamples.toString())
        assertTrue(hookExamples.size >= MIN_HOOK_EXAMPLES, hookExamples.toString())
        (memeExamples + hookExamples).forEach { example -> assertTrue(example in current, "예문은 지금 예문 목록에 있어야 한다: $example") }
        EDITOR_EXAMPLES.forEach { example ->
            assertTrue(example in editor, "편집 2판에 실린 고쳐 쓴 예: $example")
            assertTrue(example in current, "편집 예문도 목록에 있어야 한다: $example")
        }
    }

    @Test
    fun `예문과 마지막 한 줄 꼴은 실측 합성 대화와 골드 덱의 말과 한글 다섯 자도 겹치지 않는다`() {
        val forbidden = GZIPInputStream(Files.newInputStream(Path.of(FORBIDDEN_GRAMS))).bufferedReader().readLines().toSet()
        val rules = TestRoasts.catalog.rules
        val pieces = rules.slang.allowed.toList().flatMap { word -> word.word.split("~") }.map(String::trim).filter { piece -> piece.length >= 2 }
        val texts = rules.currentExamples + rules.finalShapes.flatMap { shape -> listOf(shape.phrase, shape.label) }
        val overlaps = texts.associateWith { text ->
            val bare = NOT_HANGUL.replace(pieces.fold(PLACEHOLDER.replace(text, " ")) { rest, piece -> rest.replace(piece, " ") }, "")
            bare.windowed(GRAM).filter(forbidden::contains)
        }.filterValues(List<String>::isNotEmpty)
        assertTrue(overlaps.isEmpty(), "평가 대화·골드 덱과 겹친다: $overlaps")
    }

    @Test
    fun `편집 2판은 점검표와 고쳐 쓴 예와 꼴과 훅을 알린다`() {
        listOf("점검표", "hooks", "final_shape", "밈 틀이 장면에 맞는가", "진짜로 놀리는가", "rewrite", "picks", "{rank}", "6자 넘게", "둘 중 1등")
            .forEach { rule -> assertTrue(editor.contains(rule), rule) }
    }

    @Test
    fun `회귀 - 18판과 편집 2판 본문의 작은따옴표는 모두 겹쳐 써야 시드 SQL이 깨지지 않는다`() {
        listOf(EIGHTEENTH_HEAD, EDITOR_HEAD).forEach { head ->
            val raw = sql.substringAfter(head).substringBefore("');")
            assertFalse(Regex("(?<!')'(?!')").containsMatchIn(raw.replace("''", "")), head)
        }
    }

    companion object {
        /** 20판 전 프롬프트가 준 글자 수 범위. 판정 한 줄만 그때 상한(24자)이고 나머지는 지금과 같다. 20판에서 판정 한 줄이 28자까지 길어졌다. */
        private fun legacyRangeOf(kind: RoastTextKind): String =
            "${kind.minLength}자 이상 ${if (kind == RoastTextKind.VERDICT_LINE) LEGACY_VERDICT_MAX else kind.maxLength}자 이하"
        private const val LEGACY_VERDICT_MAX = 24

        private const val MIN_MEME_EXAMPLES = 8
        private const val MIN_HOOK_EXAMPLES = 4
        private val EDITOR_EXAMPLES = listOf("주말엔 꼭 자전거 갖다준다고 못 박음. 답장은 같은 약속을 또 들었다는 말.", "{rank} 비결 물으면 '넵넵'.")

        /**
         * 실측 합성 대화(synth2)와 골드 덱 글의 한글 다섯 자 조각(띄어쓰기·기호를 뺀 것). 평가 자료 글을 프롬프트에 옮기지 않게 막는다.
         * 평가 자료가 바뀌면 `backend/scripts/make-eval-5grams.py`로 다시 만든다(자료 경로는 인자로 준다). 실제 대화로 평가하게 되면 조각 대신 해시를 싣는다.
         */
        private const val FORBIDDEN_GRAMS = "src/test/resources/fixtures/eval-forbidden-5grams.txt.gz"
        private const val GRAM = 5
        private val NOT_HANGUL = Regex("[^가-힣]")
        private val PLACEHOLDER = Regex("\\{[a-z_]+}")
        private const val EIGHTEENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0018','roast',18,'"
        private const val SEVENTEENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0017','roast',17,'"
        private const val EDITOR_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8c0002','roast-editor',2,'"
    }
}
