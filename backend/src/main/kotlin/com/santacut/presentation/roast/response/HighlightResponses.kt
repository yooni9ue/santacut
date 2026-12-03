package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.application.roast.result.RecapHighlightResults

/** 결론 카드 요약 칸(많아야 여섯 칸). JSON에서는 배열 하나로 나간다. */
class HighlightResponses(@field:JsonValue private val values: List<HighlightResponse>) {
    companion object {
        fun from(highlights: RecapHighlightResults): HighlightResponses =
            HighlightResponses(highlights.values.map { highlight -> HighlightResponse(highlight.label, highlight.value) })
    }
}
