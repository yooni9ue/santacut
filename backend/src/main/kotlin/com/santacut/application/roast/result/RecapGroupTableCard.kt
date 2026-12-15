package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 심판 덱 11번 단체 판정표. 방 사람마다 한 줄이다. 업로더 줄은 실제 점수이고, 다른 사람 줄은 서버가 센 통계로 낸 규칙 기반 간이 판정이며 [basis]에 그렇게 밝힌다.
 *
 * @property rows 방 사람마다의 줄(말풍선 많은 순)
 * @property basis 판정 근거 설명
 */
data class RecapGroupTableCard(override val index: Int, val rows: List<RecapGroupRow>, val basis: String) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.GROUP_TABLE

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.GROUP_TABLE, scoreText, top.rank, null, top.judgmentLabel(), title = "${rows.size}명",
        details = rows.map { row -> "${row.speaker} · ${row.verdictWord} · ${row.scoreText} · ${row.typeTitle}" } + listOf(basis),
        rows = rows.map(RecapGroupRow::toDeck), basis = basis,
    )
}
