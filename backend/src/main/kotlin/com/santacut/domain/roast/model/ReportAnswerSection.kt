package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

/**
 * 장문 보고서 작가 응답의 절 하나. [key]는 [ReportSectionKind.key]다(4판부터 [headline]과 [facts]를 함께 쓴다).
 *
 * @property headline 절의 한 줄 판정
 * @property facts 숫자를 앞세운 짧은 근거 칩
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class ReportAnswerSection(
    val key: String = "",
    val headline: String? = null,
    val facts: List<String> = emptyList(),
    val paragraphs: List<String> = emptyList(),
    val quotes: List<ReportAnswerQuote> = emptyList(),
)
