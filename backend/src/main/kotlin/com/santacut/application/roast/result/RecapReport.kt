package com.santacut.application.roast.result

import com.santacut.domain.roast.model.RoastReport
import com.santacut.domain.roast.model.RoastReportQuote
import com.santacut.domain.roast.model.RoastReportSection

/**
 * 리캡 장문 보고서. 채점 뒤 팩폭 작가와 나란히 부른 보고서 작가(recap-report 프롬프트)가 쓰고 서버가 검증해 저장한 것이다([RoastReport]).
 *
 * @property title 제목
 * @property lead 요약 단락(4판부터는 요약 줄을 이어 붙인 글)
 * @property sections 절 목록(기본 현황, 말버릇 분석, 방 안의 포지션, 결정적 장면, 항목별 점수, 최종 판정, 분석관 권고)
 * @property summaryPoints 분석 요약 줄(4판부터 세 줄). 3판까지 쓴 보고서는 비었다.
 */
data class RecapReport(val title: String, val lead: String, val sections: List<RecapReportSection>, val summaryPoints: List<String> = emptyList()) {
    companion object {
        fun from(report: RoastReport): RecapReport = RecapReport(report.title, report.summary, report.sections.map(::sectionOf), report.summaryPoints)

        private fun sectionOf(section: RoastReportSection): RecapReportSection = RecapReportSection(
            section.key, section.heading, section.paragraphs, section.quotes.map { quote: RoastReportQuote -> RecapReportQuote(quote.text, quote.note) },
            section.headline, section.facts,
        )
    }
}
