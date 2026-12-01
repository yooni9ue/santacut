package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.MetricReading
import com.santacut.domain.dossier.model.MetricReadings
import com.santacut.domain.dossier.model.PhraseEntries
import com.santacut.domain.dossier.model.PhraseTally

/**
 * 기록 카드 규칙이 함께 보는 한 사람의 값. 조서 집계 [stats](입버릇은 지금 사전으로 다시 읽은 것), 그 지표 읽기 [readings], 입버릇 사전 [phrases],
 * 카드 큰 값에 내세우지 않는 입버릇 key [unheadlined](recap/stats.json의 habit_unheadlined, '짜증'·'노답' 같은 말), 대화 종류 [groupChat]이다.
 * 대화 종류는 여럿이면 true, 둘이면 false, 모르면 null이고 여럿으로 본다. 둘이면 단톡 대신 갠톡이라 쓰고, 여럿이 있어야 맞는 문구([RecapSlot.CROWD])를 고르지 않는다.
 * 비교는 방 집계([DossierStats.room])가 있으면 같은 방 사람들과, 없으면 보통 사람과 견준다([ChipNote]).
 */
class RecapStatContext(
    val stats: DossierStats,
    private val readings: MetricReadings,
    private val phrases: PhraseEntries,
    private val unheadlined: Set<String>,
    private val groupChat: Boolean?,
) {
    fun messageCount(): Int = stats.messageCount()

    /** 방 이름 자리 낱말(단톡, 갠톡). */
    fun room(): String = if (groupChat == false) PAIR_ROOM else GROUP_ROOM

    /** 여럿이 있는 대화에서만 빈 글이다. 둘이면 null이라 [RecapSlot.CROWD]를 단 문구를 고르지 않는다. */
    fun crowd(): String? = if (groupChat == false) null else CROWD_MARK

    /** 입버릇 [tally]를 카드에 내세워도 되는지. 화나거나 남을 깎아내리는 말('짜증', '노답')은 내세우지 않는다. '빨리', '귀찮아'는 내세운다. */
    fun canHeadline(tally: PhraseTally): Boolean = tally.key !in unheadlined

    fun reading(metric: DossierMetric): MetricReading? = readings.find(metric.key)

    /** [keys] 지표 가운데 많은 쪽으로 [minPercentile] 이상인 것 중 가장 튀는 읽기. */
    fun mostOutlyingHigh(keys: Set<String>, minPercentile: Double): MetricReading? = readings.mostOutlyingHigh(keys, minPercentile)

    /** [eligible]을 만족하고 50에서 [minDistance] 이상 떨어진 읽기 중 가장 튀는 것. */
    fun mostOutlying(minDistance: Double, eligible: (MetricReading) -> Boolean): MetricReading? = readings.mostOutlying(minDistance, eligible)

    /** 읽기 [reading]의 기록 카드 비교([ChipNote.ofStat]). 많은 쪽은 배수나 상위 비율, 적은 쪽은 드문 정도다. 읽기가 없으면 null이다. */
    fun comparisonOf(reading: MetricReading?): String? =
        reading?.let { found -> ChipNote.ofStat(found.percentileRank(), found.medianMultiple()) }

    /** 많은 쪽일 때만 비교한다. 많이 한 쪽 문구가 붙는 카드가 적은 쪽 비교를 달지 않게 한다. */
    fun highComparisonOf(reading: MetricReading?): String? = comparisonOf(reading?.takeIf(MetricReading::isHigh))

    /**
     * 시간대 비율 읽기 [reading](많은 쪽)의 비교. 방 집계로 남들 값을 낼 수 있으면 같은 방과 견주고([ChipNote.ofRoomRatio], 방 평균의 1.5배에 못 미치면 null),
     * 없으면 보통 사람과 견준다([highComparisonOf]). 13차 판정: 같은 방 남들이 39%인데 '새벽 비율 83% · 남들의 14배'가 찍혔다.
     */
    fun ratioComparisonOf(reading: MetricReading?): String? {
        val found = reading?.takeIf(MetricReading::isHigh) ?: return null
        val room = stats.room
        if (room == null || !ChipNote.hasRoomRatio(room, found.key)) return highComparisonOf(found)
        return ChipNote.ofRoomRatio(room, found.key, found.rawValue())
    }

    /** 입버릇 [tally]를 보통 사람 사용 빈도와 견준 배수. 사전에 없거나 기준이 0이면 null이다. 카드에 찍는 횟수([PhraseTally.shownCount])로 계산한다. */
    fun phraseMultiple(tally: PhraseTally): Double? {
        val baseline = phrases.find(tally.key)?.baselinePer100?.takeIf { value -> value > 0.0 } ?: return null
        if (stats.textCount() == 0) return null
        return tally.shownCount() * PER_HUNDRED / stats.textCount() / baseline
    }

    /**
     * 입버릇 [tally]의 비교([ChipNote.ofPhraseIn], 예: 방 평균의 4.9배, 이 방에선 나만 씀, 보통 사람의 10배 이상, 말풍선 12개 중 1개꼴).
     * 근거 칩과 같은 함수·같은 분모(글 메시지 수)라 한 입버릇이 카드마다 다른 배수로 찍히지 않는다. 사전에 없으면 null이다.
     */
    fun phraseComparisonOf(tally: PhraseTally): String? {
        val entry = phrases.find(tally.key) ?: return null
        return ChipNote.ofPhraseIn(stats.room, tally.key, tally.shownCount(), stats.textCount(), entry.baselinePer100)
    }

    companion object {
        private const val GROUP_ROOM = "단톡"
        private const val PAIR_ROOM = "갠톡"
        private const val CROWD_MARK = ""
        private const val PER_HUNDRED = 100.0
    }
}
