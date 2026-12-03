package com.santacut.domain.dossier.model

/**
 * 한 사람에게서 읽을 수 있는 극값 후보 지표 목록. metrics.json 순서다.
 */
class MetricReadings(private val values: List<MetricReading>) {
    /**
     * 백분위가 50에서 가장 먼 순으로 [limit]개를 고른다. 같은 계열은 하나만, 거리가 같으면 metrics.json에서 앞선 지표다.
     * 값이 0인 지표는 '없음'이라 튀는 기록으로 보지 않고 뺀다.
     */
    fun extremes(limit: Int): MetricReadings = MetricReadings(
        values.filterNot(MetricReading::isZero).sortedByDescending(MetricReading::distance).distinctBy(MetricReading::family).take(limit),
    )

    /** [index]번째(0부터) 지표. 없으면 null이다. */
    fun at(index: Int): MetricReading? = values.getOrNull(index)

    fun toList(): List<MetricReading> = values.toList()

    fun find(key: String): MetricReading? = values.find { reading -> reading.key == key }

    /**
     * [keys] 지표 가운데 많은 쪽으로 백분위 [minPercentile] 이상인 것 중 가장 튀는 하나. 공유할 수 없거나 값이 0인 지표는 뺀다. 없으면 null이다.
     * 리캡 시간대 카드의 덧붙는 사실을 고를 때 쓴다.
     */
    fun mostOutlyingHigh(keys: Set<String>, minPercentile: Double): MetricReading? =
        values.filter { reading -> reading.key in keys && reading.isHigh() && reading.percentileRank() >= minPercentile }
            .filter(MetricReading::isShareable).filterNot(MetricReading::isZero).maxByOrNull(MetricReading::distance)

    /**
     * [eligible]을 만족하고 백분위가 50에서 [minDistance] 이상 떨어진 지표 중 가장 튀는 하나. 공유할 수 없거나 값이 0인 지표는 뺀다. 거리가 같으면 metrics.json에서 앞선 지표다.
     * 리캡 스타일 카드를 고를 때 쓴다.
     */
    fun mostOutlying(minDistance: Double, eligible: (MetricReading) -> Boolean): MetricReading? =
        values.filter { reading -> reading.distance() >= minDistance && eligible(reading) }
            .filter(MetricReading::isShareable).filterNot(MetricReading::isZero).maxByOrNull(MetricReading::distance)

    /** 놀림 문구를 쓸 수 있는 지표의 방향 key(높으면 key, 낮으면 key_low). 죄목 후보로 쓴다. */
    fun mockableDirectionKeys(): List<String> = values.filter(MetricReading::isMockable).map(MetricReading::directionKey)

    /** 모든 지표의 방향 key. */
    fun directionKeys(): List<String> = values.map(MetricReading::directionKey)

    /** 지표마다 극값 장을 하나씩 만든다. 장 번호는 1부터다. */
    fun toScenes(context: SceneContext): List<DossierScene> =
        values.mapIndexed { index, reading -> reading.scene(index + 1, context) }
}
