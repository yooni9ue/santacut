package com.santacut.domain.roast.model

/**
 * 한 사람의 리캡 기록 카드 목록. 순서는 종류 선언 순서(시간대, 입버릇, 날짜, 스타일)다.
 */
class RecapStats(private val values: List<RecapStat>) {
    /** 많아야 [limit]장. 자리가 모자라면 종류 우선순위([RecapStatKind.priority])가 앞선 것부터 남기고, 남긴 것은 다시 덱 순서로 둔다. */
    fun limitedTo(limit: Int): RecapStats =
        RecapStats(values.sortedBy { stat -> stat.kind.priority }.take(limit.coerceAtLeast(0)).sortedBy { stat -> stat.kind.ordinal })

    fun toList(): List<RecapStat> = values.toList()

    /** 덱에 실을 수 있는 카드만([RecapStat.isShowable]). 큰 값이나 설명할 줄이 빈 카드는 뺀다. */
    fun showable(): RecapStats = RecapStats(values.filter(RecapStat::isShowable))

    /** [shown]에 없는 카드(자리가 모자라 덱에 싣지 못한 카드). 스타일 카드는 두 장일 수 있어 지표 key로 가른다. */
    fun except(shown: RecapStats): RecapStats = RecapStats(values.filterNot { stat -> stat.metricKey in shown.values.map(RecapStat::metricKey) })

    /** 카드들이 이미 보여 주는 지표 key([RecapStat.coveredKeys]). */
    fun coveredKeys(): Set<String> = values.flatMap(RecapStat::coveredKeys).toSet()

    fun facts(): List<RecapFact> = values.map(RecapStat::fact)

    fun size(): Int = values.size

    /** 카드가 말하는 지표 key(덧붙는 사실의 지표 포함). 한 key는 카드 한 장에만 나온다. */
    fun metricKeys(): List<String> = values.flatMap { stat -> listOfNotNull(stat.metricKey, stat.secondaryMetricKey) }

    companion object {
        val EMPTY = RecapStats(emptyList())
    }
}
