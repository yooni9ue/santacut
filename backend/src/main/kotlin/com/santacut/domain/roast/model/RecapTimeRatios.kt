package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.domain.dossier.model.DossierMetric

/**
 * 시간대 카드의 덧붙는 사실 후보 지표 key와 그 이름(recap/stats.json의 time_ratios, 예: night_ratio → 새벽 비율).
 * 이 지표들 가운데 가장 튀는 하나를 시간대 카드에 쓴다. JSON에서는 객체 하나로 읽는다.
 */
class RecapTimeRatios @JsonCreator(mode = JsonCreator.Mode.DELEGATING) constructor(
    private val values: Map<String, String>,
) {
    @JsonValue
    fun toMap(): Map<String, String> = values.toMap()

    /** 지표 [key]의 이름. 후보가 아니면 null이다. */
    fun labelOf(key: String): String? = values[key]

    fun keys(): Set<String> = values.keys.toSet()

    /** 엔진이 모르는 지표 key. */
    fun violations(): List<String> = values.keys.filter { key -> DossierMetric.ofKey(key) == null }.map { key -> "time_ratios.$key: 엔진이 모르는 지표다" }
}
