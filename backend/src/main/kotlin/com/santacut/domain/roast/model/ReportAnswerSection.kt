package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

/** 장문 보고서 작가 응답의 절 하나. [key]는 [ReportSectionKind.key]다. */
@JsonIgnoreProperties(ignoreUnknown = true)
data class ReportAnswerSection(val key: String = "", val paragraphs: List<String> = emptyList(), val quotes: List<ReportAnswerQuote> = emptyList())
