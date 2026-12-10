package com.santacut.domain.global.config

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * 총점 공식 설정.
 *
 * @property excludeLowConfidence 근거 부족 항목(어느 구간에도 근거가 없어 사전값을 준 항목)을 총점에서 빼고 남은 가중치로 다시 나눌지.
 *   켜면 새 평가는 [com.santacut.domain.analysis.model.ScoreFormulaVersion.EXCLUDE_LOW_CONFIDENCE]로 매기고 옛 공식 합계도 함께 저장한다.
 *   끄면 모든 항목을 가중 합산하는 옛 공식이다. 이미 저장한 평가의 점수는 어느 쪽이든 바뀌지 않는다.
 */
@ConfigurationProperties(prefix = "santacut.score.formula")
data class ScoreFormulaProperties(
    val excludeLowConfidence: Boolean = true,
)
