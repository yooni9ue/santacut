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
) {
    /** 대화 기간 대비 출석 비율. 출석이나 기간을 모르면 null이다. */
    fun attendanceRatio(): Double? {
        val days = activeDays ?: return null
        val period = periodDays?.takeIf { value -> value > 0 } ?: return null
        return days.toDouble() / period
    }

    /** 말수가 많은 쪽인지. 방 평균 이상이거나, 방 집계가 없으면 말풍선이 [QUIET_MESSAGES]개 이상이다. */
    fun isTalkative(): Boolean = roomMultiple?.let { multiple -> multiple >= AT_AVERAGE } ?: ((messageCount ?: 0) >= QUIET_MESSAGES)

    companion object {
        val EMPTY = DeckFacts()

        private const val QUIET_MESSAGES = RecapNumbers.QUIET_MESSAGES
        private const val AT_AVERAGE = 1.0
        private const val PERCENT = 100.0
        private const val SHORT_HIGH_PERCENTILE = 60.0
        private const val SHORT_RATIO_KEY = "short_ratio"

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
            )
        }
    }
}
