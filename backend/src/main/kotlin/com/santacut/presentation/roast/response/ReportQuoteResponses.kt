package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.application.roast.result.RecapReportQuote

/** 보고서 단락의 인용 블록 목록. JSON에서는 배열 하나로 나간다. */
class ReportQuoteResponses(@field:JsonValue private val values: List<ReportQuoteResponse>) {
    companion object {
        fun from(quotes: List<RecapReportQuote>): ReportQuoteResponses =
            ReportQuoteResponses(quotes.map { quote -> ReportQuoteResponse(quote.text, quote.note, quote.masked, quote.speaker, quote.sentAt) })
    }
}
