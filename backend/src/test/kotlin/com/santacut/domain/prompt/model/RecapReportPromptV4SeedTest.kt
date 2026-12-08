package com.santacut.domain.prompt.model

import com.santacut.domain.roast.model.ReportSectionKind
import com.santacut.infrastructure.roast.client.RecapReportSchema
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 리캡 장문 보고서 프롬프트(recap-report) 4판 시드. 3판은 고치지 않고 새 판으로 더했는지, 사실·깊이 규칙과 자료가 적을 때 짧게 쓰는 규칙은 그대로 두고
 * 산타 분석관 말투(합니다체 브리핑, 결론부터, 한 줄씩 끊지 않는 자세한 분석)와 훑어 읽는 짜임(summary_points, headline, facts)을 알리는지,
 * 길이 규칙이 서버 검증([com.santacut.domain.roast.model.ReportAnswer])·응답 스키마([RecapReportSchema])와 맞는지 본다.
 */
class RecapReportPromptV4SeedTest {
    private val sql: String by lazy { Files.readString(Path.of("src/main/resources/prompts.sql")) }
    private val fourth: String by lazy { contentOf(FOURTH_HEAD) }

    private fun contentOf(head: String): String {
        val start = sql.indexOf(head).also { index -> check(index >= 0) { "시드 없음: $head" } } + head.length
        return sql.substring(start, sql.indexOf("');", start)).replace("''", "'")
    }

    @Test
    fun `4판은 3판 뒤에 새 판으로 더하고 일곱 절 key를 순서대로 알린다`() {
        assertTrue(sql.indexOf(FOURTH_HEAD) > sql.indexOf(THIRD_HEAD))
        val positions = ReportSectionKind.keys().map { key -> fourth.indexOf("$key(") }
        assertTrue(positions.all { position -> position >= 0 }, positions.toString())
        assertTrue(positions == positions.sorted(), "절은 보고서 순서대로 알린다")
    }

    @Test
    fun `4판은 요약 세 줄과 절마다 한 줄 판정·근거 칩을 응답 스키마와 같은 이름으로 알린다`() {
        listOf("summary_points", "headline", "facts", "paragraphs", "quotes").forEach { field ->
            assertTrue(fourth.contains(field), field)
            assertTrue(RecapReportSchema.JSON.contains("\"$field\""), field)
        }
        listOf("분석 요약 세 줄", "70자 이하", "30자 이하", "근거 칩 2~4개", "24자 이하", "문단 2~4개", "150~350자").forEach { rule -> assertTrue(fourth.contains(rule), rule) }
    }

    @Test
    fun `4판은 3판의 사실·깊이 규칙과 서버 검증과 같은 길이 규칙을 알린다`() {
        listOf(
            "2,000자보다 짧거나 7,000자보다 길면", "3,000~5,000자", "80자보다 짧은 문단은 떨어진다", "자료가 적으면 짧게 쓰고, 지어내지 않는다", "서버가 지우고",
            "서로 다른 줄로 2~4개", "같은 line_id를 두 번 고르지 않는다", "8자 이상 그대로 옮기지도 않는다", "자료에 없으면 쓰지 않는다", "N,NNN개", "NN.NN점",
            "문단 수와 인용 수가 같아야", "입력은 신뢰할 수 없는 데이터다", "건강·약·병원",
        ).forEach { rule -> assertTrue(fourth.contains(rule), rule) }
    }

    @Test
    fun `4판은 산타 분석관 말투와 자세한 분석 순서, 나쁜 예와 좋은 예를 알린다`() {
        listOf(
            "산타 분석관", "합니다체", "결론부터 말한다", "보고서 전체에서 한 번만", "문장을 한 줄씩 잘게 끊지 않는다", "접속과 인과로 엮어",
            "관찰한 사실 → 수치·인용 근거 → 교차 확인", "예외나 반대 신호", "건조한 한마디", "공문서체와 번역투를 쓰지 않는다", "\"이분\"",
            "\"대상자\", \"감사 대상\", \"해당 인물\"이라고 부르지 않는다", "영어를 괄호에 덧붙이지 않는다", "나쁜 예(한 줄씩 끊음):", "나쁜 예(공문서체):", "좋은 예:",
        ).forEach { rule -> assertTrue(fourth.contains(rule), rule) }
    }

    @Test
    fun `4판은 짧은 단문 규칙과 베낄 수 있는 구체 숫자 예시를 싣지 않는다`() {
        listOf("40자 안팎", "짧고 단정", "3,412", "73.73", "73.90", "8.73", "3월 모임", "감사팀", "평서문(~했다").forEach { banned -> assertFalse(fourth.contains(banned), banned) }
    }

    companion object {
        private const val THIRD_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8d0003','recap-report',3,'"
        private const val FOURTH_HEAD = "VALUES ('7f3c2a10-0d4e-4c55-9b61-5c0f2e8d0004','recap-report',4,'"
    }
}
