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
 */
object RecapStyleRule {
    const val MIN_DISTANCE = 20.0
    private const val PIECES = "개"
    private const val CHARACTERS = "자"

    /** 적은 쪽을 드문 정도로 견주지 않는 지표. 말풍선 수에 끌려가는 값이다. */
    private val NO_LOW_COMPARISON = setOf(DossierMetric.LONGEST_MESSAGE_LENGTH.key)

    /** 다른 기록 카드가 이미 말한 지표 key [used]는 고르지 않는다. */
    fun draftsOf(context: RecapStatContext, templates: RecapStatTemplates, used: Set<String>): RecapStatDrafts {
        val reading = context.mostOutlying(MIN_DISTANCE) { candidate -> templates.hasStyle(candidate.directionKey()) && candidate.key !in used }
            ?: return RecapStatDrafts.EMPTY
        return RecapStatDrafts.of(
            RecapStatDraft(
                RecapStatKind.STYLE, RecapStatTemplates.STYLE_PREFIX + reading.directionKey(), reading.key, slotsOf(context, reading),
                comparisonOf(context, reading), null,
            ),
        )
    }

    private fun comparisonOf(context: RecapStatContext, reading: MetricReading): String? =
        if (!reading.isHigh() && reading.key in NO_LOW_COMPARISON) null else context.comparisonOf(reading)

    private fun slotsOf(context: RecapStatContext, reading: MetricReading): Slots {
        val stats = context.stats
        val style = stats.style
        return Slots.of(
            RecapSlot.ROOM to context.room(), RecapSlot.CROWD to context.crowd(), RecapSlot.VALUE to reading.formattedValue(),
            RecapSlot.CHIP to reading.chipValue(), RecapSlot.BURST to style.burstMax.toString(), RecapSlot.BURST_AVG to DossierFormat.decimal(style.burstAvg, PIECES),
            RecapSlot.AVG to DossierFormat.decimal(style.avgLength, CHARACTERS),
            RecapSlot.LONGEST to DossierFormat.amount(style.longestMessageLength.toDouble(), CHARACTERS),
            RecapSlot.KIND to DossierFormat.times(stats.words.kindWords.total()),
            RecapSlot.THANKS to stats.words.thanksCount?.takeIf { count -> count > 0 }?.let { count -> DossierFormat.amount(count.toDouble(), PIECES) },
            RecapSlot.EMOJI to stats.emoji.top.top()?.emoji,
        )
    }
}
