package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.MetricReadings
import kotlin.math.roundToInt

/**
 * 덱 문장의 방향 말(조용한, 대부분, 한 뼘 더, 단답)이 기대는 한 사람의 숫자(16차). 서버 문구와 작가 문장이 이 숫자와 거꾸로 말하지 않는지 [DirectionWords]가 본다.
 * 16차 판정: 569개 보낸 사람에게 '조용한 한 해', 출석 67일에 '조용한 날이 손에 꼽히는', 평소의 5.3배에 '한 뼘 더', 지분 43%에 '대부분이 내 거',
 * 짧은 말 10%인 사람에게 '단답'이 찍혔다. 모르는 값은 null이고, null인 값에 기대는 방향 말은 막지 않는다.
 *
 * @property messageCount 본인 말풍선 수
 * @property roomMultiple 방 평균(남들 한 사람 평균) 대비 배수. 방 집계가 없으면 null이다.
 * @property sharePercent 방 말풍선 가운데 본인 몫(%). 방 집계가 없으면 null이다.
 * @property activeDays 올해 출석 일수
 * @property busiestMultiple 가장 많이 보낸 날이 내 평소의 몇 배인지
 * @property shortReplyHigh 짧은 말 비율이 보통보다 많은 쪽(백분위 [SHORT_HIGH_PERCENTILE] 이상)이거나 짧은 답 근거([RoastBrief.shortReplier])가 있는지. 읽을 수 없으면 null이다.
 * @property periodDays 대화가 이어진 기간(말풍선이 있는 달 수 × 한 달 일수, 올해 안). 출석 비율의 분모다. 모르면 null이다.
 * @property longWriter 평균 말풍선 길이가 보통 이상(백분위 [MIDDLE_PERCENTILE] 이상)인지. '짧고 굵게' 같은 말을 막는다(17차). 읽을 수 없으면 null이다.
 * @property organizer 단톡에서 방을 이끈 흔적이 있는지(방 1위이거나 방 평균의 1.5배 이상, [RecapNumbers.organizerLike]와 같은 기준). '회의 소집' 같은 말을 막는다(17차).
 * 둘이 나눈 대화이거나 방 집계가 없으면 null이다.
 * @property phraseCounts 입버릇 표기 → 칩에 찍는 횟수. '매번 고마워', '최다 입버릇' 같은 잦음·순위 말을 횟수와 견준다(17차).
 * @property questionLow 물음표 비율이 적은 쪽(백분위 [LOW_PERCENTILE] 아래)인지. '물음표살포기' 같은 말을 막는다(18차). 읽을 수 없으면 null이다.
 * @property nightLow 새벽 비율이 적은 쪽(백분위 [LOW_PERCENTILE] 아래)인지. '밤 출몰러', '야행성' 같은 말을 막는다(18차: 새벽 2%인 사람에게 '밤 출몰러'). 읽을 수 없으면 null이다.
 *
 * 말수 판단([isTalkative])은 방 집계가 있으면 방 평균 대비로만, 없으면 말풍선 [RecapNumbers.QUIET_MESSAGES]개 기준으로만 본다. 숫자 카드 혼잣말 구간([VolumeBucket])과
 * 같은 쪽을 보게 하려는 것이다(방 평균보다 적게 보낸 569개 사용자는 '말을 아낀다'가 맞고, 방 집계가 없는 569개 사용자는 '조용한 한 해'가 틀리다).
 */
data class DeckFacts(
    val messageCount: Int? = null,
    val roomMultiple: Double? = null,
    val sharePercent: Int? = null,
    val activeDays: Int? = null,
    val busiestMultiple: Double? = null,
    val shortReplyHigh: Boolean? = null,
    val periodDays: Int? = null,
    val longWriter: Boolean? = null,
    val organizer: Boolean? = null,
    val phraseCounts: Map<String, Int> = emptyMap(),
    val questionLow: Boolean? = null,
    val nightLow: Boolean? = null,
) {
    /** 대화 기간 대비 출석 비율. 출석이나 기간을 모르면 null이다. */
    fun attendanceRatio(): Double? {
        val days = activeDays ?: return null
        val period = periodDays?.takeIf { value -> value > 0 } ?: return null
        return days.toDouble() / period
    }

    /** 말수가 많은 쪽인지. 방 평균 이상이거나, 방 집계가 없으면 말풍선이 [QUIET_MESSAGES]개 이상이다. */
    fun isTalkative(): Boolean = roomMultiple?.let { multiple -> multiple >= AT_AVERAGE } ?: ((messageCount ?: 0) >= QUIET_MESSAGES)

    /** 가장 많이 친 입버릇의 횟수. 입버릇을 모르면 null이다. */
    fun topPhraseCount(): Int? = phraseCounts.values.maxOrNull()

    companion object {
        val EMPTY = DeckFacts()

        private const val QUIET_MESSAGES = RecapNumbers.QUIET_MESSAGES
        private const val AT_AVERAGE = 1.0
        private const val PERCENT = 100.0
        private const val SHORT_HIGH_PERCENTILE = 60.0
        private const val SHORT_RATIO_KEY = "short_ratio"
        private const val AVG_LENGTH_KEY = "avg_length"
        private const val MIDDLE_PERCENTILE = 50.0
        private const val LOW_PERCENTILE = 40.0
        private const val QUESTION_RATIO_KEY = "question_ratio"
        private const val NIGHT_RATIO_KEY = "night_ratio"
        private const val ORGANIZER_MULTIPLE = 1.5

        private const val DAYS_PER_MONTH = 30.4
        private const val YEAR_DAYS = 365

        /** 조서 집계 [stats]와 그 지표 읽기 [readings], 짧은 답 근거 [shortReplier]로 만든다. */
        fun of(stats: DossierStats, readings: MetricReadings, shortReplier: Boolean = false): DeckFacts {
            val room = stats.room?.takeUnless { found -> found.isPair() }
            return DeckFacts(
                stats.messageCount(),
                room?.averageMultipleOf(stats.messageCount()),
                stats.room?.shareOf(stats.messageCount())?.let { share -> (share * PERCENT).roundToInt() },
                stats.volume.activeDays,
                stats.volume.busiestDayMultiple(),
                readings.find(SHORT_RATIO_KEY)?.let { reading -> reading.percentileRank() >= SHORT_HIGH_PERCENTILE || shortReplier } ?: shortReplier.takeIf { it },
                (stats.clock.monthly.count { count -> count > 0 } * DAYS_PER_MONTH).roundToInt().coerceAtMost(YEAR_DAYS).takeIf { days -> days > 0 },
                readings.find(AVG_LENGTH_KEY)?.let { reading -> reading.percentileRank() >= MIDDLE_PERCENTILE },
                room?.let { found -> found.leadsRoom() || (found.averageMultipleOf(stats.messageCount()) ?: 0.0) >= ORGANIZER_MULTIPLE },
                (stats.words.phrasesFrequent.toList() + stats.words.phrasesDistinct.toList())
                    .associate { tally -> tally.shownPhrase() to tally.shownCount() },
                readings.find(QUESTION_RATIO_KEY)?.let { reading -> reading.percentileRank() < LOW_PERCENTILE },
                readings.find(NIGHT_RATIO_KEY)?.let { reading -> reading.percentileRank() < LOW_PERCENTILE },
            )
        }
    }
}
