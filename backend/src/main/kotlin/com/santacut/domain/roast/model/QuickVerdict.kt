package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.RoomTitle
import com.santacut.domain.dossier.model.SpeakerTally

/**
 * 단체 판정표에서 업로더가 아닌 사람의 간이 판정. 그 사람 말은 채점하지 않았으므로 서버가 센 통계만으로 규칙에 따라 낸 간이 점수다.
 * [BASE]점에서 시작해 대화를 연 비율이 방 평균 이상이면 +[STARTER_BONUS], 답장 중앙값이 [FAST_REPLY_MINUTES]분 이하면 +[FAST_REPLY_BONUS],
 * 말풍선 지분이 한 사람 몫 이상이면 +[SHARE_BONUS], 새벽 비율이 [JudgmentType.OWL_RATIO] 이상이면 -[OWL_PENALTY]다. 컷([CUT])과 같거나 높으면 착한 아이다.
 *
 * @property points 간이 점수(정수)
 */
data class QuickVerdict(val points: Int) {
    val passed: Boolean get() = points >= CUT

    companion object {
        const val BASE = 60
        const val STARTER_BONUS = 10
        const val FAST_REPLY_BONUS = 10
        const val SHARE_BONUS = 5
        const val OWL_PENALTY = 10
        const val FAST_REPLY_MINUTES = 10
        const val CUT = 65

        /** 방 사람들 [speakers] 가운데 [tally]의 간이 판정. 같은 입력이면 늘 같다. */
        fun of(tally: SpeakerTally, speakers: List<SpeakerTally>): QuickVerdict {
            val messages = speakers.sumOf(SpeakerTally::messageCount)
            val starterRate = if (messages <= 0) 0.0 else speakers.sumOf(SpeakerTally::starterCount).toDouble() / messages
            val ownStarterRate = if (tally.messageCount <= 0) 0.0 else tally.starterCount.toDouble() / tally.messageCount
            var points = BASE
            if (tally.starterCount > 0 && ownStarterRate >= starterRate) points += STARTER_BONUS
            if (tally.medianReplyMinutes != null && tally.medianReplyMinutes <= FAST_REPLY_MINUTES) points += FAST_REPLY_BONUS
            if (messages > 0 && tally.messageCount.toDouble() * speakers.size >= messages) points += SHARE_BONUS
            if (tally.messageCount >= RoomTitle.ACTIVE_MIN_MESSAGES && tally.nightRatio() >= JudgmentType.OWL_RATIO) points -= OWL_PENALTY
            return QuickVerdict(points)
        }
    }
}
