package com.santacut.application.roast.result

import com.santacut.domain.roast.model.RoastReport
import com.santacut.domain.roast.model.RoastReportQuote
import com.santacut.domain.roast.model.RoastReportSection

/**
 * 리캡 장문 보고서. 채점 뒤 팩폭 작가와 나란히 부른 보고서 작가(recap-report 프롬프트)가 쓰고 서버가 검증해 저장한 것이다([RoastReport]).
 *
 * @property title 제목
 * @property lead 요약 단락
 * @property sections 절 목록(조사 개요, 대화 습관 분석, 대화 속 역할, 주요 장면, 항목별 평가, 종합 판정, 산타의 권고)
 */
data class RecapReport(val title: String, val lead: String, val sections: List<RecapReportSection>) {
    companion object {
        fun from(report: RoastReport): RecapReport = RecapReport(report.title, report.summary, report.sections.map(::sectionOf))

        private fun sectionOf(section: RoastReportSection): RecapReportSection =
            RecapReportSection(section.key, section.heading, section.paragraphs, section.quotes.map { quote: RoastReportQuote -> RecapReportQuote(quote.text, quote.note) })
    }
}
