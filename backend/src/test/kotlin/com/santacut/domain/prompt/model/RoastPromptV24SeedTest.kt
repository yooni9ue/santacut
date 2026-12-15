package com.santacut.domain.prompt.model

import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 작가 프롬프트 24판 시드(2026-12-15 오너 요구 "착한 짓 나쁜 짓 항목 더"). 23판 본문에 착한 짓·나쁜 짓 쪽마다 네 장, 쪽 규칙(side_rule), 되풀이 상한(두 장),
 * 0번 칩 카드가 빠진다는 것, 숫자를 지어내지 않기를 더한다. 1~23판은 고치지 않는다.
 */
class RoastPromptV24SeedTest {
    private val sql: String by lazy { Files.readString(Path.of("src/main/resources/prompts.sql")) }
    private val twentyFourth: String by lazy { contentOf(TWENTY_FOURTH_HEAD) }
    private val twentyThird: String by lazy { contentOf(TWENTY_THIRD_HEAD) }

    private fun contentOf(head: String): String {
        val start = sql.indexOf(head).also { index -> check(index >= 0) { "시드 없음: $head" } } + head.length
        return sql.substring(start, sql.indexOf("');", start)).replace("''", "'")
    }

    @Test
    fun `24판은 쪽마다 네 장과 쪽 규칙과 되풀이 상한과 0번 칩과 숫자 지어내기 금지를 알린다`() {
        listOf("쪽마다 네 장까지", "side_rule", "많아야 두 장", "횟수가 0인 칩", "지어내지 않는다", "쪽마다 많아야 네 장이다", "30~50자").forEach { rule ->
            assertTrue(twentyFourth.contains(rule), rule)
        }
        assertFalse(twentyThird.contains("쪽마다 네 장까지"), "23판은 고치지 않는다")
        assertTrue(sql.indexOf(TWENTY_FOURTH_HEAD) > sql.indexOf(TWENTY_THIRD_HEAD))
    }

    @Test
    fun `24판은 23판 본문을 그대로 이어받아 새 절과 slots 설명만 다르다`() {
        val added = twentyFourth.substringAfter("# 착한 짓과 나쁜 짓은 쪽마다 네 장까지다").substringBefore("# 출력")
        val rest = twentyFourth.replace(added, "").replace("# 착한 짓과 나쁜 짓은 쪽마다 네 장까지다", "")
        val oldLines = twentyThird.lines().filterNot { line -> line.startsWith("- slots:") }
        val newLines = rest.lines().filterNot { line -> line.startsWith("- slots:") || line.isBlank() }
        assertEquals(oldLines.filterNot(String::isBlank), newLines)
    }

    @Test
    fun `회귀 - 24판 본문의 작은따옴표는 모두 겹쳐 써야 시드 SQL이 깨지지 않는다`() {
        val raw = sql.substringAfter(TWENTY_FOURTH_HEAD).substringBefore("');")
        assertFalse(Regex("(?<!')'(?!')").containsMatchIn(raw.replace("''", "")))
    }

    companion object {
        private const val TWENTY_FOURTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0024','roast',24,'"
        private const val TWENTY_THIRD_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8b0023','roast',23,'"
    }
}
