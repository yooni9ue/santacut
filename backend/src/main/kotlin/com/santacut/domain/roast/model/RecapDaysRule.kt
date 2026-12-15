package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.ChartKind
import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.Slots

/**
 * 날짜 기록 카드(DAYS). 말풍선이 [MIN_BUSIEST_MESSAGES]개 이상이고 가장 많이 보낸 날이 있으면 그날의 개수(날짜는 저장하지 않아 달만)와 내 평소 대비 배수를,
 * 아니면 출석한 날 수를 쓴다. 가장 많이 보낸 날의 문구는 그날 개수 구간마다 따로 두어, 하루 열몇 개인 날을 '개인 방송'이라 부르지 않게 한다.
 * 출석 카드는 많은 쪽일 때만 보통 사람과 견주고 적은 쪽은 비교를 비운다. 덧붙는 사실은 단골 요일이고, 단골 요일이 없으면 가장 많이 보낸 달과 그 달 개수다
 * (15차: 출석 30일 카드가 비교도 덧붙는 사실도 없이 나갔다). 말풍선이 [MIN_MESSAGES]개 아래면 카드를 만들지 않는다.
 */
object RecapDaysRule {
    /** 출석 일수 지표(active_days)의 최소 메시지 수와 같다. */
    const val MIN_MESSAGES = 30

    /** 최다일 배수 지표(busiest_day_multiple)의 최소 메시지 수와 같다. */
    const val MIN_BUSIEST_MESSAGES = 300
    private const val MID_BUSIEST = 30
    private const val BIG_BUSIEST = 100
    private const val MID_ATTENDANCE = 60
    private const val HIGH_ATTENDANCE = 300

    private const val PIECES = "개"
    private const val DAYS = "일"
    private const val MONTHS = 12

    fun draftsOf(context: RecapStatContext): RecapStatDrafts {
        if (context.messageCount() < MIN_MESSAGES) return RecapStatDrafts.EMPTY
        return RecapStatDrafts.of(busiestDraft(context), attendanceDraft(context))
    }

    private fun busiestDraft(context: RecapStatContext): RecapStatDraft? {
        val volume = context.stats.volume
        val day = volume.busiestDay?.takeIf { context.messageCount() >= MIN_BUSIEST_MESSAGES } ?: return null
        val slots = Slots.of(
            RecapSlot.ROOM to context.room(), RecapSlot.CROWD to context.crowd(), RecapSlot.BUSIEST to DossierFormat.amount(day.count.toDouble(), PIECES),
            RecapSlot.MONTH to DossierFormat.month(day.month), RecapSlot.BUSIEST_DATE to day.dateLabel(), RecapSlot.ACTIVE to DossierFormat.amount(volume.activeDays.toDouble(), DAYS),
        )
        return RecapStatDraft(
            RecapStatKind.DAYS, busiestKeyOf(day.count), DossierMetric.BUSIEST_DAY_MULTIPLE.key, slots,
            ChipNote.ofOwnMultiple(volume.busiestDayMultiple()), monthChart(context, day.month),
        )
    }

    private fun attendanceDraft(context: RecapStatContext): RecapStatDraft? {
        val activeDays = context.stats.volume.activeDays.takeIf { days -> days > 0 } ?: return null
        val busyMonth = context.stats.clock.busiestMonth
        val busyMonthCount = busyMonth?.let { month -> context.stats.clock.monthly.getOrNull(month - 1) }?.takeIf { count -> count > 0 }
        val slots = Slots.of(
            RecapSlot.ROOM to context.room(), RecapSlot.CROWD to context.crowd(), RecapSlot.ACTIVE to DossierFormat.amount(activeDays.toDouble(), DAYS),
            RecapSlot.WEEKDAY to context.stats.clock.topWeekday(),
            RecapSlot.BUSY_MONTH to busyMonthCount?.let { busyMonth?.let(DossierFormat::month) },
            RecapSlot.BUSY_MONTH_COUNT to busyMonthCount?.let { count -> DossierFormat.amount(count.toDouble(), PIECES) },
        )
        val chart = context.stats.clock.busiestMonth?.let { month -> monthChart(context, month) }
        // 출석 일수는 손으로 정한 기준 분포와만 견줄 수 있어 비교를 싣지 않는다(2026-12-10 오너 규칙: 검증하지 않은 비교 집단 금지).
        return RecapStatDraft(RecapStatKind.DAYS, attendanceKeyOf(activeDays), DossierMetric.ACTIVE_DAYS.key, slots, null, chart)
    }

    private fun busiestKeyOf(count: Int): String = when {
        count >= BIG_BUSIEST -> RecapStatKeys.DAYS_BUSIEST_BIG
        count >= MID_BUSIEST -> RecapStatKeys.DAYS_BUSIEST_MID
        else -> RecapStatKeys.DAYS_BUSIEST_SMALL
    }

    private fun attendanceKeyOf(days: Int): String = when {
        days >= HIGH_ATTENDANCE -> RecapStatKeys.DAYS_ATTEND_HIGH
        days >= MID_ATTENDANCE -> RecapStatKeys.DAYS_ATTEND_MID
        else -> RecapStatKeys.DAYS_ATTEND_LOW
    }

    /** 달 12칸 막대와 밝힐 달 [month](1~12). 칸이 모자라면(옛 집계) null이다. */
    private fun monthChart(context: RecapStatContext, month: Int): RecapStatChart? =
        context.stats.clock.monthly.takeIf { values -> values.size == MONTHS }?.let { values -> RecapStatChart(ChartKind.MONTHLY.type, values, month - 1) }
}
