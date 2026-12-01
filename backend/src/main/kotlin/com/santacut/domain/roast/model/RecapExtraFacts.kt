package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.Counts
import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.DossierStats

/**
 * 기록 카드에 싣지 않은 덧붙는 사실(출석 일수, 단골 요일, ㅋ·ㅎ 수, 최고 연타, 평균 말풍선 길이). 캐릭터 특징과 결론 요약 칸이
 * 기록 카드와 같은 사실을 되풀이하지 않도록 먼저 쓴다. 조서 집계 값을 그대로 찍고 AI를 부르지 않는다.
 */
object RecapExtraFacts {
    /** 단골 요일 사실의 key. 지표 사전에는 없고, 날짜 카드(출석 변형)의 덧붙는 사실이 같은 요일을 말한다. */
    const val TOP_WEEKDAY_KEY = "top_weekday"
    private const val WEEKDAY_LEAD = 1.1
    private const val WEEKDAYS = "월화수목금토일"
    private const val MIN_BURST = 3
    private const val DAYS = "일"
    private const val PIECES = "개"
    private const val LETTERS = "자"
    private const val WEEKDAY_SUFFIX = "요일"
    private const val ATTENDANCE = "출석"
    private const val FAVORITE_DAY = "단골 요일"
    private const val WEEKDAY_TRAIT_PREFIX = "주로 "
    private const val WEEKDAY_TRAIT_SUFFIX = " 출몰"
    private const val LAUGH = "올해 ㅋㅎ"
    private const val LAUGH_TRAIT_PREFIX = "ㅋㅎ "
    private const val BURST = "최고 연타"
    private const val BURST_SUFFIX = "연타"
    private const val BURST_TRAIT_PREFIX = "최고 "
    private const val AVERAGE = "평균 길이"
    private const val AVERAGE_TRAIT_PREFIX = "평균 "
    private const val SPACE = " "

    /** 집계 [stats]의 덧붙는 사실. 값이 없거나 0이면 뺀다. 순서가 곧 쓰는 순서다. */
    fun of(stats: DossierStats): List<RecapFact> = listOfNotNull(
        attendance(stats), weekday(stats), laugh(stats), burst(stats), average(stats),
    )

    private fun attendance(stats: DossierStats): RecapFact? = stats.volume.activeDays.takeIf { days -> days > 0 }?.let { days ->
        val value = DossierFormat.amount(days.toDouble(), DAYS)
        RecapFact(DossierMetric.ACTIVE_DAYS.key, ATTENDANCE, value, ATTENDANCE + SPACE + value)
    }

    private fun weekday(stats: DossierStats): RecapFact? {
        val counts = Counts(stats.clock.weekday.toIntArray())
        if (counts.size() != WEEKDAYS.length || !counts.leadsBy(WEEKDAY_LEAD)) return null
        val day = counts.peakIndex()?.let { index -> WEEKDAYS[index].toString() } ?: return null
        return RecapFact(TOP_WEEKDAY_KEY, FAVORITE_DAY, day + WEEKDAY_SUFFIX, WEEKDAY_TRAIT_PREFIX + day + WEEKDAY_SUFFIX + WEEKDAY_TRAIT_SUFFIX)
    }

    private fun laugh(stats: DossierStats): RecapFact? = stats.laugh.laughCount.takeIf { count -> count > 0 }?.let { count ->
        val value = DossierFormat.amount(count.toDouble(), PIECES)
        RecapFact(DossierMetric.LAUGH_DENSITY.key, LAUGH, value, LAUGH_TRAIT_PREFIX + value)
    }

    private fun burst(stats: DossierStats): RecapFact? = stats.style.burstMax.takeIf { count -> count >= MIN_BURST }?.let { count ->
        val value = count.toString() + BURST_SUFFIX
        RecapFact(DossierMetric.BURST_MAX.key, BURST, value, BURST_TRAIT_PREFIX + value)
    }

    private fun average(stats: DossierStats): RecapFact? = stats.style.avgLength.takeIf { length -> length > 0 }?.let { length ->
        val value = DossierFormat.decimal(length, LETTERS)
        RecapFact(DossierMetric.AVG_LENGTH.key, AVERAGE, value, AVERAGE_TRAIT_PREFIX + value)
    }
}
