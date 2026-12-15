package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 심판 덱 6번 올해의 장면 카드. 방 말풍선이 가장 많았던 날과 그날 실제로 이어진 대화 몇 줄이다.
 *
 * @property date 그날(`yyyy-MM-dd`)
 * @property messageCount 그날 방 말풍선 수
 * @property lines 실제 대화 3~5줄(이름 가림)
 * @property line 한 줄(두 톤, 서버 틀)
 */
data class RecapSceneCard(
    override val index: Int,
    val date: String,
    val messageCount: Int,
    val lines: List<RecapSceneLine>,
    val line: RecapToneLine,
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.SCENE_OF_YEAR

    override fun at(index: Int): RecapCard = copy(index = index)

    /** 공유 링크에는 상대 말을 싣지 않으려고 본인 줄만 담는다. */
    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.SCENE_OF_YEAR, scoreText, top.rank, null, top.judgmentLabel(), title = date, line = line.spicy,
        details = lines.filter { scene -> scene.speaker == SELF }.map { scene -> "${scene.sentAt} ${scene.text}" },
        messageCount = messageCount, lines = lines.filter { scene -> scene.speaker == SELF }.map(RecapSceneLine::toDeck),
    )

    companion object {
        private const val SELF = "본인"
    }
}
