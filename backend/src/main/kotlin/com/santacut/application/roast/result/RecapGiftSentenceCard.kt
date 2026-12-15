package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 심판 덱 9번 선고 카드. 착한 아이면 규칙으로 정한 선물([com.santacut.domain.roast.model.GiftName])과 도착 시각, 나쁜 아이면 석탄이다.
 *
 * @property giftEligible 선물을 받는 착한 아이면 참
 * @property giftName 받을 선물 이름, 나쁜 아이면 석탄
 * @property deliveryLabel 선물 도착 표시(분 단위, 12월 25일 새벽 2:24). 석탄이거나 순위 계산 전이면 null이다.
 * @property sentenceLine 선고 한 줄(두 톤, 서버 틀)
 */
data class RecapGiftSentenceCard(
    override val index: Int,
    val giftEligible: Boolean,
    val giftName: String,
    val deliveryLabel: String?,
    val sentenceLine: RecapToneLine,
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.GIFT_SENTENCE

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.GIFT_SENTENCE, scoreText, top.rank, null, top.judgmentLabel(), passed = giftEligible, title = giftName,
        line = sentenceLine.spicy, giftEligible = giftEligible, deliveryLabel = deliveryLabel, details = listOfNotNull(deliveryLabel),
    )
}
