package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.MetricReading
import com.santacut.domain.dossier.model.Slots

/**
 * 스타일 기록 카드(STYLE, 와일드카드). recap/stats.json에 `STYLE.<지표 방향 key>` 문구가 있는 지표 가운데, 다른 기록 카드가 쓰지 않았고
 * 백분위가 50에서 [MIN_DISTANCE] 이상 떨어진 것 중 가장 튀는 하나를 쓴다. 없으면 카드를 만들지 않는다.
 * 많은 쪽은 배수나 상위 비율로, 적은 쪽은 드문 정도("100명 중 5명꼴")로만 견준다. 다만 가장 긴 말풍선이 짧은 쪽은 말풍선 수가 적을수록 저절로 짧아져,
 * 드문 정도로 말하면 말수가 적다는 말이 되므로 비교를 싣지 않는다([NO_LOW_COMPARISON]).
 * 가장 긴 말풍선 카드는 누구 덱에나 맞는 카드라 많은 쪽으로 크게 튈 때(백분위 [LONGEST_MIN_PERCENTILE] 이상)만 낸다(17차).
 * 두 번째 스타일 카드는 첫 카드와 같은 계열(길이: 평균·최장·짧은 말 비율)을 고르지 않는다([familyKeysOf], 17차: 최장 40자 카드와 평균 17.1자 카드가 같은 말을 뒤집어 했다).
 */
object RecapStyleRule {
    const val MIN_DISTANCE = 20.0

    /** 가장 긴 말풍선 카드를 내는 백분위 하한. */
    private const val LONGEST_MIN_PERCENTILE = 85.0
    private const val PIECES = "개"
    private const val CHARACTERS = "자"

    /** 적은 쪽을 드문 정도로 견주지 않는 지표. 말풍선 수에 끌려가는 값이다. */
    private val NO_LOW_COMPARISON = setOf(DossierMetric.LONGEST_MESSAGE_LENGTH.key)

    /** 다른 기록 카드가 이미 말한 지표 key [used]는 고르지 않는다. */
    fun draftsOf(context: RecapStatContext, templates: RecapStatTemplates, used: Set<String>): RecapStatDrafts {
        val reading = context.mostOutlying(MIN_DISTANCE) { candidate ->
            templates.hasStyle(candidate.directionKey()) && candidate.key !in used && standsOut(candidate)
        } ?: return RecapStatDrafts.EMPTY
        return RecapStatDrafts.of(
            RecapStatDraft(
                RecapStatKind.STYLE, RecapStatTemplates.STYLE_PREFIX + reading.directionKey(), reading.key, slotsOf(context, reading, used),
                comparisonOf(context, reading), null,
            ),
        )
    }

    /** [key] 지표와 같은 계열의 지표 key. 계열이 없으면 [key] 하나다. 두 번째 스타일 카드가 같은 계열을 고르지 않게 한다. */
    fun familyKeysOf(key: String): Set<String> {
        val family = DossierMetric.ofKey(key)?.family ?: return setOf(key)
        return DossierMetric.entries.filter { metric -> metric.family == family }.map(DossierMetric::key).toSet()
    }

    /** 가장 긴 말풍선은 많은 쪽으로 크게 튈 때만 카드로 낸다. 다른 지표는 그대로 받는다. */
    private fun standsOut(reading: MetricReading): Boolean =
        reading.key != DossierMetric.LONGEST_MESSAGE_LENGTH.key || reading.percentileRank() >= LONGEST_MIN_PERCENTILE

    private fun comparisonOf(context: RecapStatContext, reading: MetricReading): String? =
        if (!reading.isHigh() && reading.key in NO_LOW_COMPARISON) null else context.comparisonOf(reading)

    /** 고맙다는 말풍선 수는 입버릇 카드가 같은 말을 이미 보여 줬으면([used]에 [RecapDetailFacts.THANKS_KEY]) 비워 다른 셈으로 다시 싣지 않는다(18차). */
    private fun slotsOf(context: RecapStatContext, reading: MetricReading, used: Set<String>): Slots {
        val stats = context.stats
        val style = stats.style
        return Slots.of(
            RecapSlot.ROOM to context.room(), RecapSlot.CROWD to context.crowd(), RecapSlot.VALUE to reading.formattedValue(),
            RecapSlot.CHIP to reading.chipValue(), RecapSlot.BURST to style.burstMax.toString(), RecapSlot.BURST_AVG to DossierFormat.decimal(style.burstAvg, PIECES),
            RecapSlot.AVG to DossierFormat.decimal(style.avgLength, CHARACTERS),
            RecapSlot.LONGEST to DossierFormat.amount(style.longestMessageLength.toDouble(), CHARACTERS),
            RecapSlot.KIND to DossierFormat.times(stats.words.kindWords.total()),
            RecapSlot.THANKS to stats.words.thanksCount?.takeIf { count -> count > 0 && RecapDetailFacts.THANKS_KEY !in used }?.let { count -> DossierFormat.amount(count.toDouble(), PIECES) },
            RecapSlot.EMOJI to stats.emoji.top.top()?.emoji,
        )
    }
}
