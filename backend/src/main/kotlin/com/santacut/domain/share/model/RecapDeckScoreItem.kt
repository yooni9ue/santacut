package com.santacut.domain.share.model

import java.math.BigDecimal

/**
 * 공유한 점수 내역 카드의 항목 한 줄(카드 내용 21판).
 *
 * @property name 항목 이름(공감, 응원, 존중, 협력)
 * @property score 항목 점수(소수 둘째 자리)
 * @property weight 공식 가중치(%)
 * @property contribution 총점에 보탠 점수(소수 둘째 자리)
 */
data class RecapDeckScoreItem(val name: String, val score: BigDecimal, val weight: Int, val contribution: BigDecimal)
