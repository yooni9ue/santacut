package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 심판 덱 7번 활동 카드. 본인 말풍선의 달별·시간대별 수(조서 집계)와 가장 바빴던 달이다.
 *
 * @property bigValue 큰 값(가장 바빴던 달, 예: 3월)
 * @property bigLabel 큰 값 설명(가장 바빴던 달 · 132개)
 * @property months 1~12월 수
 * @property hours 0~23시 수
 */
data class RecapActivityCard(
    override val index: Int,
    val bigValue: String,
    val bigLabel: String,
    val months: List<RecapMonthCount>,
    val hours: List<RecapHourCount>,
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.ACTIVITY

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.ACTIVITY, scoreText, top.rank, null, top.judgmentLabel(), title = bigValue, bigValue = bigValue, details = listOf(bigLabel),
        months = months.map(RecapMonthCount::toDeck), hours = hours.map(RecapHourCount::toDeck),
    )
}
