package com.santacut.application.roast.result

import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.roast.model.RecapStats
import com.santacut.domain.share.model.RecapDeckHighlight
import com.santacut.domain.share.model.RecapDeckHighlights

/** 결론 카드 요약 칸(많아야 [MAX_HIGHLIGHTS]칸). 공유하는 카드라 한 해를 한 화면에 담는다. */
data class RecapHighlightResults(val values: List<RecapHighlightResult>) {
    /** 공유 링크에 저장할 칸 목록. */
    fun toDeckHighlights(): RecapDeckHighlights = RecapDeckHighlights(values.map { highlight -> RecapDeckHighlight(highlight.label, highlight.value) })

    companion object {
        const val MAX_HIGHLIGHTS = 4

        /**
         * 말풍선 수([numbers]), 기록 카드([stats], 덱에 싣지 못한 것까지 덱 순서로), 최장 연속 일수 순으로 [MAX_HIGHLIGHTS]칸을 채운다.
         * 조서 집계가 없으면 빈 목록이다.
         */
        fun of(numbers: RecapNumbers?, stats: RecapStats): RecapHighlightResults = RecapHighlightResults(
            (
                listOfNotNull(numbers?.let { found -> RecapHighlightResult(RecapNumbers.HIGHLIGHT_LABEL, found.bigValue()) }) +
                    stats.toList().map { stat -> RecapHighlightResult(stat.label, stat.bigValue) } +
                    listOfNotNull(numbers?.streakValue()?.let { value -> RecapHighlightResult(RecapNumbers.STREAK_HIGHLIGHT_LABEL, value) })
                ).take(MAX_HIGHLIGHTS),
        )
    }
}
