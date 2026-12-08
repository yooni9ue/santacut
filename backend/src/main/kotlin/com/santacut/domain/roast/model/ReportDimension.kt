package com.santacut.domain.roast.model

import com.santacut.domain.analysis.model.ScoreComponents
import com.santacut.domain.analysis.model.ScoreDimension

/**
 * 장문 보고서 입력의 항목 점수 하나(항목별 평가 절의 재료).
 *
 * @property label 항목 이름(공감, 응원, 존중, 협력)
 * @property score 항목 점수(0~100)
 * @property weight 총점에 들어가는 가중치(%)
 */
data class ReportDimension(val key: String, val label: String, val score: String, val weight: Int) {
    companion object {
        /** 항목 점수 [components]의 모든 항목. 점수가 없으면 빈 목록이다. */
        fun allOf(components: ScoreComponents?): List<ReportDimension> = components?.let { scores ->
            ScoreDimension.entries.map { dimension ->
                ReportDimension(dimension.key, dimension.label, scores.scoreOf(dimension).stripTrailingZeros().toPlainString(), dimension.weight)
            }
        }.orEmpty()
    }
}
