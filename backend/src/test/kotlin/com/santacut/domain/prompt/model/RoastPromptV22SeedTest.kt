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
 * 작가 프롬프트 22판과 편집 프롬프트(roast-editor) 6판 시드(리캡 17차). 22판은 창 자리와 말한 사람으로 장면의 주어를 확인하게 하고, 깔기 + 뒤집기 두 박자,
 * 방이 가장 크게 반응한 재료(must_use), 피할 틀(avoid_frames), 음슴체 끝, 숫자 없는 캐릭터 한 줄, 한 장면 되풀이 금지를 알린다. 편집 6판은 주어 뒤집기·없는 일 확인과 서술 펀치 고쳐 쓰기를 더한다.
 * 예문은 실측 합성 대화·골드 덱에 없는 주제로 새로 지었고(한글 다섯 자 겹침 없음) 모두 베끼기 검사 목록에 있다. 1~21판과 편집 1~5판은 고치지 않는다.
 */
class RoastPromptV22SeedTest {
    private val sql: String by lazy { Files.readString(Path.of("src/main/resources/prompts.sql")) }
    private val twentySecond: String by lazy { contentOf(TWENTY_SECOND_HEAD) }
    private val editor: String by lazy { contentOf(EDITOR_HEAD) }

    private fun contentOf(head: String): String {
        val start = sql.indexOf(head).also { index -> check(index >= 0) { "시드 없음: $head" } } + head.length
        return sql.substring(start, sql.indexOf("');", start)).replace("''", "'")
    }

    @Test
    fun `22판은 장면 주어 확인과 뒤집는 펀치와 피할 틀을 알리고 글자 수 범위가 서버 검증과 같다`() {
        RoastTextKind.entries.filterNot { kind -> kind == RoastTextKind.EVIDENCE_LINE }
            .map { kind -> "${kind.minLength}자 이상 ${kind.maxLength}자 이하" }
            .forEach { range -> assertTrue(twentySecond.contains(range), range) }
        listOf(
            "flips", "hooks", "stat_cards", "on_stat_card", "min_quoted_cards", "persona_line_options", "올해 한 줄 평", "{rank}를 꼭 한 번", "\"repair\"",
            "30자에서 50자", "6자 넘게", "[다른 사람]", "둘 중 누가 더", "내년 유망주", "순서 단정", "채움말", "본인 시점", "축하 놀림",
            "must_flips", "glosses", "앞1", "뒤1", "장면을 거꾸로 읽지 않는다", "번역투", "음슴체", "참가자 99명 중 99등", "3~17자", "비워 두지 않는다", "편집이 장면과 어긋난다고 봤다",
            "must_use", "avoid_frames", "지금 [본인]", "주어", "angle에는", "깔기", "14자 안팎", "정작", "다른 사람이 한 일을 본인 일로 썼다", "음슴체 밖 끝말", "~을 외치며",
            "근거 카드에 쓴 장면은 verdict_line과 santa_memo에 다시 쓰지 않는다", "숫자·평균·연타",
        ).forEach { rule -> assertTrue(twentySecond.contains(rule), rule) }
        val rules = TestRoasts.catalog.rules
        (rules.punitiveWords.filterNot { word -> word == "나쁜아이" } + rules.retiredFrames + rules.orderClaims.filter { claim -> claim.length > SHORT_CLAIM } + rules.fillerPunches.filter(SHOWN_FILLERS::contains) + SHOWN_TRANSLATIONESE)
            .forEach { word -> assertTrue(twentySecond.contains(word), "금지 목록을 알린다: $word") }
        assertTrue(rules.fillerPunches.containsAll(SHOWN_FILLERS), "알리는 채움말은 서버 목록에 있다")
        assertTrue(rules.translationese.containsAll(SHOWN_TRANSLATIONESE), "알리는 번역투는 서버 목록에 있다")
        assertTrue(sql.indexOf(TWENTY_SECOND_HEAD) > sql.indexOf(TWENTY_FIRST_HEAD))
        assertFalse(sql.substringAfter(TWENTY_FIRST_HEAD).substringBefore("');").contains("must_use"), "21판은 고치지 않는다")
    }

    @Test
    fun `22판은 은퇴한 내향 틀을 틀 메뉴 예문으로 가르치지 않고 와졌어와 라우럴은 정해진 꼴로만 쓰게 한다`() {
        val frameSection = twentySecond.substringAfter("# 요즘 밈 틀").substringBefore("# 말투")
        assertFalse(frameSection.contains("너무 내향적인 나"))
        assertTrue(frameSection.contains("와졌어 모드"), "깨진 변형을 짚는다")
        assertFalse(frameSection.contains("라우럴."), "라우럴을 문장 끝에 붙인 예를 싣지 않는다")
        assertTrue(twentySecond.contains("'라우럴 모드로 ~' 꼴로만"))
    }

    @Test
    fun `22판과 편집 6판 예문은 지금 예문 목록에 있어 베끼면 떨어진다`() {
        val current = TestRoasts.catalog.rules.currentExamples
        val examples = examplesOf(twentySecond) + examplesOf(editor)
        assertTrue(examples.size >= MIN_EXAMPLES, examples.toString())
        examples.forEach { example -> assertTrue(example in current, "예문은 지금 예문 목록에 있어야 한다: $example") }
    }

    @Test
    fun `22판과 편집 6판 예문은 실측 합성 대화와 골드 덱의 말과 한글 다섯 자도 겹치지 않는다`() {
        val forbidden = GZIPInputStream(Files.newInputStream(Path.of(FORBIDDEN_GRAMS))).bufferedReader().readLines().toSet()
        val rules = TestRoasts.catalog.rules
        val pieces = rules.slang.allowed.toList().flatMap { word -> word.word.split("~") }.map(String::trim).filter { piece -> piece.length >= 2 }
        val overlaps = (examplesOf(twentySecond) + examplesOf(editor)).associateWith { text ->
            val bare = NOT_HANGUL.replace(pieces.fold(text) { rest, piece -> rest.replace(piece, " ") }, "")
            bare.windowed(GRAM).filter(forbidden::contains)
        }.filterValues(List<String>::isNotEmpty)
        assertTrue(overlaps.isEmpty(), "평가 대화·골드 덱과 겹친다: $overlaps")
    }

    @Test
    fun `편집 6판은 주어 뒤집기와 없는 일을 확인하고 서술 펀치와 되풀이 장면을 고쳐 쓰게 한다`() {
        listOf(
            "점검표", "flip", "반전을 놓쳤다", "축하 놀림", "본인 시점", "채움말", "놀리되 벌주지 않는가", "은퇴한 틀", "6~28자", "rewrite", "picks", "{rank}", "6자 넘게",
            "check", "\"keep\"", "\"fix\"", "\"drop\"", "repair", "fill", "glosses", "앞1", "번역투", "음슴체", "3~17자",
            "지금 줄", "주어 뒤집기", "없는 일", "7-5", "7-6", "7-7", "트로피에 새김", "받은 말",
        ).forEach { rule -> assertTrue(editor.contains(rule), rule) }
        assertFalse(sql.substringAfter(EDITOR5_HEAD).substringBefore("');").contains("주어 뒤집기"), "편집 5판은 고치지 않는다")
    }

    @Test
    fun `회귀 - 22판과 편집 6판 본문의 작은따옴표는 모두 겹쳐 써야 시드 SQL이 깨지지 않는다`() {
        listOf(TWENTY_SECOND_HEAD, EDITOR_HEAD).forEach { head ->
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
        private const val TWENTY_SECOND_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0022','roast',22,'"
        private const val TWENTY_FIRST_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0021','roast',21,'"
        private const val EDITOR_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8c0006','roast-editor',6,'"
        private const val EDITOR5_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8c0005','roast-editor',5,'"
    }
}
