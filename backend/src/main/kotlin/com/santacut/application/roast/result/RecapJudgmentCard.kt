package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind
import java.math.BigDecimal

/**
 * 심판 덱 1번 판정 카드. 착한 아이인지 나쁜 아이인지와 총점, 규칙으로 정한 판정 유형을 싣는다.
 *
 * @property giftEligible 선물을 받는 착한 아이면 참
 * @property verdictWord 착한 아이 또는 나쁜 아이
 * @property score 총점(소수 둘째 자리)
 * @property cut 컷(65점)
 * @property cutDistance 총점 - 컷(소수 둘째 자리, 음수면 컷 아래)
 * @property cutDistanceText 컷 거리 표시(+5.63, -3.20)
 * @property typeTitle 판정 유형 이름([com.santacut.domain.roast.model.JudgmentType])
 * @property typeLine 유형을 웃기게 포장한 한 줄(두 톤)
 * @property rankLabel 참가자 모집단 순위와 방 안 말풍선 순위(상위 비율은 쓰지 않는다)
 */
data class RecapJudgmentCard(
    override val index: Int,
    val giftEligible: Boolean,
    val verdictWord: String,
    val score: BigDecimal,
    val scoreText: String,
    val cut: Int,
    val cutDistance: BigDecimal,
    val cutDistanceText: String,
    val typeTitle: String,
    val typeLine: RecapToneLine,
    val rankLabel: String,
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.JUDGMENT

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.JUDGMENT, scoreText, top.rank, null, top.judgmentLabel(), verdict = verdictWord, passed = giftEligible,
        cutDistance = cutDistanceText, title = typeTitle, line = typeLine.spicy, giftEligible = giftEligible, details = listOf(rankLabel),
    )
}
