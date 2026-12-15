package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckScoreExcluded

/**
 * 점수 내역 카드에서 근거가 모자라 뺀 항목.
 *
 * @property name 항목 이름
 * @property reason 뺀 이유
 */
data class RecapScoreExcluded(val name: String, val reason: String) {
    fun toDeck(): RecapDeckScoreExcluded = RecapDeckScoreExcluded(name, reason)
}
