package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.MetricReading
import com.santacut.domain.dossier.model.Slots

/**
 * 스타일 기록 카드(STYLE, 와일드카드). recap/stats.json에 `STYLE.<지표 방향 key>` 문구가 있는 지표 가운데, 다른 기록 카드가 쓰지 않았고
 * 백분위가 50에서 [MIN_DISTANCE] 이상 떨어진 것 중 가장 튀는 하나를 쓴다. 없으면 카드를 만들지 않는다.
 * 많은 쪽은 배수나 상위 비율로, 적은 쪽은 드문 정도("100명 중 5명꼴")로만 견준다.
 */
object RecapStyleRule {
    const val MIN_DISTANCE = 20.0
    private const val PIECES = "개"
    private const val CHARACTERS = "자"

    /** 다른 기록 카드가 이미 말한 지표 key [used]는 고르지 않는다. */
    fun draftsOf(context: RecapStatContext, templates: RecapStatTemplates, used: Set<String>): RecapStatDrafts {
        val reading = context.mostOutlying(MIN_DISTANCE) { candidate -> templates.hasStyle(candidate.directionKey()) && candidate.key !in used }
            ?: return RecapStatDrafts.EMPTY
        return RecapStatDrafts.of(
            RecapStatDraft(
                RecapStatKind.STYLE, RecapStatTemplates.STYLE_PREFIX + reading.directionKey(), reading.key, slotsOf(context, reading),
                context.comparisonOf(reading), null,
            ),
        )
    }

    private fun slotsOf(context: RecapStatContext, reading: MetricReading): Slots {
        val stats = context.stats
        val style = stats.style
        return Slots.of(
            "room" to context.room(), "value" to reading.formattedValue(), "chip" to reading.chipValue(), "burst" to style.burstMax.toString(),
            "burst_avg" to DossierFormat.decimal(style.burstAvg, PIECES), "avg" to DossierFormat.decimal(style.avgLength, CHARACTERS),
            "longest" to DossierFormat.amount(style.longestMessageLength.toDouble(), CHARACTERS),
            "kind" to DossierFormat.times(stats.words.kindWords.total()),
            "thanks" to stats.words.thanksCount?.let { count -> DossierFormat.amount(count.toDouble(), PIECES) },
            "emoji" to stats.emoji.top.top()?.emoji,
        )
    }
}
