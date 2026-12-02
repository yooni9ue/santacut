package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.ChartKind
import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.MetricReading
import com.santacut.domain.dossier.model.Slots

/**
 * 시간대 기록 카드(TIME). 가장 많이 보낸 시를 큰 값으로, 그 시가 든 때의 문구를 쓴다. 때는 큰 값의 시간대 이름([DossierFormat.hour])과 맞춘다:
 * 0시는 밤, 1~5시는 새벽, 6~8시는 아침, 9~11시는 오전, 12~13시는 점심, 14~17시는 오후, 18~20시는 저녁, 21~23시는 밤이다.
 * 덧붙는 사실은 새벽·아침·낮 시간·주말 비율 가운데 많은 쪽으로 가장 튀는 하나와 그 비교(방 집계가 있으면 같은 방과, [RecapStatContext.ratioComparisonOf])를
 * 한 줄에 함께 쓰고([RecapStat.secondaryMetricKey]), 없으면 그 시에 보낸 개수와 전체에서 그 시가 차지하는 몫(15차: '낮 12시에만 46개, 전체의 37%')이다.
 * 비교를 덧붙는 사실 안에 두어 비교가 어느 숫자를 견준 것인지 헷갈리지 않게 하고, 카드의 비교 칸은 비운다(시각에는 배수가 없다).
 * 말풍선이 [MIN_MESSAGES]개 아래거나 가장 많이 보낸 시가 없거나 0~23시 밖이면(깨진 집계) 카드를 만들지 않는다.
 */
object RecapTimeRule {
    /**
     * 시간대 카드를 만드는 최소 말풍선 수. 최다 시각 지표(peak_hour, 기준 분포와 견주는 칩)의 최소 메시지 수(200)보다 낮다:
     * 카드는 본인 분포의 가장 많은 시와 그 몫만 찍어 기준 분포가 필요 없다. 15차 판정: 말풍선 113~117개인 덱에서 '낮 12시 37%' 같은 가장 좋은 사실이 빠졌다.
     */
    const val MIN_MESSAGES = 100

    /** 비율 지표가 이 백분위 이상일 때만 덧붙는 사실로 쓴다. */
    private const val NOTABLE_PERCENTILE = 70.0
    private const val HOUR_BAND_SUFFIX = "대"
    private const val PIECES = "개"
    private const val PERCENT = 100.0
    private const val HOURS = 24
    private const val MIDNIGHT = 0
    private const val DAWN_END = 6
    private const val EARLY_END = 9
    private const val MORNING_END = 12
    private const val LUNCH_END = 14
    private const val AFTERNOON_END = 18
    private const val EVENING_END = 21

    fun draftsOf(context: RecapStatContext, ratios: RecapTimeRatios): RecapStatDrafts {
        val hour = context.stats.clock.peakHour
        if (hour == null || hour !in 0 until HOURS || context.messageCount() < MIN_MESSAGES) return RecapStatDrafts.EMPTY
        val hourly = context.stats.clock.hourly
        val chart = hourly.takeIf { values -> values.size == HOURS }?.let { values -> RecapStatChart(ChartKind.HOURLY.type, values, hour) }
        val ratio = context.mostOutlyingHigh(ratios.keys(), NOTABLE_PERCENTILE)
        return RecapStatDrafts.of(
            RecapStatDraft(
                RecapStatKind.TIME, daypartKeyOf(hour), DossierMetric.PEAK_HOUR.key, slotsOf(context, ratios, hour, ratio), null, chart, ratio?.key,
            ),
        )
    }

    /** 시 [hour]의 표시. 조서의 시간대 이름에서 '대'를 뗀다(새벽 2시, 밤 11시, 밤 12시). */
    fun hourLabel(hour: Int): String = DossierFormat.hour(hour).removeSuffix(HOUR_BAND_SUFFIX)

    private fun slotsOf(context: RecapStatContext, ratios: RecapTimeRatios, hour: Int, ratio: MetricReading?): Slots {
        val peakCount = context.stats.clock.hourly.getOrNull(hour)?.let { count -> DossierFormat.amount(count.toDouble(), PIECES) }
        val peakShare = context.stats.clock.peakHourShare()?.let { share -> DossierFormat.percent(share * PERCENT) }
        return Slots.of(
            RecapSlot.ROOM to context.room(), RecapSlot.CROWD to context.crowd(), RecapSlot.HOUR to hourLabel(hour), RecapSlot.PEAK_COUNT to peakCount,
            RecapSlot.PEAK_SHARE to peakShare,
            RecapSlot.RATIO_LABEL to ratio?.let { found -> ratios.labelOf(found.key) }, RecapSlot.RATIO_VALUE to ratio?.formattedValue(),
            RecapSlot.RATIO_NOTE to context.ratioComparisonOf(ratio),
        )
    }

    private fun daypartKeyOf(hour: Int): String = when {
        hour == MIDNIGHT -> RecapStatKeys.TIME_NIGHT
        hour < DAWN_END -> RecapStatKeys.TIME_DAWN
        hour < EARLY_END -> RecapStatKeys.TIME_EARLY
        hour < MORNING_END -> RecapStatKeys.TIME_MORNING
        hour < LUNCH_END -> RecapStatKeys.TIME_LUNCH
        hour < AFTERNOON_END -> RecapStatKeys.TIME_AFTERNOON
        hour < EVENING_END -> RecapStatKeys.TIME_EVENING
        else -> RecapStatKeys.TIME_NIGHT
    }
}
