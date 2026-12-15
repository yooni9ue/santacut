package com.santacut.domain.share.model

/**
 * 공유한 점수 내역 카드에서 근거가 모자라 뺀 항목(카드 내용 21판).
 *
 * @property name 항목 이름
 * @property reason 뺀 이유
 */
data class RecapDeckScoreExcluded(val name: String, val reason: String)
