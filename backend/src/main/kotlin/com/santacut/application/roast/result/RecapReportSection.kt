package com.santacut.application.roast.result

/**
 * 리캡 장문 보고서 절 하나. 주요 장면 절(scenes)은 [quotes] i번째가 [paragraphs] i번째 문단의 장면이고, 다른 절의 인용은 문단 뒤에 둔다.
 *
 * @property key 절 key(overview, habits, role, scenes, scores, verdict, advice)
 * @property heading 절 제목(서버 상수, 번호 포함)
 * @property paragraphs 문단(비어 있지 않다)
 * @property quotes 인용 블록(본인 말풍선). 없으면 비었다.
 * @property headline 절의 한 줄 판정. 3판까지 쓴 보고서거나 쓸 수 없었으면 null이다.
 * @property facts 숫자를 담은 짧은 근거 칩. 없으면 비었다.
 */
data class RecapReportSection(
    val key: String,
    val heading: String,
    val paragraphs: List<String>,
    val quotes: List<RecapReportQuote> = emptyList(),
    val headline: String? = null,
    val facts: List<String> = emptyList(),
)
