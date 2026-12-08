package com.santacut.domain.roast.model

/**
 * 장문 보고서 절 하나. 주요 장면 절([ReportSectionKind.SCENES])은 [quotes] i번째가 [paragraphs] i번째 문단의 장면이다. 다른 절의 인용은 문단 뒤에 둔다.
 * 3판까지 저장한 보고서에는 [headline]과 [facts]가 없다(읽을 때 null과 빈 목록이다).
 *
 * @property key 절 key([ReportSectionKind.key])
 * @property heading 서버가 붙인 절 제목
 * @property headline 절의 한 줄 판정. 없으면 null이다.
 * @property facts 숫자를 앞세운 짧은 근거 칩. 없으면 비었다.
 */
data class RoastReportSection(
    val key: String,
    val heading: String,
    val paragraphs: List<String>,
    val quotes: List<RoastReportQuote> = emptyList(),
    val headline: String? = null,
    val facts: List<String> = emptyList(),
) {
    /** 되풀이를 따지는 글(한 줄 판정, 문단, 인용 설명). 묶음을 합칠 때([RoastReport.mergedWith]) 쓴다. */
    fun texts(): List<String> = listOfNotNull(headline) + paragraphs + quotes.mapNotNull(RoastReportQuote::note)
}
