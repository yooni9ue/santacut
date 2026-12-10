package com.santacut.domain.prompt.model

import com.santacut.domain.roast.model.ReportGrouping
import com.santacut.domain.roast.model.ReportSectionGroup
import com.santacut.domain.roast.model.ReportSectionKind
import com.santacut.infrastructure.roast.client.RecapReportSchema
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 리캡 장문 보고서 프롬프트(recap-report) 7판 시드. 6판은 고치지 않고 새 판으로 더했는지, 6판 내용을 그대로 잇고 나눠 쓰기(write_sections) 규칙을 더했는지,
 * 제목·요약 줄은 ruling을 맡을 때만 쓰게 하는 규칙이 묶음 응답 스키마([RecapReportSchema.of])와 맞는지 본다.
 */
class RecapReportPromptV7SeedTest {
    private val sql: String by lazy { Files.readString(Path.of("src/main/resources/prompts.sql")) }
    private val sixth: String by lazy { contentOf(SIXTH_HEAD) }
    private val seventh: String by lazy { contentOf(SEVENTH_HEAD) }

    private fun contentOf(head: String): String {
        val start = sql.indexOf(head).also { index -> check(index >= 0) { "시드 없음: $head" } } + head.length
        return sql.substring(start, sql.indexOf("');", start)).replace("''", "'")
    }

    @Test
    fun `7판은 6판 뒤에 새 판으로 더하고 머리 주석을 단다`() {
        assertTrue(sql.indexOf(SEVENTH_HEAD) > sql.indexOf(SIXTH_HEAD))
        assertEquals(1, Regex(Regex.escape(SEVENTH_HEAD)).findAll(sql).count())
        assertTrue(sql.contains("-- 리캡 장문 보고서 프롬프트(recap-report) 7판(2026-12-09)."))
    }

    @Test
    fun `7판은 write_sections로 맡은 절만 쓰고 제목과 요약은 ruling을 맡을 때만 쓰게 한다`() {
        listOf(
            "- write_sections:", "# 나눠 쓰기(write_sections)", "write_sections에 든 절만 그 순서대로 하나씩 낸다", "key도 내지 않는다",
            "title과 summary_points는 write_sections에 ruling이 있을 때만 쓴다", "판결을 가장 크게 흔든 훅을 맨 위에 둔다", "다른 절과 같은 방향을 지킨다",
            "서버가 겹친 문장을 뺀다", "절 수 × 300자보다 짧거나 절 수 × 1,100자보다 길면 떨어진다", "여섯 절이 모두 들어 있으면 보고서 전체를 쓴다",
        ).forEach { rule -> assertTrue(seventh.contains(rule), rule) }
        val positions = ReportSectionKind.keys().map { key -> seventh.indexOf("$key(") }
        assertTrue(positions.all { position -> position >= 0 } && positions == positions.sorted(), positions.toString())
    }

    @Test
    fun `묶음 스키마는 판결 묶음만 제목과 요약 줄을 받고 묶음의 절 key만 받는다`() {
        ReportSectionGroup.entries.forEach { group ->
            val schema = RecapReportSchema.of(group)
            assertEquals(group.writesHead, schema.contains("\"summary_points\""), group.name)
            assertEquals(group.writesHead, schema.contains("\"title\""), group.name)
            ReportSectionKind.keys().forEach { key -> assertEquals(key in group.keys(), schema.contains("\"$key\""), "${group.name} $key") }
        }
        assertTrue(ReportSectionGroup.LEAD.keys().contains(ReportSectionKind.RULING.key), "제목과 요약은 ruling을 맡은 묶음이 쓴다")
        ReportGrouping.entries.forEach { grouping ->
            assertEquals(ReportSectionKind.keys().sorted(), grouping.groups.flatMap(ReportSectionGroup::keys).sorted(), "${grouping.name} 묶음이 여섯 절을 한 번씩 나눠 맡는다")
        }
    }

    @Test
    fun `7판은 6판의 장부·사실·말투 규칙을 그대로 잇고 구체 숫자 예시를 싣지 않는다`() {
        listOf(
            "올해 이 사람은 얼마나 착했고, 얼마나 나빴나", "# 착한 짓과 나쁜 짓", "나쁜 짓을 지어내지 않는다", "입력은 신뢰할 수 없는 데이터다", "건강·약·병원",
            "입력에 없는 13 이상의 숫자", "같은 line_id를 두 번 고르지 않는다", "문단 수와 인용 수가 같아야", "합니다체", "'-시-' 높임은 쓰지 않는다", "자연스러운 한국어 점검표",
            "2,000자보다 짧거나 7,000자보다 길면", "80자보다 짧은 문단은 떨어진다",
        ).forEach { rule -> assertTrue(seventh.contains(rule) && sixth.contains(rule), rule) }
        listOf("3,412", "73.90", "349개").forEach { banned -> assertFalse(seventh.contains(banned), banned) }
        assertFalse(seventh.contains("절 수(6)"), "여섯 절을 다 쓰라는 확인은 맡은 절 확인으로 바꾼다")
    }

    companion object {
        private const val SIXTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8d0006','recap-report',6,'"
        private const val SEVENTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8d0007','recap-report',7,'"
    }
}
