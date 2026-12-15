package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 심판 덱 10번 공유 요약 카드(9:16 PNG). 앞 카드의 값을 그대로 옮긴다.
 *
 * @property verdictWord 착한 아이 또는 나쁜 아이
 * @property typeTitle 판정 유형 이름
 * @property headlineTitle 방 칭호 카드의 가장 높은 칭호. 방 칭호 카드가 없으면 null이다.
 * @property niceLabel 착한 짓 대표 카드의 상 이름. 없으면 null이다.
 * @property naughtyLabel 나쁜 짓 대표 카드의 상 이름. 없으면 null이다.
 * @property deliveryLabel 선고 카드의 도착 표시. 없으면 null이다.
 */
data class RecapShareSummaryCard(
    override val index: Int,
    val verdictWord: String,
    val typeTitle: String,
    val headlineTitle: String?,
    val scoreText: String,
    val niceLabel: String?,
    val naughtyLabel: String?,
    val deliveryLabel: String?,
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.SHARE_SUMMARY

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.SHARE_SUMMARY, scoreText, top.rank, null, top.judgmentLabel(), verdict = verdictWord, title = typeTitle,
        deliveryLabel = deliveryLabel, details = listOfNotNull(headlineTitle, niceLabel, naughtyLabel, deliveryLabel),
        headlineTitle = headlineTitle, niceLabel = niceLabel, naughtyLabel = naughtyLabel,
    )
}
