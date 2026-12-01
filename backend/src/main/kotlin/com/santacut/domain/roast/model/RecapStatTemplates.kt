package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.MetricReading

/**
 * 기록 카드 변형별 문구(recap/stats.json의 templates). key는 `<종류>.<변형>`이고, 스타일 카드는 `STYLE.<지표 방향 key>`라 문구가 있는 지표 방향만 스타일 카드가 된다.
 * JSON에서는 객체 하나로 읽는다.
 */
class RecapStatTemplates @JsonCreator(mode = JsonCreator.Mode.DELEGATING) constructor(
    private val values: Map<String, RecapStatTemplate>,
) {
    @JsonValue
    fun toMap(): Map<String, RecapStatTemplate> = values.toMap()

    fun find(key: String): RecapStatTemplate? = values[key]

    /** 지표 방향 key [directionKey]의 스타일 카드 문구가 있는지. */
    fun hasStyle(directionKey: String): Boolean = values.containsKey(STYLE_PREFIX + directionKey)

    /** 템플릿마다의 위반, 빠진 필수 key, 모르는 종류, 스타일 카드에 못 쓰는 지표, 서로 다른 변형에 겹친 혼잣말. */
    fun violations(): List<String> =
        values.flatMap { (key, template) -> template.violations("templates.$key") } +
            RecapStatKeys.REQUIRED.filterNot(values::containsKey).map { key -> "templates.$key: 꼭 있어야 하는 문구가 없다" } +
            values.keys.filterNot(::isKnownKind).map { key -> "templates.$key: 모르는 기록 종류다" } +
            values.keys.filter { key -> key.startsWith(STYLE_PREFIX) }.filterNot(::isStyleAllowed).map { key -> "templates.$key: 스타일 카드에 쓸 수 없는 지표다" } +
            values.values.flatMap { template -> template.asides.distinctTexts() }.groupBy { text -> text }.filterValues { same -> same.size > 1 }.keys
                .map { text -> "templates: 혼잣말이 여러 변형에 겹친다: $text" }

    private fun isKnownKind(key: String): Boolean = RecapStatKind.entries.any { kind -> key.startsWith(kind.name + SEPARATOR) }

    /** 엔진이 계산하는 지표이고, 그 방향을 공유 카드에 실을 수 있고, 다른 카드와 겹치거나 놀리면 안 되는 지표가 아니어야 한다. */
    private fun isStyleAllowed(key: String): Boolean {
        val directionKey = key.removePrefix(STYLE_PREFIX)
        val metricKey = directionKey.removeSuffix(MetricReading.LOW_SUFFIX)
        val metric = DossierMetric.ofKey(metricKey) ?: return false
        return metric.isCardSafe(directionKey == metricKey) && metricKey !in NEVER_STYLE
    }

    companion object {
        private const val SEPARATOR = "."
        const val STYLE_PREFIX = RecapStatKeys.STYLE_PREFIX

        /** 스타일 카드에 절대 쓰지 않는 지표. 삐 처리·답장·울음은 놀릴 거리가 아니고, 나머지는 숫자·시간대·날짜 카드와 겹친다. */
        private val NEVER_STYLE = setOf(
            DossierMetric.BLEEP_DENSITY.key, DossierMetric.REPLY_MEDIAN_MINUTES.key, DossierMetric.CRY_DENSITY.key, DossierMetric.MESSAGES_PER_DAY.key,
            DossierMetric.MESSAGE_COUNT.key, DossierMetric.ACTIVE_DAYS.key, DossierMetric.PEAK_HOUR.key,
        )
    }
}
