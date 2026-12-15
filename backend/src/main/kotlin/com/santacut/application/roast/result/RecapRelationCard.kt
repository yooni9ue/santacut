package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 심판 덱 8번 관계 카드. 본인과 가장 많이 주고받은 상대(가린 라벨)와 그 횟수다.
 *
 * @property partner 가린 화자 표시(상대1 꼴)
 * @property exchangeCount 본인과 그 상대 사이에서 차례가 바뀐 횟수
 * @property medianReplyMinutes 그 상대 말에 본인이 답한 간격의 중앙값(분). 표본이 모자라면 null이다.
 * @property line 한 줄(두 톤, 서버 틀)
 */
data class RecapRelationCard(
    override val index: Int,
    val partner: String,
    val exchangeCount: Int,
    val medianReplyMinutes: Int?,
    val line: RecapToneLine,
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.RELATION

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.RELATION, scoreText, top.rank, null, top.judgmentLabel(), title = partner, line = line.spicy,
        details = listOf("주고받은 횟수 ${exchangeCount}번") + listOfNotNull(medianReplyMinutes?.let { minutes -> "답장 중앙값 ${minutes}분" }),
        exchangeCount = exchangeCount, medianReplyMinutes = medianReplyMinutes,
    )
}
