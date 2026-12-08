package com.santacut.domain.roast.model

/**
 * 장문 보고서 절 하나. 주요 장면 절([ReportSectionKind.SCENES])은 [quotes] i번째가 [paragraphs] i번째 문단의 장면이다. 다른 절의 인용은 문단 뒤에 둔다.
 *
 * @property key 절 key([ReportSectionKind.key])
 * @property heading 서버가 붙인 절 제목
 */
data class RoastReportSection(val key: String, val heading: String, val paragraphs: List<String>, val quotes: List<RoastReportQuote> = emptyList())
