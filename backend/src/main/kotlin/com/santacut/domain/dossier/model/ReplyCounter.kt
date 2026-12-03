package com.santacut.domain.dossier.model

import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.analysis.model.ScoringMessage
import java.time.Duration

/**
 * 상대 화자 수와 답장 간격을 쌓는다. 상대 메시지 바로 뒤에 온 본인 메시지(말이 오간 자리)의 간격을 재되,
 * [SESSION_MINUTES]분을 넘긴 간격은 답장이 아니라 다음 날·다음 대화의 첫마디로 보고 뺀다(17차: 밤을 넘긴 간격만 모여 '답장 보통 53시간'이 나왔다).
 * 상대 화자가 둘 이상(단체방)이 되면 더 모으지 않는다.
 */
class ReplyCounter {
    private val partners = PartnerSpeakers()
    private val gaps = ReplyGaps()

    /** 앞 메시지 [previous] 뒤에 온 [current]를 센다. */
    fun add(previous: ScoringMessage?, current: ScoringMessage) {
        if (!current.isSelf()) partners.add(current.speaker)
        if (previous == null || previous.isSelf() || !current.isSelf() || partners.isGroup()) return
        val minutes = Duration.between(previous.localTime, current.localTime).toMinutes()
        if (minutes in 0..SESSION_MINUTES) gaps.add(minutes)
    }

    /**
     * 답장 간격. 상대가 한 명인 카카오톡 대화만 중앙값을 낸다. 인스타그램 DM은 대화방 하나라도 알림·읽음 흐름이 달라 재지 않는다.
     */
    fun stats(source: DataSource): ReplyStats {
        val oneOnOne = partners.isOneOnOne()
        return ReplyStats(oneOnOne, if (oneOnOne && source == DataSource.KAKAO) gaps.medianMinutes() else null)
    }

    companion object {
        /** 상대 메시지 뒤 이만큼(3시간)까지 걸린 본인 메시지만 답장 간격으로 잰다. 더 길면 같은 대화의 답장으로 보지 않는다. */
        const val SESSION_MINUTES = 180L
    }
}
