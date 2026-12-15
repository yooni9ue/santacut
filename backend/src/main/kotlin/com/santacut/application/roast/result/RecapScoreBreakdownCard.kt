package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind
import java.math.BigDecimal

/**
 * 심판 덱 4번 점수 내역 카드. 항목 점수 × 가중치의 합을 남은 가중치 합([weightSum])으로 나누면 총점([total])과 소수 둘째 자리까지 같다.
 * 근거가 모자라 뺀 항목은 [excluded]에 이유와 함께 싣는다.
 *
 * @property items 계산에 넣은 항목(공식 순서)
 * @property excluded 근거가 모자라 뺀 항목
 * @property weightSum 넣은 항목 가중치의 합(나누는 수)
 * @property total 총점(소수 둘째 자리)
 * @property cut 컷(65점)
 * @property cutDistance 총점 - 컷(소수 둘째 자리)
 * @property formula 계산식 표시(예: (공감 82.00×30 + 응원 70.00×25 + 존중 61.50×25 + 협력 66.00×20) ÷ 100 = 70.63)
 */
data class RecapScoreBreakdownCard(
    override val index: Int,
    val items: List<RecapScoreItem>,
    val excluded: List<RecapScoreExcluded>,
    val weightSum: Int,
    val total: BigDecimal,
    val cut: Int,
    val cutDistance: BigDecimal,
    val formula: String,
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.SCORE_BREAKDOWN

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.SCORE_BREAKDOWN, scoreText, top.rank, null, top.judgmentLabel(), title = total.toPlainString(),
        details = items.map { item -> "${item.name} ${item.score.toPlainString()} × ${item.weight}" } + listOf(formula),
        cutDistance = cutDistanceText(), items = items.map(RecapScoreItem::toDeck), excluded = excluded.map(RecapScoreExcluded::toDeck),
        weightSum = weightSum, formula = formula,
    )

    /** 컷 거리 표시(+5.63, -3.20). 공유 카드가 판정 카드와 같은 꼴로 찍는다. */
    private fun cutDistanceText(): String = if (cutDistance.signum() < 0) cutDistance.toPlainString() else PLUS + cutDistance.toPlainString()

    companion object {
        private const val PLUS = "+"
    }
}
