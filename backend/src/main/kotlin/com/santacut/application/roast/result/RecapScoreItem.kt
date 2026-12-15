package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckScoreItem
import java.math.BigDecimal

/**
 * 점수 내역 카드의 항목 한 줄.
 *
 * @property name 항목 이름(공감, 응원, 존중, 협력)
 * @property score 항목 점수(소수 둘째 자리)
 * @property weight 공식 가중치(%). 뺀 항목이 있으면 남은 가중치 합으로 다시 나눈다([RecapScoreBreakdownCard.weightSum]).
 * @property contribution 총점에 보탠 점수(소수 둘째 자리). 모든 항목의 합이 총점과 같게 나머지를 나눠 맞춘다.
 */
data class RecapScoreItem(val name: String, val score: BigDecimal, val weight: Int, val contribution: BigDecimal) {
    fun toDeck(): RecapDeckScoreItem = RecapDeckScoreItem(name, score, weight, contribution)
}
