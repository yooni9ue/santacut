package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.DossierStats

/**
 * 기록 카드에 싣지 않은 덧붙는 사실(ㅋ·ㅎ 수, 많이 친 입버릇, 가장 많이 보낸 시의 몫, 출석 일수, 단골 요일, 최고 연타, 평균 말풍선 길이). 캐릭터 특징과 결론 요약 칸·대표 칩이
 * 기록 카드와 같은 사실을 되풀이하지 않도록 먼저 쓴다(15차 판정이 짚은 순서: ㅋㅎ 합계, 안 쓴 입버릇('보고싶' 23번), 가장 많이 보낸 시의 몫).
 * 조서 집계 값을 그대로 찍고 AI를 부르지 않는다.
 */
object RecapExtraFacts {
    /** 단골 요일 사실의 key. 지표 사전에는 없고, 날짜 카드(출석 변형)의 덧붙는 사실이 같은 요일을 말한다. */
    const val TOP_WEEKDAY_KEY = "top_weekday"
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
    private const val PHRASE_LABEL = "입버릇"
    private const val QUOTE = "'"
    private const val PEAK_LABEL = "출몰"
    private const val PERCENT = 100.0

    /** 입버릇 사실로 쓰는 최소 횟수. 몇 번 안 친 말은 특징이 아니다. */
    private const val MIN_PHRASE_COUNT = 5

    /** 입버릇 사실은 많이 친 순으로 이만큼까지 싣는다. */
    private const val MAX_PHRASES = 2

    /** 가장 많이 보낸 한 시간에 몰린 몫이 이 이상일 때만 사실로 쓴다. 고르게 퍼진 사람의 '밤 10시 9%'는 특징이 아니다. */
    private const val MIN_PEAK_SHARE = 0.15

    /**
     * 집계 [stats]의 덧붙는 사실. 값이 없거나 0이면 뺀다. 순서가 곧 쓰는 순서다.
     * 입버릇은 큰 값에 내세우지 않는 말 [unheadlined](recap/stats.json의 habit_unheadlined)을 빼고 고른다.
     */
    fun of(stats: DossierStats, unheadlined: Set<String> = emptySet()): List<RecapFact> =
        listOfNotNull(laugh(stats)) + phrases(stats, unheadlined) +
            listOfNotNull(peakShare(stats), attendance(stats), weekday(stats), burst(stats), average(stats))

    /** 많이 친 입버릇(본인이 실제로 친 꼴과 그 횟수). 요약 칸 값·특징 글자 수 상한을 넘으면 뺀다. */
    private fun phrases(stats: DossierStats, unheadlined: Set<String>): List<RecapFact> = stats.words.phrasesFrequent.byShownCount().toList()
        .filter { tally -> tally.key !in unheadlined && tally.shownCount() >= MIN_PHRASE_COUNT }
        .map { tally ->
            val value = QUOTE + tally.shownPhrase() + QUOTE + SPACE + DossierFormat.times(tally.shownCount())
            RecapFact(PhraseFactSpec.KEY_PREFIX + tally.key, PHRASE_LABEL, value, value)
        }
        .filter { fact -> fact.value.length <= RecapStat.MAX_BIG_VALUE_LENGTH }
        .take(MAX_PHRASES)

    /**
     * 가장 많이 보낸 시와 그 시에 몰린 몫(예: 낮 12시 37%). 몫이 [MIN_PEAK_SHARE]보다 작거나 말풍선이 시간대 카드 하한([RecapTimeRule.MIN_MESSAGES])보다 적으면 뺀다.
     * 몇십 개뿐이면 한 시간에 몰린 몫이 우연에 기댄다(15차 리뷰).
     */
    private fun peakShare(stats: DossierStats): RecapFact? {
        if (stats.messageCount() < RecapTimeRule.MIN_MESSAGES) return null
        val hour = stats.clock.peakHour ?: return null
        val share = stats.clock.peakHourShare()?.takeIf { value -> value >= MIN_PEAK_SHARE } ?: return null
        val value = RecapTimeRule.hourLabel(hour) + SPACE + DossierFormat.percent(share * PERCENT)
        return RecapFact(DossierMetric.PEAK_HOUR.key, PEAK_LABEL, value, value).takeIf { fact -> fact.value.length <= RecapStat.MAX_BIG_VALUE_LENGTH }
    }

    private fun attendance(stats: DossierStats): RecapFact? = stats.volume.activeDays.takeIf { days -> days > 0 }?.let { days ->
        val value = DossierFormat.amount(days.toDouble(), DAYS)
        RecapFact(DossierMetric.ACTIVE_DAYS.key, ATTENDANCE, value, ATTENDANCE + SPACE + value)
    }

    /** 단골 요일. 기록 카드와 같은 규칙([com.santacut.domain.dossier.model.ClockStats.topWeekday], 두 번째 요일의 1.3배 이상)이다. */
    private fun weekday(stats: DossierStats): RecapFact? {
        val day = stats.clock.topWeekday() ?: return null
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
