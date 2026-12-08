package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

/** 장문 보고서 작가 응답의 인용 하나. 작가는 본인 줄 번호 [lineId]만 고르고 글은 서버가 채운다. [note]는 인용 아래 짧은 설명이다. */
@JsonIgnoreProperties(ignoreUnknown = true)
data class ReportAnswerQuote(@JsonProperty("line_id") val lineId: Int? = null, val note: String? = null)
