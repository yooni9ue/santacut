package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonValue

/** 작가 입력의 칩 후보 목록(chips). JSON에서는 배열 하나로 나간다. */
class RoastChipHints(private val values: List<RoastChipHint>) {
    @JsonValue
    fun toList(): List<RoastChipHint> = values.toList()

    /** 칩마다 붙여도 되는 본인 줄 번호([linesOf], 앞 [MAX_LINES]개)를 실은 목록. 맞는 줄이 없으면 싣지 않는다. */
    fun withLines(linesOf: (String) -> List<Int>): RoastChipHints =
        RoastChipHints(values.map { hint -> hint.copy(lines = linesOf(hint.chipKey).take(MAX_LINES).ifEmpty { null }) })

    /** 기록 카드 [statCards]에 이미 찍힌 지표의 칩에 표시(on_stat_card)를 붙인 목록(19판). */
    fun withStatCards(statCards: StatCardHints): RoastChipHints =
        RoastChipHints(values.map { hint -> hint.copy(onStatCard = true.takeIf { statCards.covers(hint.chipKey, RoastChip(hint.label, hint.value)) }) })

    companion object {
        /** 칩마다 싣는 맞는 줄 번호 수 상한(입력 토큰 상한). */
        const val MAX_LINES = 12
    }
}
