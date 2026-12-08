package com.santacut.domain.roast.model

/**
 * 장문 보고서 인용 하나. [text]는 작가가 고른 줄 번호로 서버가 채운 본인 말풍선 표시(이름 가림, 근거 카드와 같은 [LineQuotes])다. 작가가 쓴 글이 아니다.
 *
 * @property note 인용 아래 짧은 설명(작가 글, 없으면 null)
 */
data class RoastReportQuote(val text: String, val note: String? = null)
