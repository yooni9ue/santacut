package com.santacut.domain.prompt.model

import com.santacut.TestRoasts
import com.santacut.domain.roast.model.RoastTextKind
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 작가 프롬프트 17판과 편집 프롬프트(roast-editor) 1판 시드(리캡 12차). 17판은 필드별 각도(angles), 구간 문구 금지, 순위 자리, 부인 꼬리표·부정 판단·'상대' 규칙을 알리고,
 * 편집 프롬프트는 웃김 기준과 다듬은 문장의 재검증을 알린다. 1~16판은 고치지 않는다.
 */
class RoastPromptV17SeedTest {
    private val sql: String by lazy { Files.readString(Path.of("src/main/resources/prompts.sql")) }
    private val seventeenth: String by lazy { contentOf(SEVENTEENTH_HEAD) }
    private val editor: String by lazy { contentOf(EDITOR_HEAD) }

    private fun contentOf(head: String): String {
        val start = sql.indexOf(head).also { index -> check(index >= 0) { "시드 없음: $head" } } + head.length
        return sql.substring(start, sql.indexOf("');", start)).replace("''", "'")
    }

    @Test
    fun `17판은 각도와 순위 자리와 새 규칙을 알리고 글자 수 범위가 서버 검증과 같다`() {
        listOf(RoastTextKind.VERDICT_LINE, RoastTextKind.SANTA_MEMO, RoastTextKind.LABEL, RoastTextKind.TITLE, RoastTextKind.FINAL_LINE)
            .map(::legacyRangeOf)
            .forEach { range -> assertTrue(seventeenth.contains(range), range) }
        listOf(
            "angles", "{rank}", "[다른 사람]", "~라는 말에", "상대", "갑자기 분위기", "썰매 탑승 완료", "산타가 감동한 건 아님", "무시함", "존댓말",
            "말풍선 낱말 + 행동", "둘 중 누가 더", "\"repair\"", "30자에서 50자", "54000",
        ).forEach { rule -> assertTrue(seventeenth.contains(rule), rule) }
        assertFalse(seventeenth.contains("frame_hint"), "17판은 frame_hint 대신 angles를 쓴다")
        assertTrue(sql.indexOf(SEVENTEENTH_HEAD) > sql.indexOf(SIXTEENTH_HEAD))
        assertTrue(sql.substringAfter(SIXTEENTH_HEAD).substringBefore("');").contains("frame_hint"), "16판은 고치지 않는다")
    }

    @Test
    fun `17판 예문은 베끼기 검사 목록에 있다`() {
        val examples = TestRoasts.catalog.rules.promptExamples
        val memeExamples = Regex("예: '(.+)'$", RegexOption.MULTILINE).findAll(seventeenth.substringAfter("# 요즘 밈 틀").substringBefore("# 말투"))
            .map { match -> match.groupValues[1] }.toList()
        assertTrue(memeExamples.size >= MIN_MEME_EXAMPLES, memeExamples.toString())
        memeExamples.forEach { example -> assertTrue(example in examples, "예문은 베끼기 검사 목록에 있어야 한다: $example") }
        FINAL_EXAMPLES.forEach { example ->
            assertTrue(example in seventeenth, "17판에 실린 마지막 한 줄 예문: $example")
            assertTrue(example in examples, "마지막 한 줄 예문은 베끼기 검사 목록에 있어야 한다: $example")
        }
    }

    @Test
    fun `편집 프롬프트는 웃김 기준과 다듬은 문장 재검증과 출력 꼴을 알린다`() {
        listOf("편집장", "캡처", "[다른 사람]", "fix", "rewrite", "picks", "{rank}", "다시 검사", "부인 꼬리표", "'상대'")
            .forEach { rule -> assertTrue(editor.contains(rule), rule) }
    }

    @Test
    fun `회귀 - 17판과 편집 프롬프트 본문의 작은따옴표는 모두 겹쳐 써야 시드 SQL이 깨지지 않는다`() {
        listOf(SEVENTEENTH_HEAD, EDITOR_HEAD).forEach { head ->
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
        private val FINAL_EXAMPLES = listOf(
            "'ㄱㄱ' 소집하다 {rank} 확정.", "고기국수 공지 값으로 선물 배송 출발.", "'빨리' 독촉 끝에 {rank} 찍음.", "피시방 소집 공지로 석탄 특송 접수.",
        )
        private const val SEVENTEENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0017','roast',17,'"
        private const val SIXTEENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0016','roast',16,'"
        private const val EDITOR_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8c0001','roast-editor',1,'"
    }
}
