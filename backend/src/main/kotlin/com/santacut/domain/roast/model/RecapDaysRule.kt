package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.ChartKind
import com.santacut.domain.dossier.model.Counts
import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.Slots

/**
 * 날짜 기록 카드(DAYS). 말풍선이 [MIN_BUSIEST_MESSAGES]개 이상이고 가장 많이 보낸 날이 있으면 그날의 개수(날짜는 저장하지 않아 달만)와 내 평소 대비 배수를,
 * 아니면 출석한 날 수를 쓴다. 가장 많이 보낸 날의 문구는 그날 개수 구간마다 따로 두어, 하루 열몇 개인 날을 '개인 방송'이라 부르지 않게 한다.
 * 출석 카드는 많은 쪽일 때만 보통 사람과 견주고 적은 쪽은 비교를 비운다. 말풍선이 [MIN_MESSAGES]개 아래면 카드를 만들지 않는다.
 */
object RecapDaysRule {
    /** 출석 일수 지표(active_days)의 최소 메시지 수와 같다. */
    const val MIN_MESSAGES = 30

    /** 최다일 배수 지표(busiest_day_multiple)의 최소 메시지 수와 같다. */
    const val MIN_BUSIEST_MESSAGES = 300
    private const val MID_BUSIEST = 30
    private const val BIG_BUSIEST = 100
    private const val MID_ATTENDANCE = 60
    private const val HIGH_ATTENDANCE = 200

    /** 가장 많이 보낸 요일이 두 번째의 이 배수 이상일 때만 '주로 ○요일'이라 쓴다. */
    private const val WEEKDAY_LEAD = 1.1
    private const val PREFIX = "DAYS."
    private const val PIECES = "개"
    private const val DAYS = "일"
    private const val MONTHS = 12
    private const val WEEKDAYS = "월화수목금토일"

    fun draftsOf(context: RecapStatContext): RecapStatDrafts {
        if (context.messageCount() < MIN_MESSAGES) return RecapStatDrafts.EMPTY
        return RecapStatDrafts.of(busiestDraft(context), attendanceDraft(context))
    }

    private fun busiestDraft(context: RecapStatContext): RecapStatDraft? {
        val volume = context.stats.volume
        val day = volume.busiestDay?.takeIf { context.messageCount() >= MIN_BUSIEST_MESSAGES } ?: return null
        val slots = Slots.of(
            "room" to context.room(), "busiest" to DossierFormat.amount(day.count.toDouble(), PIECES), "month" to DossierFormat.month(day.month),
            "active" to DossierFormat.amount(volume.activeDays.toDouble(), DAYS),
        )
        return RecapStatDraft(
            RecapStatKind.DAYS, PREFIX + busiestVariant(day.count), DossierMetric.BUSIEST_DAY_MULTIPLE.key, slots,
            ChipNote.ofOwnMultiple(volume.busiestDayMultiple()), monthChart(context, day.month),
        )
    }

    private fun attendanceDraft(context: RecapStatContext): RecapStatDraft? {
        val activeDays = context.stats.volume.activeDays.takeIf { days -> days > 0 } ?: return null
        val slots = Slots.of(
            "room" to context.room(), "active" to DossierFormat.amount(activeDays.toDouble(), DAYS), "weekday" to topWeekday(context),
        )
        val comparison = context.highComparisonOf(context.reading(DossierMetric.ACTIVE_DAYS))
        val chart = context.stats.clock.busiestMonth?.let { month -> monthChart(context, month) }
        return RecapStatDraft(RecapStatKind.DAYS, PREFIX + attendanceVariant(activeDays), DossierMetric.ACTIVE_DAYS.key, slots, comparison, chart)
    }

    private fun busiestVariant(count: Int): String = when {
        count >= BIG_BUSIEST -> "busiest_big"
        count >= MID_BUSIEST -> "busiest_mid"
        else -> "busiest_small"
    }

    private fun attendanceVariant(days: Int): String = when {
        days >= HIGH_ATTENDANCE -> "attend_high"
        days >= MID_ATTENDANCE -> "attend_mid"
        else -> "attend_low"
    }

    /** 가장 많이 보낸 요일 글자. 두 번째와 [WEEKDAY_LEAD]배 넘게 벌어지지 않았거나 요일 칸이 모자라면(옛 집계) null이다. */
    private fun topWeekday(context: RecapStatContext): String? {
        val counts = Counts(context.stats.clock.weekday.toIntArray())
        if (counts.size() != WEEKDAYS.length || !counts.leadsBy(WEEKDAY_LEAD)) return null
        return counts.peakIndex()?.let { index -> WEEKDAYS[index].toString() }
    }

    /** 달 12칸 막대와 밝힐 달 [month](1~12). 칸이 모자라면(옛 집계) null이다. */
    private fun monthChart(context: RecapStatContext, month: Int): RecapStatChart? =
        context.stats.clock.monthly.takeIf { values -> values.size == MONTHS }?.let { values -> RecapStatChart(ChartKind.MONTHLY.type, values, month - 1) }
}
