package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.application.roast.result.RecapReportSection

/** 보고서 단락 묶음 목록(덱 순서). JSON에서는 배열 하나로 나간다. */
class ReportSectionResponses(@field:JsonValue private val values: List<ReportSectionResponse>) {
    companion object {
        fun from(sections: List<RecapReportSection>): ReportSectionResponses = ReportSectionResponses(
            sections.map { section ->
                ReportSectionResponse(section.key, section.heading, section.headline, section.facts, section.paragraphs, ReportQuoteResponses.from(section.quotes))
            },
        )
    }
}
