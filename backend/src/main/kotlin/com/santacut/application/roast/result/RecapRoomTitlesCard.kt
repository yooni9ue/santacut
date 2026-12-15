package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 심판 덱 5번 방 칭호 카드. 방 사람들끼리만 견준 본인 칭호 순위다(전역 비교 없음).
 *
 * @property titles 본인 칭호 순위(순위 높은 순, 같으면 칭호 순서)
 * @property headline 가장 높은 칭호 표시(방 3명 중 1위 수다왕)
 */
data class RecapRoomTitlesCard(override val index: Int, val titles: List<RecapRoomTitle>, val headline: String) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.ROOM_TITLES

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.ROOM_TITLES, scoreText, top.rank, null, top.judgmentLabel(), title = headline,
        details = titles.map { title -> "${title.title} ${title.of}명 중 ${title.rank}위 · ${title.valueText}" }, titles = titles.map(RecapRoomTitle::toDeck),
    )
}
