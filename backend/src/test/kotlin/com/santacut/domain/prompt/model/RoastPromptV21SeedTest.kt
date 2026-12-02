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
 * 작가 프롬프트 21판과 편집 프롬프트(roast-editor) 5판 시드(리캡 16차). 21판은 장면 오독(순서 표시, 짧은 말 풀이, 뜻 뒤집기)을 막고, 꼭 쓸 반전 줄(must_flips),
 * 번역투·틀린 활용, 순위를 채운 글자 수 예산을 알리고 캐릭터 한 줄을 비우지 않게 한다. 편집 5판은 장면 사실 확인(check)과 기계적 사유(repair) 고쳐 쓰기, 비어 온 필드 채우기(fill)를 한다.
 * 예문은 실측 합성 대화·골드 덱에 없는 주제로 새로 지었고(한글 다섯 자 겹침 없음) 모두 베끼기 검사 목록에 있다. 1~20판과 편집 1~4판은 고치지 않는다.
 */
class RoastPromptV21SeedTest {
    private val sql: String by lazy { Files.readString(Path.of("src/main/resources/prompts.sql")) }
    private val twentyFirst: String by lazy { contentOf(TWENTY_FIRST_HEAD) }
    private val editor: String by lazy { contentOf(EDITOR_HEAD) }

    private fun contentOf(head: String): String {
        val start = sql.indexOf(head).also { index -> check(index >= 0) { "시드 없음: $head" } } + head.length
        return sql.substring(start, sql.indexOf("');", start)).replace("''", "'")
    }

    @Test
    fun `21판은 장면 오독과 번역투 규칙을 알리고 글자 수 범위가 서버 검증과 같다`() {
        RoastTextKind.entries.filterNot { kind -> kind == RoastTextKind.EVIDENCE_LINE }
            .map { kind -> "${kind.minLength}자 이상 ${kind.maxLength}자 이하" }
            .forEach { range -> assertTrue(twentyFirst.contains(range), range) }
        listOf(
            "flips", "hooks", "stat_cards", "on_stat_card", "min_quoted_cards", "persona_line_options", "올해 한 줄 평", "{rank}를 꼭 한 번", "\"repair\"",
            "30자에서 50자", "6자 넘게", "[다른 사람]", "둘 중 누가 더", "내년 유망주", "순서 단정", "채움말", "본인 시점", "축하 놀림",
            "must_flips", "glosses", "앞1", "뒤1", "장면을 거꾸로 읽지 않는다", "번역투", "음슴체", "참가자 99명 중 99등", "3~17자", "비워 두지 않는다", "편집이 장면과 어긋난다고 봤다",
        ).forEach { rule -> assertTrue(twentyFirst.contains(rule), rule) }
        val rules = TestRoasts.catalog.rules
        (rules.punitiveWords.filterNot { word -> word == "나쁜아이" } + (rules.retiredFrames - RETIRED_IN_TWENTY_SECOND) + rules.orderClaims.filter { claim -> claim.length > SHORT_CLAIM } + rules.fillerPunches.filter(SHOWN_FILLERS::contains) + SHOWN_TRANSLATIONESE)
            .forEach { word -> assertTrue(twentyFirst.contains(word), "금지 목록을 알린다: $word") }
        assertTrue(rules.fillerPunches.containsAll(SHOWN_FILLERS), "알리는 채움말은 서버 목록에 있다")
        assertTrue(rules.translationese.containsAll(SHOWN_TRANSLATIONESE), "알리는 번역투는 서버 목록에 있다")
        assertTrue(sql.indexOf(TWENTY_FIRST_HEAD) > sql.indexOf(TWENTIETH_HEAD))
        assertFalse(sql.substringAfter(TWENTIETH_HEAD).substringBefore("');").contains("must_flips"), "20판은 고치지 않는다")
    }

    @Test
    fun `21판은 은퇴한 내향 틀을 틀 메뉴 예문으로 가르치지 않고 와졌어는 정해진 꼴로만 쓰게 한다`() {
        val frameSection = twentyFirst.substringAfter("# 요즘 밈 틀").substringBefore("# 말투")
        assertFalse(frameSection.contains("너무 내향적인 나"))
        assertTrue(frameSection.contains("와졌어 모드"), "깨진 변형을 짚는다")
    }

    @Test
    fun `21판과 편집 5판 예문은 지금 예문 목록에 있어 베끼면 떨어진다`() {
        val current = TestRoasts.catalog.rules.currentExamples
        val examples = examplesOf(twentyFirst) + examplesOf(editor)
        assertTrue(examples.size >= MIN_EXAMPLES, examples.toString())
        examples.forEach { example -> assertTrue(example in current, "예문은 지금 예문 목록에 있어야 한다: $example") }
    }

    @Test
    fun `21판과 편집 5판 예문은 실측 합성 대화와 골드 덱의 말과 한글 다섯 자도 겹치지 않는다`() {
        val forbidden = GZIPInputStream(Files.newInputStream(Path.of(FORBIDDEN_GRAMS))).bufferedReader().readLines().toSet()
        val rules = TestRoasts.catalog.rules
        val pieces = rules.slang.allowed.toList().flatMap { word -> word.word.split("~") }.map(String::trim).filter { piece -> piece.length >= 2 }
        val overlaps = (examplesOf(twentyFirst) + examplesOf(editor)).associateWith { text ->
            val bare = NOT_HANGUL.replace(pieces.fold(text) { rest, piece -> rest.replace(piece, " ") }, "")
            bare.windowed(GRAM).filter(forbidden::contains)
        }.filterValues(List<String>::isNotEmpty)
        assertTrue(overlaps.isEmpty(), "평가 대화·골드 덱과 겹친다: $overlaps")
    }

    @Test
    fun `편집 5판은 장면 사실 확인과 기계적 사유 고쳐 쓰기와 빈 필드 채우기를 알린다`() {
        listOf(
            "점검표", "flip", "반전을 놓쳤다", "축하 놀림", "본인 시점", "채움말", "놀리되 벌주지 않는가", "은퇴한 틀", "6~28자", "rewrite", "picks", "{rank}", "6자 넘게",
            "check", "\"keep\"", "\"fix\"", "\"drop\"", "repair", "fill", "glosses", "앞1", "번역투", "음슴체", "3~17자",
        ).forEach { rule -> assertTrue(editor.contains(rule), rule) }
        assertFalse(sql.substringAfter(EDITOR4_HEAD).substringBefore("');").contains("repair가 있는"), "편집 4판은 고치지 않는다")
    }

    @Test
    fun `회귀 - 21판과 편집 5판 본문의 작은따옴표는 모두 겹쳐 써야 시드 SQL이 깨지지 않는다`() {
        listOf(TWENTY_FIRST_HEAD, EDITOR_HEAD).forEach { head ->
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
        private val SHOWN_TRANSLATIONESE = listOf("답변을 받", "라고 덧붙", "반감된")
        private val NOT_HANGUL = Regex("[^가-힣]")
        private val HANGUL = Regex("[가-힣]")
        private val LINE_EXAMPLE = Regex("^- 예[^:]*: ([^'].+)$", RegexOption.MULTILINE)
        private val QUOTED_EXAMPLE = Regex("(?:예|\\(나쁨\\)|\\(좋음\\)): '((?:[^'\\n]|'[^'\\n]*'(?=[^'\\n]*'))+)'")
        private const val FORBIDDEN_GRAMS = "src/test/resources/fixtures/eval-forbidden-5grams.txt.gz"
        private const val TWENTY_FIRST_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0021','roast',21,'"
        private const val TWENTIETH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0020','roast',20,'"
        private const val EDITOR_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8c0005','roast-editor',5,'"
        private const val EDITOR4_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8c0004','roast-editor',4,'"
    }
}
