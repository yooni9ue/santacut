package com.santacut.domain.prompt.model

import com.santacut.infrastructure.roast.client.RecapReportSchema
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 리캡 장문 보고서 프롬프트(recap-report) 13판과 윤문 프롬프트(recap-report-polish) 8판 시드. 12판과 윤문 7판은 고치지 않고 새 판으로 더했는지,
 * 13판이 분 단위 시각과 scene_facts를 알리고 시간 간격·순서·연달아·날짜·제안을 서버 사실로만 쓰게 하는지, 비교·순위·low_confidence·되풀이 규칙을 더했는지,
 * 윤문 8판이 시간 표현과 비교 말을 새로 넣지 못하게 하고 line_ids를 지키게 하는지 본다.
 */
class RecapReportPromptV13SeedTest {
    private val sql: String by lazy { Files.readString(Path.of("src/main/resources/prompts.sql")) }
    private val twelfth: String by lazy { contentOf(TWELFTH_HEAD) }
    private val thirteenth: String by lazy { contentOf(THIRTEENTH_HEAD) }
    private val polish7: String by lazy { contentOf(POLISH7_HEAD) }
    private val polish8: String by lazy { contentOf(POLISH8_HEAD) }

    private fun contentOf(head: String): String {
        val start = sql.indexOf(head).also { index -> check(index >= 0) { "시드 없음: $head" } } + head.length
        return sql.substring(start, sql.indexOf("');", start)).replace("''", "'")
    }

    @Test
    fun `13판과 윤문 8판은 12판과 윤문 7판 뒤에 새 판으로 한 번씩 더하고 머리 주석을 단다`() {
        assertTrue(sql.indexOf(THIRTEENTH_HEAD) > sql.indexOf(POLISH7_HEAD))
        assertTrue(sql.indexOf(POLISH8_HEAD) > sql.indexOf(THIRTEENTH_HEAD))
        listOf(THIRTEENTH_HEAD, POLISH8_HEAD).forEach { head -> assertEquals(1, Regex(Regex.escape(head)).findAll(sql).count(), head) }
        assertTrue(sql.contains("-- 리캡 장문 보고서 프롬프트(recap-report) 13판(2026-12-10)."))
        assertTrue(sql.contains("-- 리캡 장문 보고서 윤문 프롬프트(recap-report-polish) 8판(2026-12-10)."))
        val first = sql.lines().first()
        assertTrue(first.contains("리캡 장문 보고서 프롬프트(recap-report) 1판부터 14판"), first)
        assertTrue(first.contains("보고서 윤문 프롬프트(recap-report-polish) 1판부터 9판"), first)
    }

    @Test
    fun `13판은 12판의 나눠 쓰기·문단 짜임·사실 규칙을 그대로 잇는다`() {
        listOf(
            "# 나눠 쓰기(write_sections)", "# 착한 짓과 나쁜 짓", "# 문단 쓰는 법: 근거 하나를 깊게", "# 사실 규칙", "# 유행어(slang_pool)", "# 자연스러운 한국어 점검표",
            "입력에 없는 13 이상의 숫자", "절 하나가 300자보다 짧거나 1,100자보다 길면 떨어진다", "해요체로 쓴다", "'-시-' 높임은 쓰지 않는다",
        ).forEach { rule -> assertTrue(thirteenth.contains(rule) && twelfth.contains(rule), rule) }
    }

    @Test
    fun `13판은 분 단위 시각과 scene_facts를 알리고 시간 간격·순서·연달아·날짜·제안을 서버 사실로만 쓰게 한다`() {
        listOf(
            "\"줄번호|월-일 요일 시:분|본문\"", "\"지금 [본인] 03-17 14:39|본문\"", "- scene_facts:", "gap_minutes", "other_between", "same_burst", "burst_size",
            "# 시각·순서·발화자 규칙(scene_facts)", "scene_facts와 contexts에 적힌 시각에서만 쓴다", "scene_facts에 간격이 없으면", "시간 표현을 쓰지 않는다",
            "다른 날짜나 다른 scene의 줄을 한 장면이나 한 인과 이야기로 엮지 않는다", "그 낱말을 가장 먼저 말한 사람에게만 붙인다",
            "other_between이 true인 두 말은 연달아 보낸 말이 아니다", "- line_ids:", "이틀에 걸친 일을 하루로 쓰지 않는다",
        ).forEach { rule -> assertTrue(thirteenth.contains(rule), rule) }
        assertFalse(thirteenth.contains("\"줄번호|월-일 시|본문\""))
        assertTrue(RecapReportSchema.JSON.contains("\"line_ids\""))
    }

    @Test
    fun `13판은 비교 값을 입력 문구 그대로 쓰고 순위에 모집단을 붙이며 근거 적은 항목과 숫자 되풀이를 다룬다`() {
        listOf(
            "# 비교·순위·되풀이 규칙", "입력에 적힌 말과 분모 그대로만 쓴다", "\"전체 평균 NN점\"", "\"보통 사람의 N배\"처럼 입력에 없는 기준을 쓰지 않는다",
            "모집단 없이 \"통합 순위\"", "low_confidence가 true인 항목은 근거가 적어 총점에서 뺐다고만 말한다", "\"참고용\"", "같은 숫자를 주장의 중심으로 쓰는 절은 많아야 두 절이다",
        ).forEach { rule -> assertTrue(thirteenth.contains(rule), rule) }
        assertFalse(thirteenth.contains("level(보통 사람과 견준 수준)"))
    }

    @Test
    fun `윤문 8판은 7판의 지킬 것을 잇고 시간 표현·제안한 사람·비교 말을 바꾸거나 더하지 못하게 한다`() {
        listOf("서버가 윤문본을 버리고 원본을 쓴다", "짜임을 바꾸지 않는다", "숫자는 한 글자도 바꾸지 않는다", "- 장식 이미지:").forEach { rule ->
            assertTrue(polish8.contains(rule) && polish7.contains(rule), rule)
        }
        listOf(
            "quotes의 line_id와 순서, line_ids를 그대로 둔다", "시간 표현을 새로 넣지 않는다", "\"연달아\"", "제안한 사람을 바꾸지 않는다",
            "\"전체 평균\", \"평균 점수\", \"보통 사람\"", "원문에 없던 시간 간격·순서 말과 비교 말을 더하지 않았는지",
        ).forEach { rule -> assertTrue(polish8.contains(rule), rule) }
    }

    companion object {
        private const val TWELFTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8d0012','recap-report',12,'"
        private const val THIRTEENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8d0013','recap-report',13,'"
        private const val POLISH7_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8e0007','recap-report-polish',7,'"
        private const val POLISH8_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8e0008','recap-report-polish',8,'"
    }
}
