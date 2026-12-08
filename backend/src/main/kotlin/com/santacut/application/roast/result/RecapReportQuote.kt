package com.santacut.application.roast.result

/**
 * 리캡 장문 보고서 인용 블록 하나. 본인 말풍선 표시(이름 가림)를 서버가 채운 것이다.
 *
 * @property text 말풍선 글
 * @property note 인용 아래 짧은 설명. 없으면 null이다.
 */
data class RecapReportQuote(val text: String, val note: String?)
