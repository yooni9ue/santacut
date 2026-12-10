package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 장문 보고서 작가 응답의 절 하나. [key]는 [ReportSectionKind.key]다(4판부터 [headline]과 [facts]를 함께 쓴다).
 *
 * @property headline 절의 한 줄 판정
 * @property facts 숫자를 앞세운 짧은 근거 칩
 * @property lineIds 문단이 가리키는 본인 줄 번호(13판, 고르지 않아도 된다). 인용 줄과 함께 그 절 문장의 시각·연달아·날짜·제안 검사 범위가 된다([ReportSceneGuard]).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class ReportAnswerSection(
    val key: String = "",
    val headline: String? = null,
    val facts: List<String> = emptyList(),
    val paragraphs: List<String> = emptyList(),
    val quotes: List<ReportAnswerQuote> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("line_ids") val lineIds: List<Int> = emptyList(),
) {
    /** 이 절 문장이 가리키는 줄: 인용 줄과 [lineIds]. */
    fun refs(): Set<Int> = quotes.mapNotNull(ReportAnswerQuote::lineId).toSet() + lineIds

    /** 주요 장면 절 [index]번 문단이 가리키는 줄: 짝 인용 줄과 [lineIds]. */
    fun refsOfScene(index: Int): Set<Int> = setOfNotNull(quotes.getOrNull(index)?.lineId) + lineIds
}
