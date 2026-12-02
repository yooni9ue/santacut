package com.santacut.application.roast.result

import com.santacut.domain.roast.model.RecapFact
import com.santacut.domain.share.model.RecapDeckHighlight
import com.santacut.domain.share.model.RecapDeckHighlights

/** 결론 카드 요약 칸(많아야 여섯 칸, [com.santacut.domain.roast.model.RecapSummary.highlights]). 공유하는 카드라 한 해를 한 화면에 담는다. */
data class RecapHighlightResults(val values: List<RecapHighlightResult>) {
    /** 공유 링크에 저장할 칸 목록. 칸이 없으면 null이라 저장하지 않는다. */
    fun toDeckHighlights(): RecapDeckHighlights? =
        RecapDeckHighlights(values.map { highlight -> RecapDeckHighlight(highlight.label, highlight.value) }).takeIf { values.isNotEmpty() }

    companion object {
        val EMPTY = RecapHighlightResults(emptyList())

        fun of(facts: List<RecapFact>): RecapHighlightResults = RecapHighlightResults(facts.map { fact -> RecapHighlightResult(fact.label, fact.value) })
    }
}
