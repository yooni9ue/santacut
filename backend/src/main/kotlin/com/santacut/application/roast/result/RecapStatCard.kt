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
 * @property details 보조 사실 줄(16차, 많아야 세 줄, 예: 제일 바쁜 달 8월 · 40개). 덱에서 한 사실은 두 장을 넘지 않는다([com.santacut.domain.roast.model.RecapDetails]).
 * @property ranking 입버릇 카드의 TOP 5 순위 줄(16차). 다른 카드나 입버릇이 모자라면 비었다.
 */
data class RecapStatCard(
    override val index: Int,
    val stat: String,
    val metricKey: String,
    val teaser: String,
    val bigValue: String,
    val caption: String?,
    val comparison: String?,
    val secondaryLine: String?,
    val santaAside: String,
    val chart: RecapStatChartResult?,
    val reveal: String,
    val secondaryMetricKey: String? = null,
    val details: List<String> = emptyList(),
    val ranking: List<String> = emptyList(),
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.STAT

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.STAT, scoreText, top.rank, top.topPercent, top.cardLabel(), teaser = teaser, bigValue = bigValue,
        comparison = comparison, santaAside = santaAside, stat = stat, metricKey = metricKey, caption = caption, secondaryLine = secondaryLine,
        details = details.ifEmpty { null }, ranking = ranking.ifEmpty { null },
    )

    companion object {
        /** 기록 [stat]과 보조 사실 줄 [details]로 만든다. */
        fun of(stat: RecapStat, details: List<String> = emptyList()): RecapStatCard = RecapStatCard(
            0, stat.kind.name, stat.metricKey, stat.teaser, stat.bigValue, stat.caption, stat.comparison, stat.secondaryLine, stat.santaAside,
            stat.chart?.let(RecapStatChartResult::from), stat.reveal().name, stat.secondaryMetricKey, details, stat.ranking,
        )
    }
}
