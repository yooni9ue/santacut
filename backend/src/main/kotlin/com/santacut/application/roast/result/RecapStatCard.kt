package com.santacut.application.roast.result

import com.santacut.domain.roast.model.RecapStat
import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 기록 카드(STAT). 숫자 카드 다음, 근거 카드 앞에서 올해의 기록 한 가지(시간대, 입버릇, 날짜, 스타일)를 두 박자로 보인다.
 * 값은 모두 서버가 조서 집계로 만든 것이고 AI를 부르지 않는다([com.santacut.domain.roast.model.RecapStatBuilder]).
 *
 * @property stat 기록 종류(TIME, HABIT, DAYS, STYLE)
 * @property metricKey 카드가 말하는 지표 key
 * @property comparison 비교. 정직하게 말할 거리가 없으면 null이다.
 * @property secondaryLine 숫자가 든 사실 한 줄. 없으면 null이다.
 * @property chart 막대 그래프. 없는 종류면 null이다.
 * @property reveal 큰 값 연출 힌트(COUNT_UP, SLOT, FLIP)
 * @property secondaryMetricKey 덧붙는 사실이 말하는 다른 지표 key. 없으면 null이다.
 */
data class RecapStatCard(
    override val index: Int,
    val stat: String,
    val metricKey: String,
    val teaser: String,
    val bigValue: String,
    val caption: String,
    val comparison: String?,
    val secondaryLine: String?,
    val santaAside: String,
    val chart: RecapStatChartResult?,
    val reveal: String,
    val secondaryMetricKey: String? = null,
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.STAT

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.STAT, scoreText, top.rank, top.topPercent, top.cardLabel(), teaser = teaser, bigValue = bigValue,
        comparison = comparison, santaAside = santaAside, stat = stat, metricKey = metricKey, caption = caption, secondaryLine = secondaryLine,
    )

    companion object {
        fun of(stat: RecapStat): RecapStatCard = RecapStatCard(
            0, stat.kind.name, stat.metricKey, stat.teaser, stat.bigValue, stat.caption, stat.comparison, stat.secondaryLine, stat.santaAside,
            stat.chart?.let(RecapStatChartResult::from), stat.reveal().name, stat.secondaryMetricKey,
        )
    }
}
