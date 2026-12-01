package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.ChartKind
import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.Slots

/**
 * 시간대 기록 카드(TIME). 가장 많이 보낸 시를 큰 값으로, 그 시가 든 때(새벽, 아침, 점심 등)의 문구를 쓴다.
 * 덧붙는 사실은 새벽·아침·낮 시간·주말 비율 가운데 많은 쪽으로 가장 튀는 하나와 그 비교를 한 줄에 함께 쓰고, 없으면 그 시에 보낸 개수다.
 * 비교를 덧붙는 사실 안에 두어 비교가 어느 숫자를 견준 것인지 헷갈리지 않게 하고, 카드의 비교 칸은 비운다(시각에는 배수가 없다).
 * 말풍선이 [MIN_MESSAGES]개 아래거나 가장 많이 보낸 시가 없으면 카드를 만들지 않는다.
 */
object RecapTimeRule {
    /** 최다 시각 지표(peak_hour)의 최소 메시지 수와 같다. */
    const val MIN_MESSAGES = 200

    /** 비율 지표가 이 백분위 이상일 때만 덧붙는 사실로 쓴다. */
    private const val NOTABLE_PERCENTILE = 70.0
    private const val PREFIX = "TIME."
    private const val HOUR_BAND_SUFFIX = "대"
    private const val PIECES = "개"
    private const val HOURS = 24
    private const val DAWN_END = 5
    private const val EARLY_END = 9
    private const val MORNING_END = 12
    private const val LUNCH_END = 14
    private const val AFTERNOON_END = 18
    private const val EVENING_END = 21

    fun draftsOf(context: RecapStatContext, ratios: RecapTimeRatios): RecapStatDrafts {
        val hour = context.stats.clock.peakHour
        if (hour == null || context.messageCount() < MIN_MESSAGES) return RecapStatDrafts.EMPTY
        val hourly = context.stats.clock.hourly
        val chart = hourly.takeIf { values -> values.size == HOURS }?.let { values -> RecapStatChart(ChartKind.HOURLY.type, values, hour) }
        return RecapStatDrafts.of(
            RecapStatDraft(RecapStatKind.TIME, PREFIX + daypartOf(hour), DossierMetric.PEAK_HOUR.key, slotsOf(context, ratios, hour), null, chart),
        )
    }

    /** 시 [hour]의 표시. 조서의 시간대 이름에서 '대'를 뗀다(새벽 2시, 밤 11시, 밤 12시). */
    fun hourLabel(hour: Int): String = DossierFormat.hour(hour).removeSuffix(HOUR_BAND_SUFFIX)

    private fun slotsOf(context: RecapStatContext, ratios: RecapTimeRatios, hour: Int): Slots {
        val ratio = context.mostOutlyingHigh(ratios.keys(), NOTABLE_PERCENTILE)
        val peakCount = context.stats.clock.hourly.getOrNull(hour)?.let { count -> DossierFormat.amount(count.toDouble(), PIECES) }
        return Slots.of(
            "room" to context.room(), "hour" to hourLabel(hour), "peak_count" to peakCount,
            "ratio_label" to ratio?.let { found -> ratios.labelOf(found.key) }, "ratio_value" to ratio?.formattedValue(),
            "ratio_note" to context.highComparisonOf(ratio),
        )
    }

    private fun daypartOf(hour: Int): String = when {
        hour < DAWN_END -> "dawn"
        hour < EARLY_END -> "early"
        hour < MORNING_END -> "morning"
        hour < LUNCH_END -> "lunch"
        hour < AFTERNOON_END -> "afternoon"
        hour < EVENING_END -> "evening"
        else -> "night"
    }
}
