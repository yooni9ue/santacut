package com.santacut.domain.dossier.model

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * 심판 덱 방 칭호. 방 사람들 집계([SpeakerTally])로 순위를 매긴다. 비율 칭호는 말풍선 [ACTIVE_MIN_MESSAGES]개 이상인 사람끼리만 견준다.
 *
 * @property title 칭호 이름
 */
enum class RoomTitle(val title: String) {
    CHATTER("수다왕"),
    STARTER("선톡왕"),
    FAST_REPLY("답장 속도왕"),
    OWL("올빼미"),
    QUESTION("물음표 대장"),
    ;

    /** 이 칭호로 견줄 값. 클수록 앞선다(답장 속도는 분을 뒤집어 쓴다). 견줄 수 없는 사람이면 null이다. */
    fun valueOf(tally: SpeakerTally): Double? = when (this) {
        CHATTER -> tally.messageCount.toDouble()
        STARTER -> tally.starterCount.toDouble()
        FAST_REPLY -> tally.medianReplyMinutes?.let { minutes -> -minutes.toDouble() }
        OWL -> tally.nightRatio().takeIf { tally.messageCount >= ACTIVE_MIN_MESSAGES }
        QUESTION -> tally.questionRatio().takeIf { tally.messageCount >= ACTIVE_MIN_MESSAGES }
    }

    /** 칭호 옆에 찍는 그 사람의 값(서버가 센 수). */
    fun valueTextOf(tally: SpeakerTally): String = when (this) {
        CHATTER -> DossierFormat.amount(tally.messageCount.toDouble(), MESSAGE_UNIT)
        STARTER -> DossierFormat.amount(tally.starterCount.toDouble(), TIMES_UNIT)
        FAST_REPLY -> REPLY_PREFIX + tally.medianReplyMinutes + MINUTE_UNIT
        OWL -> NIGHT_PREFIX + percentText(tally.nightCount, tally.messageCount)
        QUESTION -> DossierFormat.amount(tally.questionCount.toDouble(), MESSAGE_UNIT) + SEPARATOR + percentText(tally.questionCount, tally.messageCount)
    }

    /** 방 사람들 [speakers] 가운데 [tally]의 순위(1부터, 더 앞선 사람 수 + 1). 견줄 수 없으면 null이다. */
    fun standingOf(tally: SpeakerTally, speakers: List<SpeakerTally>): RoomStanding? {
        val value = valueOf(tally) ?: return null
        val values = speakers.mapNotNull(::valueOf)
        if (values.size < MIN_COMPARED || (this == STARTER && tally.starterCount == 0)) return null
        return RoomStanding(this, values.count { other -> other > value } + 1, values.size, valueTextOf(tally))
    }

    companion object {
        /** 비율 칭호(올빼미, 물음표 대장)에 넣는 최소 말풍선 수. 방 평균과 같은 기준이다([RoomStats.ACTIVE_MIN_MESSAGES]). */
        const val ACTIVE_MIN_MESSAGES = RoomStats.ACTIVE_MIN_MESSAGES
        private const val MIN_COMPARED = 2
        private const val MESSAGE_UNIT = "개"
        private const val TIMES_UNIT = "번"
        private const val MINUTE_UNIT = "분"
        private const val REPLY_PREFIX = "답장 중앙값 "
        private const val NIGHT_PREFIX = "새벽 비율 "
        private const val SEPARATOR = " · "
        private const val PERCENT = 100L
        private const val PERCENT_SIGN = "%"

        /** [count] ÷ [total]을 소수 첫째 자리 퍼센트로(82 ÷ 244 → 33.6%). [total]이 0이면 0.0%다. */
        fun percentText(count: Int, total: Int): String {
            if (total <= 0) return "0.0$PERCENT_SIGN"
            return BigDecimal.valueOf(count * PERCENT).divide(BigDecimal.valueOf(total.toLong()), 1, RoundingMode.HALF_UP).toPlainString() + PERCENT_SIGN
        }

        /** [tally]의 칭호 순위들. 칭호 순서대로이고 견줄 수 없는 칭호는 뺀다. */
        fun standingsOf(tally: SpeakerTally, speakers: List<SpeakerTally>): List<RoomStanding> = entries.mapNotNull { title -> title.standingOf(tally, speakers) }
    }
}
